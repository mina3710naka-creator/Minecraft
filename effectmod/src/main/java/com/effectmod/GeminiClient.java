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
		StringBuilder actionsList = new StringBuilder();
		for (Parser.Action a : Parser.Action.values()) {
			if (!a.usableOn(targetItem)) {
				continue;
			}
			actionsList.append(a.name()).append(" (").append(a.label).append("), ");
		}

		StringBuilder triggersList = new StringBuilder();
		for (Parser.Trigger t : Parser.Trigger.values()) {
			triggersList.append(t.name()).append(" (").append(t.label).append("), ");
		}

		String itemInfo = (targetItem == null || targetItem.isEmpty()) ? "なし (汎用アイテム)" : targetItem.getItem().toString();

		return """
				You are an RPG game ability creator & interpreter for Minecraft.
				Convert the user's arbitrary text into the best matching game ability settings.
				If an existing single Action in Valid Actions matches well, use it.
				If the user asks for a NEW, unique, multi-step, or creative effect not covered by a single Valid Action (e.g. combining movement + particles + debuff + sound, backstep, custom visual flair, unusual combinations), set "action": "CUSTOM" and design a brand-new ability in the "custom" object!

				Valid Triggers:
				%s

				Valid Actions (available for this item):
				%s

				Target Item: %s

				Rules:
				1. trigger: Choose the most fitting Trigger name from Valid Triggers.
				2. action: Choose a Valid Action name, OR "CUSTOM" to invent a new composite ability.
				3. arg (only when action is NOT CUSTOM):
				   - For POTION: "<potion_id>;<self|target>" (e.g. "speed;self", "poison;target", "regeneration;self")
				   - For PLACE: "<minecraft:block_id>;<FEET|TARGET|WALL|AROUND|FRONT>;<1 for temp, 0 for perm>"
				   - Otherwise "".
				4. custom (REQUIRED when action is "CUSTOM", omit otherwise):
				   {
				     "name": "<short Japanese skill name, max 12 chars>",
				     "steps": [ ... 1 to 6 steps ... ]
				   }
				   Available step ops:
				   - {"op":"DAMAGE", "who":"TARGET|NEAR|TARGET_NEAR|FRONT", "radius":4, "amount":5, "kind":"physical|magic|fire|lightning|explosion"}
				   - {"op":"POTION", "who":"SELF|TARGET|NEAR|ALLY", "id":"<effect_id e.g. speed/invisibility/levitation/blindness/glowing/poison/wither/resistance/regeneration/slow_falling>", "sec":5, "amp":0, "radius":5}
				   - {"op":"LAUNCH", "who":"SELF|TARGET|NEAR|PULL", "forward":1.2, "up":0.5, "away":1.0, "radius":5} (negative forward = backstep!)
				   - {"op":"IGNITE", "who":"TARGET|NEAR|TARGET_NEAR", "sec":4, "radius":4}
				   - {"op":"FREEZE", "who":"TARGET|NEAR|TARGET_NEAR", "sec":4, "radius":4}
				   - {"op":"HEAL", "who":"SELF|ALLY", "amount":4, "radius":6}
				   - {"op":"FEED", "amount":4}
				   - {"op":"CLEANSE"}
				   - {"op":"LIGHTNING", "where":"TARGET|SELF", "count":1}
				   - {"op":"EXPLODE", "where":"TARGET|SELF", "radius":3.5, "amount":6}
				   - {"op":"FIREBALL", "count":1}
				   - {"op":"TELEPORT", "mode":"FORWARD|BEHIND", "dist":8}
				   - {"op":"PLACE", "id":"minecraft:<block_id>", "where":"FEET|TARGET|AROUND|WALL|FRONT", "temp":true, "sec":8}
				   - {"op":"FIREWORK", "count":1}
				   - {"op":"SUMMON_WOLF", "sec":20}
				   - {"op":"REPAIR", "amount":10}
				   - {"op":"PARTICLE", "where":"SELF|TARGET|FRONT|LINE", "id":"<particle_id e.g. cherry_leaves/soul_fire_flame/end_rod/sonic_boom/heart/portal/snowflake/dragon_breath/witch/electric_spark>", "shape":"burst|ring|line|rise", "count":24, "radius":2.5}
				   - {"op":"SOUND", "id":"<sound_id e.g. entity.ender_dragon.growl/block.amethyst_block.chime/entity.enderman.teleport/block.bell.use/entity.lightning_bolt.thunder>", "pitch":1.0}
				5. power: Integer 1 to 5 (or up to 10 for very grand descriptions).
				6. seconds: Duration in seconds (0 to 10).
				7. chance: Activation probability percentage (1 to 100, default 100).
				8. cd: Cooldown in game ticks (20 ticks = 1 second, e.g. 0, 40, 100).

				Output MUST be ONLY valid JSON:
				{
				  "trigger": "TRIGGER_NAME",
				  "action": "ACTION_NAME_OR_CUSTOM",
				  "arg": "",
				  "power": 3,
				  "seconds": 0,
				  "chance": 100,
				  "cd": 40
				}

				User text: %s
				""".formatted(triggersList, actionsList, itemInfo, GSON.toJson(userText));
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
			String action = getString(obj, "action", "SLASH");
			String arg = getString(obj, "arg", "");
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
				act = Parser.Action.SLASH;
			}
			if (!act.usableOn(targetItem)) {
				return null;
			}

			if (act == Parser.Action.CUSTOM) {
				String customJson = null;
				if (obj.has("custom") && obj.get("custom").isJsonObject()) {
					customJson = CustomSkill.sanitizeAndSerialize(obj.getAsJsonObject("custom"));
				} else if (!arg.isEmpty()) {
					try {
						JsonElement customElem = JsonParser.parseString(arg);
						if (customElem.isJsonObject()) {
							customJson = CustomSkill.sanitizeAndSerialize(customElem.getAsJsonObject());
						}
					} catch (Exception ignored) {
					}
				}
				if (customJson == null) {
					return null;
				}
				arg = customJson;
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
