package com.effectmod;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;

/**
 * Gemini API (無料枠 / Auth Key 対応) と連携し、どんな入力文章でも
 * Minecraft 26.3 のバニラコマンド列 (Action.COMMAND) のみで再現するクライアント。
 * サーバー上の実コマンドパーサーによる事前構文検証＆自動修正リトライを搭載。
 */
public final class GeminiClient {

	public static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";
	private static final String CACHE_FILE_NAME = "effectmod_gemini_cache_v2.txt";
	private static final int MAX_ATTEMPTS = 3;

	private static final Gson GSON = new Gson();
	private static final HttpClient HTTP = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(10))
			.build();

	private static String cachedApiKey = null;
	private static String cachedModel = DEFAULT_MODEL;
	private static boolean configLoaded = false;

	private static final Map<String, String> cache = new LinkedHashMap<>();
	private static boolean cacheLoaded = false;

	private static final Pattern JSON_BLOCK = Pattern.compile("```(?:json)?\\s*([\\s\\S]*?)\\s*```", Pattern.CASE_INSENSITIVE);

	private GeminiClient() {
	}

	public static synchronized void reloadConfig() {
		configLoaded = false;
		cachedApiKey = null;
		cachedModel = DEFAULT_MODEL;
		loadConfig();
	}

	public static synchronized void loadConfig() {
		if (configLoaded) {
			return;
		}
		configLoaded = true;
		try {
			Path dir = FabricLoader.getInstance().getConfigDir();
			Path f = dir.resolve("effectmod_gemini.txt");
			if (!Files.exists(f)) {
				Files.createDirectories(f.getParent());
				Files.writeString(f, String.join("\n",
						"# Gemini API の設定ファイル",
						"# Google AI Studio (無料) で API キーを取得して貼り付けてください: https://aistudio.google.com/",
						"# 最新の Auth Key (AQ. 形式) および従来の AIza... 形式の両方に対応しています。",
						"# モデル例: gemini-3.5-flash-lite (無料枠推奨・高速) / gemini-2.5-flash (高精度)",
						"",
						"GEMINI_API_KEY=",
						"GEMINI_MODEL=" + DEFAULT_MODEL,
						"") + "\n", StandardCharsets.UTF_8);
			}
			for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
				String t = line.strip();
				if (t.isEmpty() || t.startsWith("#")) {
					continue;
				}
				int eq = t.indexOf('=');
				if (eq > 0) {
					String key = t.substring(0, eq).strip().toUpperCase(Locale.ROOT);
					String val = t.substring(eq + 1).strip();
					if (key.equals("GEMINI_API_KEY") || key.equals("API_KEY")) {
						if (val.startsWith("Bearer ")) {
							val = val.substring("Bearer ".length()).strip();
						}
						cachedApiKey = val.isEmpty() ? null : val;
					} else if (key.equals("GEMINI_MODEL") || key.equals("MODEL")) {
						if (!val.isEmpty()) {
							cachedModel = val;
						}
					}
				}
			}
		} catch (IOException e) {
			EffectMod.LOGGER.warn("effectmod_gemini.txt の読み込みに失敗しました", e);
		}
	}

	public static synchronized boolean hasApiKey() {
		loadConfig();
		return cachedApiKey != null && !cachedApiKey.isBlank();
	}

	public static synchronized String getApiKey() {
		loadConfig();
		return cachedApiKey;
	}

	public static synchronized String getModel() {
		loadConfig();
		return cachedModel == null || cachedModel.isBlank() ? DEFAULT_MODEL : cachedModel;
	}

	public static synchronized String getMaskedApiKey() {
		String key = getApiKey();
		if (key == null || key.isBlank()) {
			return "未設定";
		}
		if (key.length() <= 10) {
			return "****";
		}
		return key.substring(0, 5) + "..." + key.substring(key.length() - 4);
	}

	public static synchronized int getCacheSize() {
		loadCache();
		return cache.size();
	}

	public static synchronized int clearCache() {
		loadCache();
		int n = cache.size();
		cache.clear();
		try {
			Path f = FabricLoader.getInstance().getConfigDir().resolve(CACHE_FILE_NAME);
			Files.deleteIfExists(f);
		} catch (IOException e) {
			EffectMod.LOGGER.warn("キャッシュファイルの削除に失敗しました", e);
		}
		return n;
	}

	public static synchronized Path getConfigPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("effectmod_gemini.txt");
	}

	public record TestResult(boolean ok, String message) {
	}

	/** 実際に Gemini API へ疎通確認を行い、設定・キー・モデルの有効性をチェックする。 */
	public static CompletableFuture<TestResult> testConnectionAsync() {
		loadConfig();
		if (!hasApiKey()) {
			return CompletableFuture.completedFuture(new TestResult(false,
					"APIキーが未設定です。config/effectmod_gemini.txt を確認してください。"));
		}
		String model = getModel();
		return CompletableFuture.supplyAsync(() -> {
			long start = System.currentTimeMillis();
			try {
				String body = callGeminiApiRaw("Reply with {\"ok\":true} only.", true);
				long ms = System.currentTimeMillis() - start;
				String text = extractCandidateText(body);
				if (text != null) {
					return new TestResult(true, "AI接続OK! (モデル: " + model + " / 応答: " + ms + "ms)");
				}
				return new TestResult(false, "AI応答が不正でした (" + ms + "ms)");
			} catch (Exception e) {
				long ms = System.currentTimeMillis() - start;
				return new TestResult(false, "AI接続失敗 (" + ms + "ms): " + e.getMessage());
			}
		});
	}

	private static synchronized void loadCache() {
		if (cacheLoaded) {
			return;
		}
		cacheLoaded = true;
		try {
			Path f = FabricLoader.getInstance().getConfigDir().resolve(CACHE_FILE_NAME);
			if (Files.exists(f)) {
				for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
					String t = line.strip();
					int eq = t.indexOf('\t');
					if (eq > 0 && eq < t.length() - 1) {
						cache.put(t.substring(0, eq).strip(), t.substring(eq + 1).strip());
					}
				}
			}
		} catch (IOException e) {
			EffectMod.LOGGER.warn(CACHE_FILE_NAME + " の読み込みに失敗しました", e);
		}
	}

	private static synchronized void saveCache(String key, String compactJson) {
		try {
			loadCache();
			cache.put(normalizeCacheKey(key), compactJson.strip());
			writeCacheFile();
		} catch (IOException e) {
			EffectMod.LOGGER.warn(CACHE_FILE_NAME + " の保存に失敗しました", e);
		}
	}

	private static synchronized void removeCache(String key) {
		try {
			loadCache();
			if (cache.remove(normalizeCacheKey(key)) != null) {
				writeCacheFile();
			}
		} catch (IOException e) {
			EffectMod.LOGGER.warn(CACHE_FILE_NAME + " の更新に失敗しました", e);
		}
	}

	private static void writeCacheFile() throws IOException {
		Path f = FabricLoader.getInstance().getConfigDir().resolve(CACHE_FILE_NAME);
		Files.createDirectories(f.getParent());
		StringBuilder sb = new StringBuilder();
		for (Map.Entry<String, String> entry : cache.entrySet()) {
			sb.append(entry.getKey()).append('\t').append(entry.getValue()).append('\n');
		}
		Files.writeString(f, sb.toString(), StandardCharsets.UTF_8);
	}

	private static String normalizeCacheKey(String text) {
		return text.strip().replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
	}

	public static synchronized Entry getCached(String text, ItemStack targetItem) {
		loadCache();
		if (text == null || text.isBlank()) {
			return null;
		}
		String rawJson = cache.get(normalizeCacheKey(text));
		if (rawJson != null) {
			Entry e = parseEntryJson(text, rawJson, targetItem);
			if (e != null && "COMMAND".equals(e.action())) {
				return e;
			}
		}
		return null;
	}

	/** 互換オーバーロード（サーバー検証なし）。 */
	public static CompletableFuture<Parser.Result> interpretAsync(String rawText, ItemStack targetItem) {
		return interpretAsync(rawText, targetItem, null);
	}

	/**
	 * Gemini API を非同期で呼び出し、MC 26.3 の実パーサーで検証・自動修復した上でコマンド効果を生成する。
	 */
	public static CompletableFuture<Parser.Result> interpretAsync(String rawText, ItemStack targetItem, MinecraftServer server) {
		String text = rawText == null ? "" : rawText.trim();
		if (text.isEmpty()) {
			return CompletableFuture.completedFuture(new Parser.Result(null, "文章を入力してください"));
		}

		if (!hasApiKey()) {
			return CompletableFuture.completedFuture(new Parser.Result(null,
					"AIキーが未設定です。config/effectmod_gemini.txt にキーを設定してください。"));
		}

		return CompletableFuture.supplyAsync(() -> {
			// キャッシュにある場合も、サーバーがあれば実パーサーで安全検証し、壊れていたら再生成する
			Entry cached = getCached(text, targetItem);
			if (cached != null) {
				String cacheErr = validateOnServer(server, CommandSkill.commandsOf(cached.arg()));
				if (cacheErr == null) {
					return new Parser.Result(cached, null);
				}
				EffectMod.LOGGER.warn("キャッシュ内のAIコマンドが構文検証を通過しなかったため再生成します: {}", cacheErr);
				removeCache(text);
			}

			String basePrompt = buildPrompt(text, targetItem);
			String lastModelText = null;
			String lastError = "不明なエラー";

			for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
				try {
					String prompt = attempt == 1
							? basePrompt
							: buildRepairPrompt(basePrompt, lastModelText, lastError);
					String apiBody = callGeminiApi(prompt);
					String modelJsonText = extractCandidateText(apiBody);
					if (modelJsonText == null || modelJsonText.isBlank()) {
						lastError = "Gemini の応答が空またはテキスト形式不正でした";
						continue;
					}
					lastModelText = modelJsonText;

					Entry entry = parseEntryJson(text, modelJsonText, targetItem);
					if (entry == null) {
						lastError = "JSON形式が不正、または action が COMMAND 以外、または commands 配列が空です。"
								+ "必ず \"action\": \"COMMAND\" と有効な \"commands\" 配列を返してください。";
						continue;
					}

					List<String> cmds = CommandSkill.commandsOf(entry.arg());
					String syntaxErr = validateOnServer(server, cmds);
					if (syntaxErr == null) {
						saveCache(text, toCompactJson(entry));
						return new Parser.Result(entry, null);
					}

					lastError = syntaxErr;
					EffectMod.LOGGER.info("AIコマンド検証リトライ ({}/{}): {}", attempt, MAX_ATTEMPTS, syntaxErr);
				} catch (Exception e) {
					EffectMod.LOGGER.error("Gemini API の呼び出しエラー (試行 {}/{}): {}", attempt, MAX_ATTEMPTS, e.getMessage());
					return new Parser.Result(null, "AI通信エラー: " + e.getMessage());
				}
			}

			String shortErr = lastError.replace('\n', ' ');
			if (shortErr.length() > 140) {
				shortErr = shortErr.substring(0, 140) + "...";
			}
			return new Parser.Result(null, "AIコマンドの構文検証に失敗しました: " + shortErr);
		});
	}

	private static String validateOnServer(MinecraftServer server, List<String> cmds) {
		if (server == null || !server.isRunning()) {
			return null;
		}
		try {
			return server.submit(() -> CommandSkill.validateCommands(server, cmds)).join();
		} catch (Exception e) {
			EffectMod.LOGGER.warn("サーバー構文検証中に例外が発生しました: {}", e.getMessage());
			return null;
		}
	}

	private static String buildRepairPrompt(String basePrompt, String previousJson, String errorDetail) {
		return basePrompt + "\n\n"
				+ "=== PREVIOUS ATTEMPT FAILED VALIDATION ===\n"
				+ "Your previous output had Minecraft 26.3 command syntax/registry errors or rule violations.\n"
				+ "Previous output:\n"
				+ (previousJson == null ? "(empty)" : previousJson) + "\n\n"
				+ "Exact Server Validation Errors:\n"
				+ errorDetail + "\n\n"
				+ "Fix ALL errors strictly and output ONLY the corrected valid JSON with \"action\": \"COMMAND\".";
	}

	private static String buildPrompt(String userText, ItemStack targetItem) {
		StringBuilder triggersList = new StringBuilder();
		for (Parser.Trigger t : Parser.Trigger.values()) {
			triggersList.append(t.name()).append(" (").append(t.label).append("), ");
		}

		String itemInfo = (targetItem == null || targetItem.isEmpty()) ? "なし (汎用アイテム)" : targetItem.getItem().toString();

		return """
				You are an expert Minecraft Java Edition 26.3 (1.21.11+ / 26.3) vanilla command engineer.
				Your job: faithfully reproduce ANY Japanese or English ability described by the user purely using vanilla Minecraft server commands!

				CRITICAL REQUIREMENTS:
				1. ALWAYS set `"action": "COMMAND"`. NEVER use pre-defined mod actions.
				2. Faithfully realize the user's request—exact scale, element, timing, visual impact, sound, and gameplay effect—without cutting corners.
				   - If they say "destroy blocks in a big area / 100 blocks", use `fill` (e.g. `~-2 ~-1 ~-2 ~2 ~2 ~2 minecraft:air destroy`), NOT just 3-5 isolated `setblock` dots!
				   - If they say "2 seconds later", "wave after wave", or "temporary wall that disappears after 5 seconds", USE `[delay=<ticks>]` prefixes (20 ticks = 1 second, max 600 ticks)!
				   - When replacing or breaking natural terrain, do NOT filter only `minecraft:stone`; use `minecraft:air destroy` (in a safe range like `~-2 ~0 ~-2 ~2 ~3 ~2` so it doesn't destroy the bedrock floor under the player unless asked to dig down) or appropriate `#minecraft:mineable/...` tags.
				3. Every single command MUST pass Minecraft 26.3's strict Brigadier CommandDispatcher and vanilla registry checks!

				Valid Triggers:
				%s

				Target Item: %s

				Execution Environment & Placeholders:
				- Each command runs from the player's position and eye rotation (`@s` is the player).
				- `[delay=T] <command>` (optional prefix, e.g. `[delay=20] ...`): executes <command> after T ticks (1..600). Placeholders like `{{tx}}` resolve at trigger time; `@s` resolves to the player when the delayed command executes.
				- `{{self}}` : player's UUID (use in `by {{self}}` so kills/aggro belong to the player)
				- `{{self_name}}` : player's scoreboard name
				- `{{target}}` : hit/nearest target entity UUID (if no target exists, commands containing `{{target}}` are automatically skipped; therefore use `{{tx}} {{ty}} {{tz}}` or `{{bx}} {{by}} {{bz}}` for aim-based AoE!)
				- `{{tx}} {{ty}} {{tz}}` : decimal position of target entity OR player's look aim point (max 24m, ALWAYS available)
				- `{{bx}} {{by}} {{bz}}` : INTEGER block coordinates of mined block (MINE) / targeted block / target's block (BEST for `setblock` and `fill`!)
				- `{{x}} {{y}} {{z}}` : player's decimal position
				- `{{px}} {{py}} {{pz}}` : player's integer block position
				- `{{power}}` : integer power 1..10
				- `{{sec}}` : integer seconds

				STRICT MC 26.3 SYNTAX & GOTCHA RULES (Read Carefully!):
				A. `damage` ONLY accepts ONE entity!
				   - WRONG (FAILS): `damage @e[type=!player,distance=..5] 6 minecraft:magic by @s`
				   - RIGHT (ALWAYS DO THIS FOR AOE): `execute positioned {{tx}} {{ty}} {{tz}} as @e[type=!player,type=!item,type=!experience_orb,type=!armor_stand,distance=..5] run damage @s 6 minecraft:magic by {{self}}`
				   - Single target: `damage {{target}} 6 minecraft:player_attack by {{self}}`
				   - Valid `damage` types: `minecraft:magic`, `minecraft:indirect_magic`, `minecraft:lightning_bolt`, `minecraft:explosion`, `minecraft:player_explosion`, `minecraft:player_attack`, `minecraft:in_fire`, `minecraft:on_fire`, `minecraft:lava`, `minecraft:freeze`, `minecraft:sonic_boom`, `minecraft:wither`, `minecraft:dragon_breath`, `minecraft:falling_anvil`, `minecraft:wind_charge`, `minecraft:generic`, `minecraft:mace_smash`

				B. Safe Teleport / Dash (NO wall suffocation!):
				   - Always check destination air before teleporting forward:
				     `execute at @s positioned ^ ^ ^4 if block ~ ~ ~ #minecraft:air if block ~ ~1 ~ #minecraft:air run tp @s ~ ~ ~`
				   - Or chain multi-step air checks so short obstacles don't block the whole dash:
				     `execute at @s positioned ^ ^ ^2 if block ~ ~ ~ #minecraft:air if block ~ ~1 ~ #minecraft:air run tp @s ~ ~ ~`
				     `execute at @s positioned ^ ^ ^2 if block ~ ~ ~ #minecraft:air if block ~ ~1 ~ #minecraft:air run tp @s ~ ~ ~`
				   - Upward leap: `execute at @s if block ~ ~2 ~ #minecraft:air if block ~ ~3 ~ #minecraft:air run tp @s ~ ~2.5 ~` + `effect give @s minecraft:slow_falling 4 0 true`

				C. Valid MC 26.3 Particle IDs (no invented names!):
				   - `minecraft:flame`, `minecraft:soul_fire_flame`, `minecraft:copper_fire_flame`, `minecraft:cherry_leaves`, `minecraft:snowflake`, `minecraft:sweep_attack`, `minecraft:crit`, `minecraft:enchanted_hit`, `minecraft:explosion`, `minecraft:explosion_emitter`, `minecraft:sonic_boom`, `minecraft:gust`, `minecraft:gust_emitter_large`, `minecraft:electric_spark`, `minecraft:portal`, `minecraft:reverse_portal`, `minecraft:witch`, `minecraft:end_rod`, `minecraft:totem_of_undying`, `minecraft:heart`, `minecraft:firework`, `minecraft:cloud`, `minecraft:large_smoke`, `minecraft:soul`, `minecraft:sculk_soul`, `minecraft:wax_on`
				   - Colored dust syntax: `particle minecraft:dust{color:[1.0,0.2,0.5],scale:1.5} ~ ~1 ~ 1.0 0.5 1.0 0 30`

				D. Valid MC 26.3 Sound IDs (MUST exist in BuiltInRegistries.SOUND_EVENT!):
				   - `minecraft:entity.lightning_bolt.thunder`, `minecraft:entity.generic.explode`, `minecraft:entity.ender_dragon.growl`, `minecraft:entity.enderman.teleport`, `minecraft:entity.blaze.shoot`, `minecraft:entity.wither.shoot`, `minecraft:entity.warden.sonic_boom`, `minecraft:entity.player.attack.sweep`, `minecraft:entity.wind_charge.wind_burst`, `minecraft:item.trident.thunder`, `minecraft:block.glass.break`, `minecraft:block.anvil.land`, `minecraft:block.amethyst_block.chime`, `minecraft:entity.experience_orb.pickup`, `minecraft:entity.wolf.ambient`, `minecraft:entity.evoker.cast_spell`
				   - Syntax: `execute at @s run playsound minecraft:entity.warden.sonic_boom player @a ~ ~ ~ 0.9 1.0`

				E. Text Components in MC 26.3 use SNBT:
				   - Actionbar: `title @s actionbar {text:"蒼穹斬！",color:"aqua"}`
				   - Tellraw: `tellraw @s {text:"効果発動",color:"gold"}`

				F. Other Handy Patterns:
				   - Lightning: `execute positioned {{tx}} {{ty}} {{tz}} run summon minecraft:lightning_bolt ~ ~ ~`
				   - Instant small TNT: `execute positioned {{tx}} {{ty}} {{tz}} run summon minecraft:tnt ~ ~ ~ {fuse:15}`
				   - Evoker fangs line: `execute at @s positioned ^ ^ ^2 run summon minecraft:evoker_fangs ~ ~ ~` + `^ ^ ^4` + `^ ^ ^6`
				   - Temporary ice prison / wall (cleaned up with `[delay=80]`!):
				     `execute positioned {{bx}} {{by}} {{bz}} run fill ~-1 ~ ~-1 ~1 ~2 ~1 minecraft:ice keep`
				     `[delay=80] execute positioned {{bx}} {{by}} {{bz}} run fill ~-1 ~ ~-1 ~1 ~2 ~1 minecraft:air replace minecraft:ice`
				   - Temporary ally summon (cleaned up with `[delay=200]`!):
				     `execute at @s run summon minecraft:wolf ~ ~ ~ {Tags:["eff_tmp"]}`
				     `[delay=200] kill @e[type=minecraft:wolf,tag=eff_tmp,distance=..64]`
				   - Status effects: `effect give @s minecraft:speed 6 1 true` or `execute positioned {{tx}} {{ty}} {{tz}} run effect give @e[type=!player,distance=..5] minecraft:slowness 5 2`
				     (Valid: `speed`, `slowness`, `haste`, `strength`, `regeneration`, `resistance`, `fire_resistance`, `jump_boost`, `invisibility`, `blindness`, `darkness`, `night_vision`, `poison`, `wither`, `glowing`, `levitation`, `slow_falling`, `wind_charged`, `absorption`, `saturation`, `instant_health`, `instant_damage`)

				Trigger & Cooldown Design Rules:
				- Choose the single best Trigger from Valid Triggers (`HIT` when hitting enemies, `HURT` when taking damage, `USE` on right-click, `KILL` on killing, `MINE` when breaking blocks, `MOVE` while walking/moving, `PASSIVE` continuously while equipped/held, `SNEAK` when sneaking, `LAND` on landing, `JUMP` on jump).
				- IMPORTANT for `MOVE` and `PASSIVE`: Because they fire repeatedly, set a sensible `cd` (e.g. `20`..`100` ticks), keep visuals subtle (no `title` spam, low volume `0.3`), and avoid spamming permanent blocks/mobs.
				- For `USE`, `HIT`, `KILL`, `MINE`, `SNEAK`, `JUMP`, `LAND`, `HURT`: make the ability satisfying and faithful to the user's fantasy!
				- Do NOT target `@p` randomly when `@s` is meant; exclude players/items/XP when attacking `@e`.

				Safety Rules:
				1. NEVER use server-admin commands (`stop`, `op`, `deop`, `ban`, `kick`, `gamerule`, `reload`, `gamemode`, `tick`, `worldborder`, etc.).
				2. NEVER run bare `kill @a`, `kill @e`, `clear @a`.
				3. Max 20 commands, each under 400 characters. No leading `/`.
				4. Set "name" to a cool short Japanese skill name (max 12 chars).

				Output MUST be ONLY valid JSON matching this schema:
				{
				  "trigger": "TRIGGER_NAME",
				  "action": "COMMAND",
				  "name": "桜花雷撃",
				  "commands": [
				    "command 1",
				    "[delay=20] command 2"
				  ],
				  "power": 3,
				  "seconds": 5,
				  "chance": 100,
				  "cd": 40
				}

				User text: %s
				""".formatted(triggersList, itemInfo, GSON.toJson(userText));
	}

	private static String callGeminiApi(String prompt) throws IOException, InterruptedException {
		return callGeminiApiRaw(prompt, false);
	}

	private static String callGeminiApiRaw(String prompt, boolean isTest) throws IOException, InterruptedException {
		String key = getApiKey();
		String model = getModel();
		String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent";

		JsonObject part = new JsonObject();
		part.addProperty("text", prompt);
		JsonArray parts = new JsonArray();
		parts.add(part);

		JsonObject content = new JsonObject();
		content.add("parts", parts);
		JsonArray contents = new JsonArray();
		contents.add(content);

		JsonObject genConfig = new JsonObject();
		genConfig.addProperty("responseMimeType", "application/json");
		genConfig.addProperty("temperature", 0.15);

		JsonObject payload = new JsonObject();
		payload.add("contents", contents);
		payload.add("generationConfig", genConfig);

		// ネイティブの Gemini API エンドポイントでは AQ. 形式・AIza 形式ともに x-goog-api-key ヘッダーで認証する
		HttpRequest req = HttpRequest.newBuilder()
				.uri(URI.create(url))
				.header("Content-Type", "application/json; charset=UTF-8")
				.header("x-goog-api-key", key)
				.POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload), StandardCharsets.UTF_8))
				.timeout(Duration.ofSeconds(isTest ? 10 : 25))
				.build();

		HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
			throw new IOException("HTTP " + resp.statusCode() + " (model=" + model + "): " + extractApiError(resp.body()));
		}
		return resp.body();
	}

	private static String extractApiError(String body) {
		try {
			JsonObject obj = JsonParser.parseString(body).getAsJsonObject();
			if (obj.has("error") && obj.get("error").isJsonObject()) {
				JsonObject err = obj.getAsJsonObject("error");
				if (err.has("message")) {
					return err.get("message").getAsString();
				}
			}
		} catch (Exception ignored) {
		}
		return body.length() > 160 ? body.substring(0, 160) + "..." : body;
	}

	private static String extractCandidateText(String apiBody) {
		try {
			JsonObject root = JsonParser.parseString(apiBody).getAsJsonObject();
			JsonArray candidates = root.getAsJsonArray("candidates");
			if (candidates == null || candidates.isEmpty()) {
				return null;
			}
			JsonObject content = candidates.get(0).getAsJsonObject().getAsJsonObject("content");
			if (content == null) {
				return null;
			}
			JsonArray parts = content.getAsJsonArray("parts");
			if (parts == null || parts.isEmpty()) {
				return null;
			}
			return parts.get(0).getAsJsonObject().get("text").getAsString();
		} catch (Exception e) {
			EffectMod.LOGGER.warn("Failed to extract candidate text from Gemini response: " + apiBody, e);
			return null;
		}
	}

	private static Entry parseEntryJson(String originalText, String jsonText, ItemStack targetItem) {
		try {
			String clean = jsonText.trim();
			Matcher mBlock = JSON_BLOCK.matcher(clean);
			if (mBlock.find()) {
				clean = mBlock.group(1).trim();
			}

			JsonElement elem = JsonParser.parseString(clean);
			if (elem.isJsonObject() && elem.getAsJsonObject().has("candidates")) {
				String inner = extractCandidateText(clean);
				if (inner == null) {
					return null;
				}
				return parseEntryJson(originalText, inner, targetItem);
			}
			if (!elem.isJsonObject()) {
				return null;
			}

			JsonObject obj = elem.getAsJsonObject();
			String trigger = getString(obj, "trigger", "USE");
			String action = getString(obj, "action", "COMMAND");
			String arg = getString(obj, "arg", "");
			String skillName = getString(obj, "name", "AIコマンド");
			int power = getInt(obj, "power", 1);
			int seconds = getInt(obj, "seconds", 0);
			int chance = getInt(obj, "chance", 100);
			int cd = getInt(obj, "cd", 0);

			// トリガーの正規化
			try {
				trigger = Parser.Trigger.valueOf(trigger.toUpperCase(Locale.ROOT)).name();
			} catch (IllegalArgumentException e) {
				trigger = Parser.Trigger.USE.name();
			}

			// AI生成では常に COMMAND のみを許可する
			if (!"COMMAND".equalsIgnoreCase(action)) {
				return null;
			}

			String cmdJson = null;
			if (obj.has("commands") && obj.get("commands").isJsonArray()) {
				cmdJson = CommandSkill.sanitizeAndSerialize(skillName, obj.getAsJsonArray("commands"));
			} else if (!arg.isEmpty()) {
				try {
					JsonElement cmdElem = JsonParser.parseString(arg);
					if (cmdElem.isJsonObject()) {
						JsonObject co = cmdElem.getAsJsonObject();
						String n = getString(co, "name", skillName);
						if (co.has("commands") && co.get("commands").isJsonArray()) {
							cmdJson = CommandSkill.sanitizeAndSerialize(n, co.getAsJsonArray("commands"));
						}
					}
				} catch (Exception ignored) {
				}
			}
			if (cmdJson == null) {
				return null;
			}

			power = Math.max(1, Math.min(10, power));
			seconds = Math.max(0, Math.min(300, seconds));
			chance = Math.max(1, Math.min(100, chance));
			cd = Math.max(0, Math.min(1200, cd));

			return new Entry(originalText.strip(), trigger, Parser.Action.COMMAND.name(), cmdJson, power, seconds, chance, cd);
		} catch (Exception e) {
			EffectMod.LOGGER.warn("Failed to parse Gemini JSON: " + jsonText, e);
			return null;
		}
	}

	private static String toCompactJson(Entry e) {
		JsonObject obj = new JsonObject();
		obj.addProperty("trigger", e.trigger());
		obj.addProperty("action", e.action());
		obj.addProperty("arg", e.arg());
		obj.addProperty("power", e.power());
		obj.addProperty("seconds", e.seconds());
		obj.addProperty("chance", e.chance());
		obj.addProperty("cd", e.cd());
		return GSON.toJson(obj);
	}

	private static String getString(JsonObject obj, String key, String def) {
		if (obj.has(key) && !obj.get(key).isJsonNull()) {
			return obj.get(key).getAsString().trim();
		}
		return def;
	}

	private static int getInt(JsonObject obj, String key, int def) {
		if (obj.has(key) && !obj.get(key).isJsonNull()) {
			try {
				return obj.get(key).getAsInt();
			} catch (Exception ignored) {
			}
		}
		return def;
	}
}
