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
import net.minecraft.world.item.ItemStack;

/**
 * Gemini API (無料枠) と連携して、どんな文章でも effectmod の効果に自動変換するクラス。
 * 一度解釈した文章は config/effectmod_gemini_cache.txt にキャッシュし、二度目以降は即座に返します。
 */
public final class GeminiClient {

	public static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";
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
						"# モデル例: gemini-3.5-flash-lite (無料枠推奨・高速) / gemini-3.8-flash (高精度)",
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
			Path f = FabricLoader.getInstance().getConfigDir().resolve("effectmod_gemini_cache.txt");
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
			EffectMod.LOGGER.warn("effectmod_gemini_cache.txt の読み込みに失敗しました", e);
		}
	}

	private static synchronized void saveCache(String key, String compactJson) {
		try {
			loadCache();
			cache.put(key.strip(), compactJson.strip());
			Path f = FabricLoader.getInstance().getConfigDir().resolve("effectmod_gemini_cache.txt");
			StringBuilder sb = new StringBuilder();
			for (Map.Entry<String, String> entry : cache.entrySet()) {
				sb.append(entry.getKey()).append('\t').append(entry.getValue()).append('\n');
			}
			Files.writeString(f, sb.toString(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			EffectMod.LOGGER.warn("effectmod_gemini_cache.txt の保存に失敗しました", e);
		}
	}

	public static synchronized Entry getCached(String text, ItemStack targetItem) {
		loadCache();
		if (text == null || text.isBlank()) {
			return null;
		}
		String rawJson = cache.get(text.strip());
		if (rawJson != null) {
			Entry e = parseEntryJson(text, rawJson, targetItem);
			if (e != null) {
				return e;
			}
		}
		return null;
	}

	/**
	 * Gemini API を非同期で呼び出して文章を効果に解釈します。
	 */
	public static CompletableFuture<Parser.Result> interpretAsync(String rawText, ItemStack targetItem) {
		String text = rawText == null ? "" : rawText.trim();
		if (text.isEmpty()) {
			return CompletableFuture.completedFuture(new Parser.Result(null, "文章を入力してください"));
		}

		// キャッシュにある場合は即座に返す
		Entry cached = getCached(text, targetItem);
		if (cached != null) {
			return CompletableFuture.completedFuture(new Parser.Result(cached, null));
		}

		if (!hasApiKey()) {
			return CompletableFuture.completedFuture(new Parser.Result(null,
					"解釈できませんでした。config/effectmod_gemini.txt に Gemini API キーを設定すると、どんな文章でも自動解釈できるようになります。"));
		}

		return CompletableFuture.supplyAsync(() -> {
			try {
				String prompt = buildPrompt(text, targetItem);
				String apiBody = callGeminiApi(prompt);
				String modelJsonText = extractCandidateText(apiBody);
				if (modelJsonText == null) {
					return new Parser.Result(null, "Gemini の応答からテキストを取り出せませんでした");
				}
				Entry entry = parseEntryJson(text, modelJsonText, targetItem);
				if (entry != null) {
					saveCache(text, toCompactJson(entry));
					return new Parser.Result(entry, null);
				}
				return new Parser.Result(null, "Gemini の解釈結果の解析に失敗しました");
			} catch (Exception e) {
				EffectMod.LOGGER.error("Gemini API の呼び出しエラー: {}", e.getMessage(), e);
				return new Parser.Result(null, "AI解釈エラー: " + e.getMessage());
			}
		});
	}

	private static String buildPrompt(String userText, ItemStack targetItem) {
		StringBuilder triggersList = new StringBuilder();
		for (Parser.Trigger t : Parser.Trigger.values()) {
			triggersList.append(t.name()).append(" (").append(t.label).append("), ");
		}

		String itemInfo = (targetItem == null || targetItem.isEmpty()) ? "なし (汎用アイテム)" : targetItem.getItem().toString();

		return """
				You are a Minecraft Java Edition (1.21+ / 26.3) command designer.
				Convert the user's arbitrary Japanese/English text into a sequence of vanilla Minecraft server commands that faithfully reproduce the requested ability!
				Do NOT pick pre-defined mod actions; ALWAYS set "action": "COMMAND" and create the effect purely using Minecraft commands.

				Valid Triggers:
				%s

				Target Item: %s

				Available runtime placeholders (automatically replaced when triggered):
				- @s : the player who owns the item (execution context is `at @s as @s`)
				- {{self}} : player's UUID
				- {{target}} : hit/nearest target entity UUID (commands using {{target}} are skipped if no target exists)
				- {{tx}} {{ty}} {{tz}} : target entity position, or the position the player is looking at (always available)
				- {{x}} {{y}} {{z}} : player's current position
				- {{power}} : integer power 1..10
				- {{sec}} : integer duration in seconds

				Command examples (use valid 1.21+ / 26.3 vanilla syntax, no leading slash):
				- Damage enemy: "damage {{target}} 6 minecraft:magic by @s"
				- AoE damage around aim/target: "execute positioned {{tx}} {{ty}} {{tz}} run damage @e[type=!player,distance=..4] 5 minecraft:explosion by @s"
				- Summon lightning: "execute positioned {{tx}} {{ty}} {{tz}} run summon minecraft:lightning_bolt ~ ~ ~"
				- Summon TNT / arrow / fireball / mob: "execute positioned {{tx}} {{ty}} {{tz}} run summon minecraft:tnt ~ ~ ~ {fuse:10}"
				- Potion effect (self / enemy): "effect give @s minecraft:speed 5 1 true", "execute positioned {{tx}} {{ty}} {{tz}} run effect give @e[type=!player,distance=..5] minecraft:blindness 4 0"
				- Particles (including colored dust): "particle minecraft:cherry_leaves ~ ~1 ~ 1.5 0.5 1.5 0.05 40", "particle minecraft:dust{color:[1.0,0.2,0.5],scale:1.5} ~ ~1 ~ 1.0 0.5 1.0 0 30"
				- Sound: "playsound minecraft:entity.ender_dragon.growl player @a ~ ~ ~ 1.0 1.2"
				- Movement / teleport: "execute at @s positioned ^ ^0.4 ^-2 run tp @s ~ ~ ~", "execute at @s run tp @s ^ ^ ^6"
				- Blocks (keep small!): "execute positioned {{tx}} {{ty}} {{tz}} run setblock ~ ~ ~ minecraft:cobweb keep"
				- Actionbar message: "title @s actionbar {\\"text\\":\\"スキル発動！\\",\\"color\\":\\"gold\\"}"

				Safety Rules:
				1. NEVER use server-admin commands (stop, op, ban, kick, gamerule, reload, etc.).
				2. ALWAYS exclude players when targeting @e (e.g. @e[type=!player,distance=..8]). NEVER run bare `kill @a` or `kill @e`.
				3. Max 8 commands, each under 280 characters.
				4. Choose the best matching Trigger from Valid Triggers.
				5. Provide a short, cool Japanese skill name in "name" (max 12 chars).

				Output MUST be ONLY valid JSON:
				{
				  "trigger": "TRIGGER_NAME",
				  "action": "COMMAND",
				  "name": "桜花雷撃",
				  "commands": [
				    "command 1",
				    "command 2"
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
		genConfig.addProperty("temperature", 0.2);

		JsonObject payload = new JsonObject();
		payload.add("contents", contents);
		payload.add("generationConfig", genConfig);

		// ネイティブの Gemini API エンドポイントでは AQ. 形式・AIza 形式ともに x-goog-api-key ヘッダーで認証する
		// (Authorization: Bearer を付けると AQ. キーでも OAuth トークンとして扱われ 401 エラーになるため使用しない)
		HttpRequest req = HttpRequest.newBuilder()
				.uri(URI.create(url))
				.header("Content-Type", "application/json; charset=UTF-8")
				.header("x-goog-api-key", key)
				.POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload), StandardCharsets.UTF_8))
				.timeout(Duration.ofSeconds(isTest ? 10 : 20))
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
			// 旧キャッシュ形式(APIレスポンス全体が保存されていた場合)への互換対応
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

			// バリデーション
			try {
				Parser.Trigger.valueOf(trigger);
			} catch (IllegalArgumentException e) {
				trigger = Parser.Trigger.USE.name();
			}

			Parser.Action act;
			try {
				act = Parser.Action.valueOf(action);
			} catch (IllegalArgumentException e) {
				act = Parser.Action.COMMAND;
			}
			if (!act.usableOn(targetItem)) {
				return null;
			}

			if (act == Parser.Action.COMMAND) {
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
				arg = cmdJson;
			}

			power = Math.max(1, Math.min(10, power));
			seconds = Math.max(0, Math.min(300, seconds));
			chance = Math.max(1, Math.min(100, chance));
			cd = Math.max(0, Math.min(1200, cd));

			return new Entry(originalText.strip(), trigger, act.name(), arg, power, seconds, chance, cd);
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
