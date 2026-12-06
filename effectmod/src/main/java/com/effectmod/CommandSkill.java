package com.effectmod;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * AIが入力文章から生成した Minecraft バニラコマンド列を検証・実行するエンジン。
 * 遅延実行記法 `[delay=<ticks>] <command>` および各種実行時プレースホルダーに対応する。
 */
public final class CommandSkill {

	private static final Gson GSON = new Gson();
	public static final int MAX_COMMANDS = 20;
	public static final int MAX_CMD_LEN = 420;
	public static final int MAX_DELAY_TICKS = 600;

	/** サーバー破壊・管理操作・無制限破壊を防ぐための禁止コマンド一覧。 */
	private static final Set<String> BLOCKED_CMDS = Set.of(
			"stop", "restart", "op", "deop", "ban", "ban-ip", "banlist", "pardon", "pardon-ip",
			"kick", "whitelist", "save-off", "save-all", "save-on", "reload", "datapack",
			"forceload", "publish", "debug", "perf", "jfr", "gamerule", "worldborder",
			"setidletimeout", "transfer", "tick", "difficulty", "defaultgamemode", "gamemode");

	private static final Pattern DELAY_PREFIX = Pattern.compile("^\\s*\\[(?:delay\\s*=\\s*)?(\\d{1,4})t?\\]\\s*(.+)$",
			Pattern.CASE_INSENSITIVE);
	private static final Pattern UNKNOWN_PLACEHOLDER = Pattern.compile("\\{\\{[^}]+\\}\\}");
	private static final Pattern EXECUTE_RUN = Pattern.compile("\\brun\\s+([a-zA-Z0-9_:-]+)");
	private static final Pattern BARE_ALL_KILL = Pattern.compile("^kill\\s+@(a|e|p|s|r)(\\s|$)", Pattern.CASE_INSENSITIVE);
	private static final Pattern ALL_CLEAR = Pattern.compile("^clear\\s+@a(\\s|$)", Pattern.CASE_INSENSITIVE);
	private static final Pattern MULTI_DAMAGE = Pattern.compile("(?:^|\\brun\\s+)damage\\s+@(a|e)(\\[[^\\]]*\\])?",
			Pattern.CASE_INSENSITIVE);
	private static final Pattern AS_E_DAMAGE_BY_S = Pattern.compile(
			"\\bas\\s+@e\\[[^\\]]*\\].*\\brun\\s+damage\\s+@s\\b.*\\bby\\s+@s\\b", Pattern.CASE_INSENSITIVE);
	private static final Pattern PLAYSOUND_ID = Pattern.compile("(?:^|\\brun\\s+)playsound\\s+([a-z0-9_.-]+(?::[a-z0-9_./-]+)?)",
			Pattern.CASE_INSENSITIVE);

	private record ParsedDelay(int delayTicks, String body) {
	}

	private CommandSkill() {
	}

	/** 表示用のスキル名を取り出す。 */
	public static String nameOf(String arg) {
		if (arg == null || arg.isBlank()) {
			return "AIコマンド";
		}
		try {
			JsonElement elem = JsonParser.parseString(arg);
			if (elem.isJsonObject() && elem.getAsJsonObject().has("name")) {
				String n = elem.getAsJsonObject().get("name").getAsString().strip();
				if (!n.isEmpty()) {
					return n.length() > 16 ? n.substring(0, 16) : n;
				}
			}
		} catch (Exception ignored) {
		}
		return "AIコマンド";
	}

	/** 登録されているコマンド文字列の一覧を取り出す。 */
	public static List<String> commandsOf(String arg) {
		List<String> out = new ArrayList<>();
		if (arg == null || arg.isBlank()) {
			return out;
		}
		try {
			JsonElement elem = JsonParser.parseString(arg);
			if (elem.isJsonObject() && elem.getAsJsonObject().has("commands")) {
				JsonArray arr = elem.getAsJsonObject().getAsJsonArray("commands");
				for (JsonElement el : arr) {
					if (el.isJsonPrimitive()) {
						String c = el.getAsString().strip();
						if (!c.isEmpty()) {
							out.add(c);
						}
					}
				}
			}
		} catch (Exception ignored) {
		}
		return out;
	}

	/** AIが生成したスキル名とコマンド配列を検証してコンパクトなJSON文字列にする。 */
	public static String sanitizeAndSerialize(String rawName, JsonArray rawCommands) {
		if (rawCommands == null || rawCommands.isEmpty()) {
			return null;
		}
		String name = "AIコマンド";
		if (rawName != null && !rawName.isBlank()) {
			String s = rawName.strip();
			name = s.length() > 16 ? s.substring(0, 16) : s;
		}

		JsonArray outCmds = new JsonArray();
		for (int i = 0; i < rawCommands.size() && outCmds.size() < MAX_COMMANDS; i++) {
			if (!rawCommands.get(i).isJsonPrimitive()) {
				continue;
			}
			String clean = sanitizeCommand(rawCommands.get(i).getAsString());
			if (clean != null) {
				outCmds.add(clean);
			}
		}
		if (outCmds.isEmpty()) {
			return null;
		}

		JsonObject obj = new JsonObject();
		obj.addProperty("name", name);
		obj.add("commands", outCmds);
		return GSON.toJson(obj);
	}

	private static ParsedDelay splitDelay(String raw) {
		if (raw == null) {
			return new ParsedDelay(0, "");
		}
		String s = raw.strip();
		Matcher m = DELAY_PREFIX.matcher(s);
		if (m.matches()) {
			int ticks;
			try {
				ticks = Integer.parseInt(m.group(1));
			} catch (NumberFormatException ex) {
				ticks = 0;
			}
			ticks = Math.max(0, Math.min(MAX_DELAY_TICKS, ticks));
			return new ParsedDelay(ticks, m.group(2).strip());
		}
		return new ParsedDelay(0, s);
	}

	private static String sanitizeCommand(String raw) {
		if (raw == null) {
			return null;
		}
		ParsedDelay pd = splitDelay(raw);
		String safeBody = sanitizeBody(pd.body());
		if (safeBody == null) {
			return null;
		}
		return pd.delayTicks() > 0 ? "[delay=" + pd.delayTicks() + "] " + safeBody : safeBody;
	}

	private static String sanitizeBody(String rawBody) {
		if (rawBody == null) {
			return null;
		}
		String c = rawBody.strip();
		while (c.startsWith("/")) {
			c = c.substring(1).strip();
		}
		if (c.isEmpty() || c.length() > MAX_CMD_LEN || c.contains("\n") || c.contains("\r")) {
			return null;
		}
		String low = c.toLowerCase(Locale.ROOT);
		String head = low.split("\\s+", 2)[0];
		int colon = head.indexOf(':');
		if (colon >= 0) {
			head = head.substring(colon + 1);
		}
		if (BLOCKED_CMDS.contains(head)) {
			return null;
		}
		if (head.equals("execute")) {
			Matcher m = EXECUTE_RUN.matcher(low);
			while (m.find()) {
				String sub = m.group(1);
				int sc = sub.indexOf(':');
				if (sc >= 0) {
					sub = sub.substring(sc + 1);
				}
				if (BLOCKED_CMDS.contains(sub)) {
					return null;
				}
				String tail = low.substring(m.start(1));
				if (BARE_ALL_KILL.matcher(tail).find() || ALL_CLEAR.matcher(tail).find()) {
					return null;
				}
			}
		}
		if (BARE_ALL_KILL.matcher(low).find() || ALL_CLEAR.matcher(low).find()) {
			return null;
		}
		return c;
	}

	/**
	 * Minecraft 26.3 の実 CommandDispatcher とレジストリを使ってコマンド列を事前検証する。
	 *
	 * @return 全コマンドが有効な場合は null、エラーがある場合は具体的な修正ヒントを含むエラー文字列
	 */
	public static String validateCommands(MinecraftServer server, List<String> rawCmds) {
		if (rawCmds == null || rawCmds.isEmpty()) {
			return "コマンドが空です";
		}
		if (server == null) {
			return null;
		}
		CommandSourceStack dummySrc = server.createCommandSourceStack()
				.withPermission(PermissionSet.ALL_PERMISSIONS)
				.withSuppressedOutput();
		var dispatcher = server.getCommands().getDispatcher();

		List<String> errors = new ArrayList<>();
		for (int i = 0; i < rawCmds.size(); i++) {
			String raw = rawCmds.get(i);
			ParsedDelay pd = splitDelay(raw);
			String safeBody = sanitizeBody(pd.body());
			if (safeBody == null) {
				errors.add("cmd[" + (i + 1) + "]: 禁止コマンドまたは書式不正 (" + raw + ")");
				continue;
			}

			String testCmd = replacePlaceholdersForTest(safeBody);
			Matcher unk = UNKNOWN_PLACEHOLDER.matcher(testCmd);
			if (unk.find()) {
				errors.add("cmd[" + (i + 1) + "]: 未定義のプレースホルダー " + unk.group()
						+ " が含まれています。使用可能: {{self}}, {{self_name}}, {{target}}, {{x}} {{y}} {{z}}, {{px}} {{py}} {{pz}}, {{tx}} {{ty}} {{tz}}, {{bx}} {{by}} {{bz}}, {{power}}, {{sec}}");
				continue;
			}

			// 静的意味チェック: damage コマンドの単体制限と by @s ミスの検出
			Matcher md = MULTI_DAMAGE.matcher(testCmd);
			if (md.find()) {
				String selArgs = md.group(2) == null ? "" : md.group(2).toLowerCase(Locale.ROOT);
				if (!selArgs.contains("limit=1")) {
					errors.add("cmd[" + (i + 1) + "]: `damage @" + md.group(1)
							+ "` は複数エンティティに適用できず実行失敗します。必ず `execute positioned ... as @e[type=!player,distance=..R] run damage @s <amount> <type> by {{self}}` を使ってください。");
					continue;
				}
			}
			if (AS_E_DAMAGE_BY_S.matcher(testCmd).find()) {
				errors.add("cmd[" + (i + 1) + "]: `as @e[...]` 内で `by @s` を使うと攻撃者がモブ自身になります。`by {{self}}` を使用してください。");
				continue;
			}

			// playsound の存在しないIDを事前検出
			Matcher ps = PLAYSOUND_ID.matcher(testCmd);
			if (ps.find()) {
				String sndRaw = ps.group(1);
				Identifier sndId = sndRaw.contains(":") ? Identifier.tryParse(sndRaw)
						: Identifier.tryParse("minecraft:" + sndRaw);
				if (sndId == null || BuiltInRegistries.SOUND_EVENT.getOptional(sndId).isEmpty()) {
					errors.add("cmd[" + (i + 1) + "]: 不明なサウンドID `" + sndRaw
							+ "` です。バニラ 26.3 に実在するサウンドID（例: minecraft:entity.lightning_bolt.thunder, minecraft:entity.generic.explode, minecraft:entity.ender_dragon.growl など）に修正してください。");
					continue;
				}
			}

			String trimmed = Commands.trimOptionalPrefix(testCmd);
			ParseResults<CommandSourceStack> res = dispatcher.parse(trimmed, dummySrc);
			CommandSyntaxException syn = Commands.getParseException(res);
			if (syn != null) {
				errors.add("cmd[" + (i + 1) + "] `" + safeBody + "` -> 構文/IDエラー: " + syn.getMessage());
			}
		}

		return errors.isEmpty() ? null : String.join("\n", errors);
	}

	private static String replacePlaceholdersForTest(String cmd) {
		return cmd
				.replace("{{self}}", "00000000-0000-0000-0000-000000000001")
				.replace("{{target}}", "00000000-0000-0000-0000-000000000002")
				.replace("{{self_name}}", "Steve")
				.replace("{{x}}", "0.00")
				.replace("{{y}}", "64.00")
				.replace("{{z}}", "0.00")
				.replace("{{px}}", "0")
				.replace("{{py}}", "64")
				.replace("{{pz}}", "0")
				.replace("{{tx}}", "0.00")
				.replace("{{ty}}", "64.00")
				.replace("{{tz}}", "0.00")
				.replace("{{bx}}", "0")
				.replace("{{by}}", "64")
				.replace("{{bz}}", "0")
				.replace("{{power}}", "3")
				.replace("{{level}}", "3")
				.replace("{{sec}}", "5");
	}

	/** 発動本体：プレースホルダーを展開してサーバーコマンドを実行(または遅延予約)する。 */
	static void run(ServerPlayer p, ServerLevel lv, Entry e, LivingEntity target, BlockPos ctxPos) {
		List<String> cmds = commandsOf(e.arg());
		if (cmds.isEmpty()) {
			return;
		}
		MinecraftServer server = lv.getServer();
		if (server == null) {
			return;
		}

		LivingEntity resolvedTarget = target;
		if (resolvedTarget == null) {
			List<LivingEntity> front = Runner.frontTargets(p, lv, 24, null);
			if (!front.isEmpty()) {
				resolvedTarget = front.get(0);
			}
		}

		HitResult hit = p.pick(24.0, 1.0f, false);
		Vec3 tPos;
		BlockPos bPos;
		if (ctxPos != null) {
			bPos = ctxPos;
			tPos = resolvedTarget != null ? resolvedTarget.position() : Vec3.atCenterOf(ctxPos);
		} else if (resolvedTarget != null) {
			tPos = resolvedTarget.position();
			bPos = resolvedTarget.blockPosition();
		} else if (hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult bhr) {
			bPos = bhr.getBlockPos();
			tPos = hit.getLocation();
		} else {
			tPos = hit.getLocation();
			bPos = BlockPos.containing(tPos);
		}

		String selfUuid = p.getStringUUID();
		String selfName = p.getScoreboardName();
		String targetUuid = resolvedTarget != null ? resolvedTarget.getStringUUID() : null;
		String sx = fmt(p.getX());
		String sy = fmt(p.getY());
		String sz = fmt(p.getZ());
		String px = String.valueOf(p.getBlockX());
		String py = String.valueOf(p.getBlockY());
		String pz = String.valueOf(p.getBlockZ());
		String tx = fmt(tPos.x);
		String ty = fmt(tPos.y);
		String tz = fmt(tPos.z);
		String bx = String.valueOf(bPos.getX());
		String by = String.valueOf(bPos.getY());
		String bz = String.valueOf(bPos.getZ());
		String pw = String.valueOf(e.power());
		String sec = String.valueOf(e.seconds() > 0 ? e.seconds() : 5);

		boolean notifyFailure = !"PASSIVE".equals(e.trigger()) && !"MOVE".equals(e.trigger());

		for (String rawCmd : cmds) {
			ParsedDelay pd = splitDelay(rawCmd);
			String body = pd.body();
			if (body.contains("{{target}}") && targetUuid == null) {
				continue;
			}
			String expanded = body
					.replace("{{self}}", selfUuid)
					.replace("{{self_name}}", selfName)
					.replace("{{x}}", sx)
					.replace("{{y}}", sy)
					.replace("{{z}}", sz)
					.replace("{{px}}", px)
					.replace("{{py}}", py)
					.replace("{{pz}}", pz)
					.replace("{{tx}}", tx)
					.replace("{{ty}}", ty)
					.replace("{{tz}}", tz)
					.replace("{{bx}}", bx)
					.replace("{{by}}", by)
					.replace("{{bz}}", bz)
					.replace("{{power}}", pw)
					.replace("{{level}}", pw)
					.replace("{{sec}}", sec);
			if (targetUuid != null) {
				expanded = expanded.replace("{{target}}", targetUuid);
			}

			String safeBody = sanitizeBody(expanded);
			if (safeBody == null) {
				continue;
			}

			if (pd.delayTicks() > 0) {
				Runner.scheduleCommand(lv, p, safeBody, pd.delayTicks(), notifyFailure);
			} else {
				executeSingle(server, p, safeBody, notifyFailure);
			}
		}
	}

	/** 単一の検証・展開済みバニラコマンドを実行する（遅延キューからも呼ばれる）。 */
	static void executeSingle(MinecraftServer server, ServerPlayer p, String safeBody, boolean notifyFailure) {
		if (server == null || p == null || !p.isAlive() || safeBody == null || safeBody.isBlank()) {
			return;
		}
		List<String> failures = new ArrayList<>();
		CommandSource capture = new CommandSource() {
			@Override
			public void sendSystemMessage(Component message) {
				failures.add(message.getString());
			}

			@Override
			public boolean acceptsSuccess() {
				return false;
			}

			@Override
			public boolean acceptsFailure() {
				return true;
			}

			@Override
			public boolean shouldInformAdmins() {
				return false;
			}
		};

		CommandSourceStack src = p.createCommandSourceStack()
				.withSource(capture)
				.withPermission(PermissionSet.ALL_PERMISSIONS)
				.withPosition(p.position())
				.withRotation(p.getRotationVector());

		String trimmed = Commands.trimOptionalPrefix(safeBody);
		try {
			var dispatcher = server.getCommands().getDispatcher();
			ParseResults<CommandSourceStack> parsed = dispatcher.parse(trimmed, src);
			CommandSyntaxException syn = Commands.getParseException(parsed);
			if (syn != null) {
				EffectMod.LOGGER.warn("AIコマンド構文エラー [/{}]: {}", trimmed, syn.getMessage());
				if (notifyFailure) {
					p.sendSystemMessage(Component.literal("§c[effectmod] コマンドエラー: " + syn.getMessage()));
				}
				return;
			}
			server.getCommands().performCommand(parsed, trimmed);
			if (!failures.isEmpty()) {
				for (String f : failures) {
					// 通常のターゲット不在(周囲に敵がいない等)はノイズになるためデバッグのみに留める
					if (isBenignNoTarget(f)) {
						EffectMod.LOGGER.debug("AIコマンド対象不在 [/{}]: {}", trimmed, f);
					} else {
						EffectMod.LOGGER.warn("AIコマンド実行失敗 [/{}]: {}", trimmed, f);
					}
				}
			}
		} catch (Exception ex) {
			EffectMod.LOGGER.warn("AIコマンド実行例外 [/{}]: {}", trimmed, ex.getMessage());
		}
	}

	private static boolean isBenignNoTarget(String msg) {
		if (msg == null) {
			return true;
		}
		String low = msg.toLowerCase(Locale.ROOT);
		return low.contains("no entity was found")
				|| low.contains("no player was found")
				|| low.contains("nothing changed")
				|| low.contains("no blocks were filled")
				|| low.contains("could not set the block")
				|| msg.contains("エンティティが見つかりません")
				|| msg.contains("プレイヤーが見つかりません")
				|| msg.contains("ブロックを変更できません")
				|| msg.contains("何も変わりませんでした");
	}

	private static String fmt(double d) {
		return String.format(Locale.ROOT, "%.2f", d);
	}
}
