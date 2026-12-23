package com.skillmod;

import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 鬼滅の刃キャラクター（炭治郎・善逸）の技定義。
 */
public final class DemonSlayerSkills {

	public static final String HINOKAMI_ENBU_ID = "hinokami_enbu";
	public static final String MIZU_SEISEI_RUTEN_ID = "mizu_seisei_ruten";
	public static final String MIZU_TAKITSUBO_ID = "mizu_takitsubo";
	public static final String HEKIREKI_ISSEN_ID = "hekireki_issen";

	public static final SkillDefinition HINOKAMI_ENBU = new SkillDefinition(
			HINOKAMI_ENBU_ID,
			"ヒノカミ神楽・円舞",
			"炎を纏って体を大きく回転させ、周囲の敵を焼き払う高威力の一閃。",
			SkillCharacter.TANJIRO,
			List.of(
					new SkillCost(Items.BLAZE_POWDER, 8),
					new SkillCost(Items.IRON_SWORD, 1),
					new SkillCost(Items.COAL, 8)
			),
			60,
			20,
			DemonSlayerSkills::executeHinokamiEnbu
	);

	public static final SkillDefinition MIZU_SEISEI_RUTEN = new SkillDefinition(
			MIZU_SEISEI_RUTEN_ID,
			"水の呼吸・生生流転",
			"前進しながら水流を纏った連続斬りを繰り出し、3回連続でダメージを与える。",
			SkillCharacter.TANJIRO,
			List.of(
					new SkillCost(Items.WATER_BUCKET, 1),
					new SkillCost(Items.LAPIS_LAZULI, 6),
					new SkillCost(Items.IRON_INGOT, 4)
			),
			65,
			24,
			DemonSlayerSkills::executeSeiseiRuten
	);

	public static final SkillDefinition MIZU_TAKITSUBO = new SkillDefinition(
			MIZU_TAKITSUBO_ID,
			"水の呼吸・滝壺",
			"高く振り上げた刃を地面に叩きつけ、巨大な水柱で周囲の敵を打ち上げる。",
			SkillCharacter.TANJIRO,
			List.of(
					new SkillCost(Items.WATER_BUCKET, 1),
					new SkillCost(Items.PRISMARINE_CRYSTALS, 4),
					new SkillCost(Items.LAPIS_LAZULI, 4)
			),
			60,
			20,
			DemonSlayerSkills::executeTakitsubo
	);

	public static final SkillDefinition HEKIREKI_ISSEN = new SkillDefinition(
			HEKIREKI_ISSEN_ID,
			"雷の呼吸・霹靂一閃",
			"深い抜刀の構えから雷の如き速度で前方へ突進し、軌道上の敵を一閃する。",
			SkillCharacter.ZENITSU,
			List.of(
					new SkillCost(Items.GOLD_INGOT, 8),
					new SkillCost(Items.REDSTONE, 12),
					new SkillCost(Items.GUNPOWDER, 4)
			),
			70,
			16,
			DemonSlayerSkills::executeHekirekiIssen
	);

	private static void executeHinokamiEnbu(ServerPlayer player) {
		ServerLevel lvl = player.level();
		player.sendSystemMessage(Component.literal("§6§l「ヒノカミ神楽…円舞！！」"));
		lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.3F, 0.85F);

		final int[] tick = { 0 };
		SkillTickScheduler.schedule(4, () -> {
			if (!player.isAlive() || player.isRemoved() || tick[0] >= 12) {
				return false;
			}
			ServerLevel l = player.level();
			if (tick[0] == 0) {
				SkillVfx.stepDust(l, player);
				SkillVfx.swordTrail(l, player, ModParticles.HINOKAMI_SLASH, false);
			}
			double baseAngle = tick[0] * (Math.PI * 2.0 / 12.0);
			// 円を描くように時間差で炎の斬撃と火の粉を発生させる
			for (int k = 0; k < 4; k++) {
				double a = baseAngle + k * 0.22;
				double r = 2.4 + k * 0.7;
				double x = player.getX() + Math.cos(a) * r;
				double z = player.getZ() + Math.sin(a) * r;
				double y = player.getY() + 1.0 + Math.sin(a * 2.0) * 0.6;
				SkillVfx.spawn(l, ModParticles.HINOKAMI_SLASH, x, y, z, 6, 0.25, 0.25, 0.25, 0.03);
				SkillVfx.spawn(l, ParticleTypes.FLAME, x, y, z, 12, 0.3, 0.3, 0.3, 0.05);
				SkillVfx.spawn(l, ParticleTypes.LAVA, x, y, z, 3, 0.15, 0.15, 0.15, 0.0);
				SkillVfx.spawn(l, ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, 2, 0.1, 0.1, 0.1, 0.01);
				if (k == 1) {
					SkillVfx.spawn(l, ParticleTypes.SWEEP_ATTACK, x, y, z, 2, 0.1, 0.1, 0.1, 0.0);
				}
			}

			if (tick[0] == 2) {
				l.playSound(null, player.getX(), player.getY(), player.getZ(),
						SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.3F, 0.75F);
				AABB box = player.getBoundingBox().inflate(4.8, 2.2, 4.8);
				for (Entity e : l.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
					if (e instanceof LivingEntity living) {
						living.hurtServer(l, player.damageSources().playerAttack(player), 14.0F);
						living.igniteForSeconds(5);
						SkillVfx.spawn(l, ParticleTypes.FLAME,
								living.getX(), living.getY() + 1.0, living.getZ(),
								15, 0.4, 0.5, 0.4, 0.08);
					}
				}
			}

			tick[0]++;
			return tick[0] < 12;
		});
	}

	private static void executeSeiseiRuten(ServerPlayer player) {
		player.sendSystemMessage(Component.literal("§b「水の呼吸 拾ノ型…生生流転！！」"));
		final int[] hit = { 0 };
		SkillTickScheduler.schedule(0, () -> {
			if (!player.isAlive() || player.isRemoved() || hit[0] >= 3) {
				return false;
			}
			if (hit[0] == 0 || hit[0] == 1 || hit[0] == 2) {
				ServerLevel lvl = player.level();
				Vec3 dir = player.getLookAngle().normalize();
				player.push(dir.x * 0.6, 0.05, dir.z * 0.6);
				lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
						SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.1F + hit[0] * 0.15F);
				// 水の竜が蛇行しながら突進する軌道
				for (double d = 0.5; d <= 4.5; d += 0.5) {
					double wave = Math.sin(d * 1.5 + hit[0] * 2.0) * 1.2;
					Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize().scale(wave);
					Vec3 p = player.position().add(0, 1.0 + Math.cos(d) * 0.4, 0).add(dir.scale(d)).add(side);
					SkillVfx.spawn(lvl, ModParticles.WATER_SLASH, p.x, p.y, p.z, 5, 0.25, 0.25, 0.25, 0.04);
					SkillVfx.spawn(lvl, ParticleTypes.SPLASH, p.x, p.y, p.z, 10, 0.3, 0.3, 0.3, 0.1);
					SkillVfx.spawn(lvl, ParticleTypes.BUBBLE_POP, p.x, p.y, p.z, 5, 0.2, 0.2, 0.2, 0.05);
					SkillVfx.spawn(lvl, ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 3, 0.15, 0.15, 0.15, 0.02);
				}

				AABB box = player.getBoundingBox().inflate(3.5, 1.5, 3.5).move(dir.scale(1.5));
				for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
					if (e instanceof LivingEntity living) {
						living.hurtServer(lvl, player.damageSources().playerAttack(player), 6.0F);
					}
				}
			}
			hit[0]++;
			return hit[0] < 3;
		});
	}

	private static void executeTakitsubo(ServerPlayer player) {
		player.sendSystemMessage(Component.literal("§b「水の呼吸 捌ノ型…滝壺！！」"));
		SkillTickScheduler.schedule(6, () -> {
			if (!player.isAlive() || player.isRemoved()) return false;
			ServerLevel lvl = player.level();
			Vec3 center = player.position().add(player.getLookAngle().normalize().scale(2.5));
			lvl.playSound(null, center.x, center.y, center.z,
					SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 1.2F, 0.8F);
			for (double y = 0.2; y <= 7.0; y += 0.5) {
				double spread = y > 5.0 ? 2.2 : 1.0;
				SkillVfx.spawn(lvl, ParticleTypes.SPLASH, center.x, center.y + y, center.z, 25, spread, 0.3, spread, 0.18);
				SkillVfx.spawn(lvl, ParticleTypes.CLOUD, center.x, center.y + y, center.z, 5, spread * 0.8, 0.2, spread * 0.8, 0.05);
			}

			AABB box = new AABB(center.x - 3.5, center.y - 1.0, center.z - 3.5,
					center.x + 3.5, center.y + 3.5, center.z + 3.5);
			for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
				if (e instanceof LivingEntity living) {
					living.hurtServer(lvl, player.damageSources().playerAttack(player), 12.0F);
					living.push(0, 0.85, 0);
				}
			}
			return false;
		});
	}

	private static void executeHekirekiIssen(ServerPlayer player) {
		ServerLevel lvl = player.level();
		player.sendSystemMessage(Component.literal("§e「雷の呼吸 壱ノ型…霹靂一閃！！」"));
		lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.8F, 1.6F);

		SkillTickScheduler.schedule(5, () -> {
			if (!player.isAlive() || player.isRemoved()) return false;
			ServerLevel l = player.level();
			Vec3 dir = player.getLookAngle().normalize();
			Vec3 start = player.position().add(0, 1.0, 0);
			SkillVfx.stepDust(l, player);
			SkillVfx.swordTrail(l, player, ModParticles.THUNDER_SPARK, false);
			Vec3 dash = new Vec3(dir.x, 0.08, dir.z).normalize().scale(2.6);
			player.push(dash.x, dash.y, dash.z);

			for (double d = 0; d <= 14.0; d += 0.5) {
				double zigzag = (d % 2.0 < 1.0 ? 0.6 : -0.6);
				Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize().scale(zigzag);
				Vec3 p = start.add(dir.scale(d)).add(side);
				SkillVfx.spawn(l, ModParticles.THUNDER_SPARK, p.x, p.y, p.z, 6, 0.25, 0.25, 0.25, 0.05);
				SkillVfx.spawn(l, ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 10, 0.3, 0.3, 0.3, 0.1);
				SkillVfx.spawn(l, ParticleTypes.END_ROD, p.x, p.y, p.z, 3, 0.15, 0.15, 0.15, 0.03);
			}
			AABB box = new AABB(start, start.add(dir.scale(14.0))).inflate(1.5);
			for (Entity e : l.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
				if (e instanceof LivingEntity living) {
					living.hurtServer(l, player.damageSources().playerAttack(player), 15.0F);
				}
			}
			return false;
		});
	}
}
