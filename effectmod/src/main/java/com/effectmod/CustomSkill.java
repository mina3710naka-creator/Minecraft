package com.effectmod;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * AIが複数のパーツ(ダメージ・移動・状態異常・地形変化・演出)を組み合わせて
 * 新しく創り出したオリジナル効果(Action.CUSTOM)の検証・実行エンジン。
 */
public final class CustomSkill {

	private static final Gson GSON = new Gson();
	private static final int MAX_STEPS = 6;

	private CustomSkill() {
	}

	/** 表示用のオリジナルスキル名を取り出す。 */
	public static String nameOf(String arg) {
		if (arg == null || arg.isBlank()) {
			return "AIオリジナル";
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
		return "AIオリジナル";
	}

	/** AIが返した custom JSON を安全な値へ検証・クランプしてコンパクトなJSON文字列にする。 */
	public static String sanitizeAndSerialize(JsonObject customObj) {
		if (customObj == null || !customObj.has("steps") || !customObj.get("steps").isJsonArray()) {
			return null;
		}
		String name = "AIオリジナル";
		if (customObj.has("name") && !customObj.get("name").isJsonNull()) {
			String raw = customObj.get("name").getAsString().strip();
			if (!raw.isEmpty()) {
				name = raw.length() > 16 ? raw.substring(0, 16) : raw;
			}
		}

		JsonArray rawSteps = customObj.getAsJsonArray("steps");
		JsonArray outSteps = new JsonArray();
		for (int i = 0; i < rawSteps.size() && outSteps.size() < MAX_STEPS; i++) {
			if (!rawSteps.get(i).isJsonObject()) {
				continue;
			}
			JsonObject s = sanitizeStep(rawSteps.get(i).getAsJsonObject());
			if (s != null) {
				outSteps.add(s);
			}
		}
		if (outSteps.isEmpty()) {
			return null;
		}
		JsonObject out = new JsonObject();
		out.addProperty("name", name);
		out.add("steps", outSteps);
		return GSON.toJson(out);
	}

	private static JsonObject sanitizeStep(JsonObject in) {
		String op = str(in, "op", "").toUpperCase(Locale.ROOT);
		if (op.isEmpty()) {
			return null;
		}
		JsonObject o = new JsonObject();
		o.addProperty("op", op);
		switch (op) {
			case "DAMAGE" -> {
				o.addProperty("who", oneOf(str(in, "who", "NEAR"), "TARGET", "NEAR", "TARGET_NEAR", "FRONT"));
				o.addProperty("radius", clamp(dbl(in, "radius", 4.0), 1.0, 8.0));
				o.addProperty("amount", clamp(dbl(in, "amount", 4.0), 1.0, 20.0));
				o.addProperty("kind", oneOf(str(in, "kind", "magic"), "physical", "magic", "fire", "lightning", "explosion"));
			}
			case "POTION" -> {
				String id = cleanIdPath(str(in, "id", "speed"));
				if (BuiltInRegistries.MOB_EFFECT.get(Identifier.tryParse("minecraft:" + id)).isEmpty()) {
					return null;
				}
				o.addProperty("who", oneOf(str(in, "who", "SELF"), "SELF", "TARGET", "NEAR", "ALLY"));
				o.addProperty("id", id);
				o.addProperty("sec", (int) clamp(dbl(in, "sec", 5), 1, 60));
				o.addProperty("amp", (int) clamp(dbl(in, "amp", 0), 0, 4));
				o.addProperty("radius", clamp(dbl(in, "radius", 5.0), 1.0, 10.0));
			}
			case "LAUNCH" -> {
				o.addProperty("who", oneOf(str(in, "who", "SELF"), "SELF", "TARGET", "NEAR", "PULL"));
				o.addProperty("forward", clamp(dbl(in, "forward", 0.0), -2.5, 2.5));
				o.addProperty("up", clamp(dbl(in, "up", 0.4), -1.5, 2.2));
				o.addProperty("away", clamp(dbl(in, "away", 0.0), -2.5, 2.5));
				o.addProperty("radius", clamp(dbl(in, "radius", 5.0), 1.0, 10.0));
			}
			case "IGNITE", "FREEZE" -> {
				o.addProperty("who", oneOf(str(in, "who", "TARGET"), "TARGET", "NEAR", "TARGET_NEAR"));
				o.addProperty("sec", (int) clamp(dbl(in, "sec", 4), 1, 15));
				o.addProperty("radius", clamp(dbl(in, "radius", 4.0), 1.0, 8.0));
			}
			case "HEAL" -> {
				o.addProperty("who", oneOf(str(in, "who", "SELF"), "SELF", "ALLY"));
				o.addProperty("amount", clamp(dbl(in, "amount", 4.0), 1.0, 20.0));
				o.addProperty("radius", clamp(dbl(in, "radius", 6.0), 1.0, 10.0));
			}
			case "FEED" -> o.addProperty("amount", (int) clamp(dbl(in, "amount", 4), 1, 20));
			case "CLEANSE" -> {
			}
			case "LIGHTNING" -> {
				o.addProperty("where", oneOf(str(in, "where", "TARGET"), "TARGET", "SELF"));
				o.addProperty("count", (int) clamp(dbl(in, "count", 1), 1, 5));
			}
			case "EXPLODE" -> {
				o.addProperty("where", oneOf(str(in, "where", "TARGET"), "TARGET", "SELF"));
				o.addProperty("radius", clamp(dbl(in, "radius", 3.5), 1.0, 6.0));
				o.addProperty("amount", clamp(dbl(in, "amount", 6.0), 1.0, 16.0));
			}
			case "FIREBALL" -> o.addProperty("count", (int) clamp(dbl(in, "count", 1), 1, 5));
			case "TELEPORT" -> {
				o.addProperty("mode", oneOf(str(in, "mode", "FORWARD"), "FORWARD", "BEHIND"));
				o.addProperty("dist", clamp(dbl(in, "dist", 8.0), 2.0, 20.0));
			}
			case "PLACE" -> {
				String okBlock = Parser.usableBlock(str(in, "id", "minecraft:ice"));
				if (okBlock == null) {
					return null;
				}
				o.addProperty("id", okBlock);
				o.addProperty("where", oneOf(str(in, "where", "FEET"), "FEET", "TARGET", "AROUND", "WALL", "FRONT"));
				o.addProperty("temp", !in.has("temp") || in.get("temp").getAsBoolean());
				o.addProperty("sec", (int) clamp(dbl(in, "sec", 8), 1, 30));
			}
			case "FIREWORK" -> o.addProperty("count", (int) clamp(dbl(in, "count", 1), 1, 3));
			case "SUMMON_WOLF" -> o.addProperty("sec", (int) clamp(dbl(in, "sec", 20), 5, 30));
			case "REPAIR" -> o.addProperty("amount", (int) clamp(dbl(in, "amount", 10), 1, 50));
			case "PARTICLE" -> {
				o.addProperty("where", oneOf(str(in, "where", "SELF"), "SELF", "TARGET", "FRONT", "LINE"));
				o.addProperty("id", cleanIdPath(str(in, "id", "enchant")));
				o.addProperty("shape", oneOf(str(in, "shape", "burst"), "burst", "ring", "sphere", "line", "rise"));
				o.addProperty("count", (int) clamp(dbl(in, "count", 20), 1, 60));
				o.addProperty("radius", clamp(dbl(in, "radius", 2.0), 0.5, 6.0));
			}
			case "SOUND" -> {
				o.addProperty("id", cleanIdPath(str(in, "id", "entity.player.levelup")));
				o.addProperty("pitch", clamp(dbl(in, "pitch", 1.0), 0.5, 2.0));
			}
			default -> {
				return null;
			}
		}
		return o;
	}

	/** 実行本体。 */
	static void run(ServerPlayer p, ServerLevel lv, Entry e, LivingEntity target, ItemStack stack) {
		if (e.arg() == null || e.arg().isBlank()) {
			return;
		}
		JsonObject root;
		try {
			root = JsonParser.parseString(e.arg()).getAsJsonObject();
		} catch (Exception ex) {
			return;
		}
		if (!root.has("steps") || !root.get("steps").isJsonArray()) {
			return;
		}
		JsonArray steps = root.getAsJsonArray("steps");
		int pw = e.power();
		float scale = 0.7f + pw * 0.15f; // power=2で1.0、power=5で1.45

		for (int i = 0; i < steps.size() && i < MAX_STEPS; i++) {
			if (!steps.get(i).isJsonObject()) {
				continue;
			}
			execStep(p, lv, e, target, stack, steps.get(i).getAsJsonObject(), scale);
		}
	}

	private static void execStep(ServerPlayer p, ServerLevel lv, Entry e, LivingEntity target, ItemStack stack, JsonObject s, float scale) {
		String op = str(s, "op", "");
		Vec3 look = p.getLookAngle();
		switch (op) {
			case "DAMAGE" -> {
				List<LivingEntity> ts = resolveTargets(p, lv, target, str(s, "who", "NEAR"), dbl(s, "radius", 4.0));
				float amt = (float) dbl(s, "amount", 4.0) * scale;
				DamageSource src = switch (str(s, "kind", "magic")) {
					case "physical" -> lv.damageSources().playerAttack(p);
					case "fire" -> lv.damageSources().inFire();
					case "lightning" -> lv.damageSources().lightningBolt();
					case "explosion" -> lv.damageSources().explosion(p, p);
					default -> lv.damageSources().indirectMagic(p, p);
				};
				for (LivingEntity t : ts) {
					Runner.hurt(lv, t, src, amt);
				}
			}
			case "POTION" -> {
				Identifier id = Identifier.tryParse("minecraft:" + str(s, "id", "speed"));
				Holder<MobEffect> eff = id == null ? null : BuiltInRegistries.MOB_EFFECT.get(id).orElse(null);
				if (eff == null) {
					return;
				}
				int ticks = Math.max(20, (e.seconds() > 0 ? e.seconds() : (int) dbl(s, "sec", 5)) * 20);
				int amp = Math.max(0, Math.min(4, (int) dbl(s, "amp", 0) + (e.power() >= 5 ? 1 : 0)));
				String who = str(s, "who", "SELF");
				if (who.equals("SELF")) {
					p.addEffect(new MobEffectInstance(eff, ticks, amp));
				} else if (who.equals("ALLY")) {
					double r = dbl(s, "radius", 6.0);
					for (ServerPlayer o : lv.players()) {
						if (o.isAlive() && o.distanceTo(p) <= r) {
							o.addEffect(new MobEffectInstance(eff, ticks, amp));
						}
					}
				} else {
					for (LivingEntity t : resolveTargets(p, lv, target, who, dbl(s, "radius", 5.0))) {
						t.addEffect(new MobEffectInstance(eff, ticks, amp));
					}
				}
			}
			case "LAUNCH" -> {
				String who = str(s, "who", "SELF");
				double fwd = dbl(s, "forward", 0.0);
				double up = dbl(s, "up", 0.4);
				double away = dbl(s, "away", 0.0);
				if (who.equals("SELF")) {
					Vec3 flat = new Vec3(look.x, 0, look.z);
					if (flat.lengthSqr() > 1e-4) {
						flat = flat.normalize();
					}
					Runner.fling(p, new Vec3(flat.x * fwd, up, flat.z * fwd));
				} else if (who.equals("PULL")) {
					for (LivingEntity t : Runner.near(lv, p.position(), dbl(s, "radius", 6.0), p)) {
						Vec3 d = p.position().subtract(t.position()).normalize();
						Runner.fling(t, new Vec3(d.x * Math.max(0.5, Math.abs(away)), up, d.z * Math.max(0.5, Math.abs(away))));
					}
				} else {
					for (LivingEntity t : resolveTargets(p, lv, target, who, dbl(s, "radius", 5.0))) {
						Vec3 d = t.position().subtract(p.position());
						Vec3 dir = d.lengthSqr() > 1e-4 ? new Vec3(d.x, 0, d.z).normalize() : new Vec3(look.x, 0, look.z).normalize();
						double sp = Math.abs(away) > 0.05 ? away : Math.max(0.4, fwd);
						Runner.fling(t, new Vec3(dir.x * sp, up, dir.z * sp));
					}
				}
			}
			case "IGNITE" -> {
				int sec = (int) dbl(s, "sec", 4);
				for (LivingEntity t : resolveTargets(p, lv, target, str(s, "who", "TARGET"), dbl(s, "radius", 4.0))) {
					t.igniteForSeconds(sec);
				}
			}
			case "FREEZE" -> {
				int sec = (int) dbl(s, "sec", 4);
				for (LivingEntity t : resolveTargets(p, lv, target, str(s, "who", "TARGET"), dbl(s, "radius", 4.0))) {
					t.setTicksFrozen(Math.min(300, 120 + sec * 20));
				}
			}
			case "HEAL" -> {
				float amt = (float) dbl(s, "amount", 4.0) * scale;
				if (str(s, "who", "SELF").equals("ALLY")) {
					double r = dbl(s, "radius", 6.0);
					for (ServerPlayer o : lv.players()) {
						if (o.isAlive() && o.distanceTo(p) <= r) {
							o.heal(amt);
						}
					}
				} else {
					p.heal(amt);
				}
			}
			case "FEED" -> p.getFoodData().eat((int) dbl(s, "amount", 4), 0.5f);
			case "CLEANSE" -> {
				List<Holder<MobEffect>> bad = new ArrayList<>();
				for (var inst : p.getActiveEffects()) {
					if (!inst.getEffect().value().isBeneficial()) {
						bad.add(inst.getEffect());
					}
				}
				bad.forEach(p::removeEffect);
				p.clearFire();
			}
			case "LIGHTNING" -> {
				Vec3 c = str(s, "where", "TARGET").equals("SELF") ? p.position() : Runner.targetPos(p, target);
				int n = (int) dbl(s, "count", 1);
				for (int k = 0; k < n; k++) {
					Vec3 pos = k == 0 ? c : c.add((p.getRandom().nextDouble() - 0.5) * 4, 0, (p.getRandom().nextDouble() - 0.5) * 4);
					LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(lv, EntitySpawnReason.TRIGGERED);
					if (bolt != null) {
						bolt.setPos(pos);
						bolt.setVisualOnly(true);
						lv.addFreshEntity(bolt);
					}
					for (LivingEntity t : Runner.near(lv, pos, 3.0, p)) {
						Runner.hurt(lv, t, lv.damageSources().lightningBolt(), 4f * scale);
					}
				}
			}
			case "EXPLODE" -> {
				Vec3 c = str(s, "where", "SELF").equals("SELF") ? p.position() : Runner.targetPos(p, target);
				double r = dbl(s, "radius", 3.5);
				float amt = (float) dbl(s, "amount", 6.0) * scale;
				for (LivingEntity t : Runner.near(lv, c, r, p)) {
					Runner.hurt(lv, t, lv.damageSources().explosion(p, p), amt);
				}
				lv.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.5, c.z, 1, 0, 0, 0, 0);
				Runner.sound(lv, c, SoundEvents.GENERIC_EXPLODE.value(), 0.9f, 1.0f);
			}
			case "FIREBALL" -> {
				int n = (int) dbl(s, "count", 1);
				for (int k = 0; k < n; k++) {
					Vec3 dir = look.yRot((float) Math.toRadians((k - (n - 1) / 2.0) * 10));
					SmallFireball fb = new SmallFireball(lv, p, dir);
					fb.setPos(p.getEyePosition().add(dir.scale(1.0)));
					lv.addFreshEntity(fb);
				}
			}
			case "TELEPORT" -> {
				if (str(s, "mode", "FORWARD").equals("BEHIND") && target != null) {
					Vec3 tl = new Vec3(target.getLookAngle().x, 0, target.getLookAngle().z).normalize();
					Vec3 at = target.position().subtract(tl.scale(1.5));
					p.teleportTo(lv, at.x, target.getY(), at.z, Set.of(), target.getYRot(), 0, true);
				} else {
					Runner.blink(p, lv, dbl(s, "dist", 8.0), look);
				}
			}
			case "PLACE" -> {
				String blockId = str(s, "id", "minecraft:ice");
				String where = str(s, "where", "FEET");
				boolean temp = !s.has("temp") || s.get("temp").getAsBoolean();
				int sec = (int) dbl(s, "sec", 8);
				Entry synth = new Entry(e.text(), e.trigger(), "PLACE", blockId + ";" + where + ";" + (temp ? 1 : 0),
						e.power(), sec, 100, 0);
				Runner.place(p, lv, synth, target);
			}
			case "FIREWORK" -> {
				Vec3 c = Runner.targetPos(p, target);
				int cnt = (int) dbl(s, "count", 1);
				for (int k = 0; k < cnt; k++) {
					lv.sendParticles(ParticleTypes.FIREWORK, c.x, c.y + 1.5 + k * 0.5, c.z, 50, 0.8, 0.8, 0.8, 0.1);
				}
				Runner.sound(lv, c, SoundEvents.FIREWORK_ROCKET_BLAST, 1.0f, 1.0f);
			}
			case "SUMMON_WOLF" -> {
				int sec = (int) dbl(s, "sec", 20);
				var w = EntityTypes.WOLF.create(lv, EntitySpawnReason.TRIGGERED);
				if (w != null) {
					w.setPos(p.getX() + (p.getRandom().nextDouble() - 0.5) * 2, p.getY(), p.getZ() + (p.getRandom().nextDouble() - 0.5) * 2);
					w.tame(p);
					lv.addFreshEntity(w);
					Runner.ENTS.add(new Runner.Summoned(w, lv.getGameTime() + sec * 20L));
				}
			}
			case "REPAIR" -> {
				if (stack != null && stack.isDamaged()) {
					stack.setDamageValue(Math.max(0, stack.getDamageValue() - (int) dbl(s, "amount", 10)));
				}
			}
			case "PARTICLE" -> emitParticle(p, lv, target, s);
			case "SOUND" -> {
				Identifier id = Identifier.tryParse("minecraft:" + str(s, "id", "entity.player.levelup"));
				SoundEvent ev = id == null ? null : BuiltInRegistries.SOUND_EVENT.get(id).map(Holder::value).orElse(null);
				if (ev != null) {
					Runner.sound(lv, p.position(), ev, 1.0f, (float) dbl(s, "pitch", 1.0));
				}
			}
		}
	}

	private static void emitParticle(ServerPlayer p, ServerLevel lv, LivingEntity target, JsonObject s) {
		Identifier id = Identifier.tryParse("minecraft:" + str(s, "id", "enchant"));
		ParticleType<?> pt = id == null ? null : BuiltInRegistries.PARTICLE_TYPE.get(id).map(Holder::value).orElse(null);
		ParticleOptions opts = pt instanceof ParticleOptions po ? po : ParticleTypes.ENCHANT;
		String where = str(s, "where", "SELF");
		String shape = str(s, "shape", "burst");
		int count = (int) dbl(s, "count", 20);
		double r = dbl(s, "radius", 2.0);
		Vec3 c = switch (where) {
			case "TARGET" -> Runner.targetPos(p, target).add(0, 1.0, 0);
			case "FRONT" -> p.getEyePosition().add(p.getLookAngle().scale(2.5));
			default -> p.position().add(0, 1.0, 0);
		};
		if (where.equals("LINE") || shape.equals("line")) {
			Vec3 start = p.getEyePosition().add(0, -0.2, 0);
			Vec3 end = target != null ? target.position().add(0, target.getBbHeight() / 2, 0) : start.add(p.getLookAngle().scale(Math.max(6.0, r * 3)));
			Vec3 diff = end.subtract(start);
			int steps = Math.min(30, Math.max(8, count));
			for (int i = 0; i <= steps; i++) {
				Vec3 ptPos = start.add(diff.scale((double) i / steps));
				lv.sendParticles(opts, ptPos.x, ptPos.y, ptPos.z, 1, 0.05, 0.05, 0.05, 0);
			}
			return;
		}
		if (shape.equals("ring")) {
			int n = Math.max(12, Math.min(36, count));
			for (int i = 0; i < n; i++) {
				double ang = 2 * Math.PI * i / n;
				lv.sendParticles(opts, c.x + Math.cos(ang) * r, c.y, c.z + Math.sin(ang) * r, 1, 0, 0.02, 0, 0);
			}
			return;
		}
		if (shape.equals("rise")) {
			lv.sendParticles(opts, c.x, c.y, c.z, count, r * 0.4, 0.8, r * 0.4, 0.06);
			return;
		}
		lv.sendParticles(opts, c.x, c.y, c.z, count, r * 0.4, r * 0.4, r * 0.4, 0.05);
	}

	private static List<LivingEntity> resolveTargets(ServerPlayer p, ServerLevel lv, LivingEntity target, String who, double radius) {
		return switch (who) {
			case "TARGET" -> target != null ? List.of(target) : Runner.frontTargets(p, lv, Math.max(5.0, radius), null);
			case "TARGET_NEAR" -> Runner.near(lv, Runner.targetPos(p, target), radius, p);
			case "FRONT" -> Runner.frontTargets(p, lv, Math.max(5.0, radius), target);
			default -> Runner.near(lv, p.position(), radius, p);
		};
	}

	private static String cleanIdPath(String s) {
		String t = s.trim().toLowerCase(Locale.ROOT);
		if (t.startsWith("minecraft:")) {
			t = t.substring("minecraft:".length());
		}
		return t.replaceAll("[^a-z0-9_./-]", "");
	}

	private static String oneOf(String val, String... allowed) {
		for (String a : allowed) {
			if (a.equalsIgnoreCase(val)) {
				return a;
			}
		}
		return allowed[0];
	}

	private static String str(JsonObject o, String k, String def) {
		if (o.has(k) && !o.get(k).isJsonNull()) {
			try {
				return o.get(k).getAsString().trim();
			} catch (Exception ignored) {
			}
		}
		return def;
	}

	private static double dbl(JsonObject o, String k, double def) {
		if (o.has(k) && !o.get(k).isJsonNull()) {
			try {
				return o.get(k).getAsDouble();
			} catch (Exception ignored) {
			}
		}
		return def;
	}

	private static double clamp(double v, double lo, double hi) {
		return Math.max(lo, Math.min(hi, v));
	}
}
