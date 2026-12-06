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

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * AIが入力文章から生成した Minecraft バニラコマンド列を実行するエンジン。
 */
public final class CommandSkill {

	private static final Gson GSON = new Gson();
	private static final int MAX_COMMANDS = 8;
	private static final int MAX_CMD_LEN = 300;

	/** サーバー破壊・管理操作・無制限破壊を防ぐための禁止コマンド一覧。 */
	private static final Set<String> BLOCKED_CMDS = Set.of(
			"stop", "restart", "op", "deop", "ban", "ban-ip", "banlist", "pardon", "pardon-ip",
			"kick", "whitelist", "save-off", "save-all", "save-on", "reload", "datapack",
			"forceload", "publish", "debug", "perf", "jfr", "gamerule", "worldborder",
			"setidletimeout", "transfer", "tick", "difficulty", "defaultgamemode", "gamemode");

	private static final Pattern EXECUTE_RUN = Pattern.compile("\\brun\\s+([a-zA-Z0-9_:-]+)");
	private static final Pattern BARE_ALL_KILL = Pattern.compile("^kill\\s+@(a|e|p|s|r)(\\s|$)", Pattern.CASE_INSENSITIVE);
	private static final Pattern ALL_CLEAR = Pattern.compile("^clear\\s+@a(\\s|$)", Pattern.CASE_INSENSITIVE);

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

	private static String sanitizeCommand(String raw) {
		if (raw == null) {
			return null;
		}
		String c = raw.strip();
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

	/** 発動本体：プレースホルダーを展開してサーバーコマンドを実行する。 */
	static void run(ServerPlayer p, ServerLevel lv, Entry e, LivingEntity target) {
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
			List<LivingEntity> front = Runner.frontTargets(p, lv, 16, null);
			if (!front.isEmpty()) {
				resolvedTarget = front.get(0);
			}
		}

		Vec3 tPos = resolvedTarget != null ? resolvedTarget.position() : Runner.targetPos(p, null);
		String selfUuid = p.getStringUUID();
		String targetUuid = resolvedTarget != null ? resolvedTarget.getStringUUID() : null;
		String sx = fmt(p.getX());
		String sy = fmt(p.getY());
		String sz = fmt(p.getZ());
		String tx = fmt(tPos.x);
		String ty = fmt(tPos.y);
		String tz = fmt(tPos.z);
		String pw = String.valueOf(e.power());
		String sec = String.valueOf(e.seconds() > 0 ? e.seconds() : 5);

		CommandSourceStack src = p.createCommandSourceStack()
				.withPermission(LevelBasedPermissionSet.GAMEMASTER)
				.withSuppressedOutput();

		for (String rawCmd : cmds) {
			if (rawCmd.contains("{{target}}") && targetUuid == null) {
				continue;
			}
			String cmd = rawCmd
					.replace("{{self}}", selfUuid)
					.replace("{{x}}", sx)
					.replace("{{y}}", sy)
					.replace("{{z}}", sz)
					.replace("{{tx}}", tx)
					.replace("{{ty}}", ty)
					.replace("{{tz}}", tz)
					.replace("{{power}}", pw)
					.replace("{{level}}", pw)
					.replace("{{sec}}", sec);
			if (targetUuid != null) {
				cmd = cmd.replace("{{target}}", targetUuid);
			}
			String safe = sanitizeCommand(cmd);
			if (safe == null) {
				continue;
			}
			try {
				server.getCommands().performPrefixedCommand(src, "/" + safe);
			} catch (Exception ex) {
				EffectMod.LOGGER.warn("AIコマンド実行失敗 [{}]: {}", safe, ex.getMessage());
			}
		}
	}

	private static String fmt(double d) {
		return String.format(Locale.ROOT, "%.2f", d);
	}
}
