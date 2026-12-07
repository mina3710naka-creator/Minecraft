package com.skillmod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * モンキー・D・ルフィの技定義と発動ロジック。
 */
public final class LuffySkills {

	public static final String GOMU_PISTOL_ID = "gomu_gomu_no_pistol";
	public static final String GOMU_BAZOOKA_ID = "gomu_gomu_no_bazooka";
	public static final String GOMU_ROCKET_ID = "gomu_gomu_no_rocket";
	public static final String GOMU_BALLOON_ID = "gomu_gomu_no_balloon";
	public static final String GEAR_SECOND_ID = "gear_second";
	public static final String JET_PISTOL_MOTION_ID = "gomu_gomu_no_jet_pistol";

	public static final SkillDefinition GOMU_GOMU_NO_PISTOL = new SkillDefinition(
			GOMU_PISTOL_ID,
			"ゴムゴムの銃（ピストル）",
			"腕をゴムのように後ろへ引き、強烈なストレートパンチを前方へ伸ばして敵を吹き飛ばす。（ギア2中はJET銃に変化！）",
			SkillCharacter.LUFFY,
			List.of(
					new SkillCost(Items.SLIME_BALL, 8),
					new SkillCost(Items.IRON_INGOT, 4),
					new SkillCost(Items.LEATHER, 2)
			),
			40,
			24,
			LuffySkills::executeGomuPistol
	);

	public static final SkillDefinition GOMU_GOMU_NO_BAZOOKA = new SkillDefinition(
			GOMU_BAZOOKA_ID,
			"ゴムゴムのバズーカ",
			"両腕を後ろに大きく引き、両掌を前方に伸ばして敵を強力に吹き飛ばす。",
			SkillCharacter.LUFFY,
			List.of(
					new SkillCost(Items.SLIME_BALL, 10),
					new SkillCost(Items.IRON_INGOT, 6),
					new SkillCost(Items.GUNPOWDER, 4)
			),
			60,
			26,
			LuffySkills::executeBazooka
	);

	public static final SkillDefinition GOMU_GOMU_NO_ROCKET = new SkillDefinition(
			GOMU_ROCKET_ID,
			"ゴムゴムのロケット",
			"両腕を前方に伸ばした反動で、視線方向へ高速で飛び出す移動技。",
			SkillCharacter.LUFFY,
			List.of(
					new SkillCost(Items.SLIME_BALL, 8),
					new SkillCost(Items.FEATHER, 6),
					new SkillCost(Items.STRING, 4)
			),
			50,
			18,
			LuffySkills::executeRocket
	);

	public static final SkillDefinition GOMU_GOMU_NO_BALLOON = new SkillDefinition(
			GOMU_BALLOON_ID,
			"ゴムゴムの風船",
			"体を風船のように大きく膨らませ、3秒間高い防御力を得て周囲の敵を弾き飛ばす。",
			SkillCharacter.LUFFY,
			List.of(
					new SkillCost(Items.SLIME_BALL, 12),
					new SkillCost(Items.LEATHER, 4)
			),
			80,
			24,
			LuffySkills::executeBalloon
	);

	public static final SkillDefinition GEAR_SECOND = new SkillDefinition(
			GEAR_SECOND_ID,
			"ギア2（セカンド）",
			"血流を加速させ、30秒間移動・攻撃速度が上昇。さらにルフィの技が超高速・高威力のJET版に変化する！",
			SkillCharacter.LUFFY,
			List.of(
					new SkillCost(Items.MAGMA_CREAM, 6),
					new SkillCost(Items.REDSTONE, 12),
					new SkillCost(Items.BLAZE_POWDER, 4)
			),
			200,
			16,
			LuffySkills::executeGearSecond
	);

	private static void executeGearSecond(ServerPlayer player) {
		int duration = 600; // 30秒
		SkillDataManager.activateGearSecond(player, duration);

		player.addEffect(new MobEffectInstance(MobEffects.SPEED, duration, 1, false, false));
		player.addEffect(new MobEffectInstance(MobEffects.HASTE, duration, 1, false, false));
		player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, duration, 0, false, false));

		ServerLevel level = player.level();
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 1.2F);
		SkillVfx.spawn(level, ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.7, 0.8, 0.7, 0.12);
		player.sendSystemMessage(Component.literal("§c§l「ギア2（セカンド）！！」 §7(効果時間: 30秒)"));

		// ギア2中は白い蒸気が出続ける
		SkillTickScheduler.schedule(0, () -> {
			if (!player.isAlive() || player.isRemoved()) {
				return false;
			}
			if (!SkillDataManager.isGearSecond(player)) {
				player.sendSystemMessage(Component.literal("§7ギア2の効果が切れた…"));
				return false;
			}
			if (player.level().getGameTime() % 3 == 0) {
				player.level().sendParticles(ParticleTypes.CLOUD,
						player.getX(), player.getY() + 1.0, player.getZ(),
						4, 0.3, 0.5, 0.3, 0.03);
			}
			return true;
		});
	}

	private static void executeGomuPistol(ServerPlayer player) {
		boolean gear2 = SkillDataManager.isGearSecond(player);
		ServerLevel level = player.level();

		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.0F, gear2 ? 1.4F : 0.75F);
		if (gear2) {
			player.sendSystemMessage(Component.literal("§c「ゴムゴムのJET銃（ジェットピストル）！！」"));
		}

		final Set<UUID> hitEntities = new HashSet<>();
		final int[] step = { 0 };
		final Vec3[] fixedDir = { null };
		final Vec3[] fixedOrigin = { null };
		int delay = gear2 ? 1 : 5;
		float damage = gear2 ? 16.0F : 10.0F;

		SkillTickScheduler.schedule(delay, () -> {
			if (!player.isAlive() || player.isRemoved()) {
				return false;
			}
			ServerLevel lvl = player.level();
			if (step[0] == 0) {
				fixedDir[0] = player.getLookAngle().normalize();
				fixedOrigin[0] = player.getEyePosition().add(0, -0.2, 0);
				lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
						SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.2F, 0.85F);
			}

			int currentStep = step[0];
			if (currentStep >= 8) {
				return false;
			}

			double prevDist = currentStep * 1.5;
			double currDist = (currentStep + 1) * 1.5;
			Vec3 start = fixedOrigin[0].add(fixedDir[0].scale(prevDist));
			Vec3 end = fixedOrigin[0].add(fixedDir[0].scale(currDist));

			Vec3 mid = start.lerp(end, 0.5);
			SkillVfx.spawn(lvl, ParticleTypes.CLOUD, mid.x, mid.y, mid.z, gear2 ? 4 : 2, 0.1, 0.1, 0.1, 0.02);
			if (gear2) {
				SkillVfx.spawn(lvl, ParticleTypes.FLAME, mid.x, mid.y, mid.z, 2, 0.1, 0.1, 0.1, 0.01);
			}

			AABB searchBox = new AABB(start, end).inflate(0.85);
			List<Entity> targets = lvl.getEntities(player, searchBox,
					e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator());

			for (Entity target : targets) {
				if (hitEntities.contains(target.getUUID())) {
					continue;
				}
				hitEntities.add(target.getUUID());

				if (target instanceof LivingEntity living) {
					living.hurtServer(lvl, player.damageSources().playerAttack(player), damage);
					Vec3 knock = fixedDir[0].scale(gear2 ? 2.1 : 1.6).add(0, 0.45, 0);
					living.push(knock.x, knock.y, knock.z);

					SkillVfx.spawn(lvl, ParticleTypes.EXPLOSION,
							living.getX(), living.getY() + living.getBbHeight() * 0.5, living.getZ(),
							1, 0, 0, 0, 0);
					SkillVfx.spawn(lvl, ParticleTypes.CRIT,
							living.getX(), living.getY() + living.getBbHeight() * 0.5, living.getZ(),
							12, 0.3, 0.3, 0.3, 0.2);
					lvl.playSound(null, living.getX(), living.getY(), living.getZ(),
							SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.6F, 1.4F);
				}
			}

			step[0]++;
			return step[0] < 8;
		});
	}

	private static void executeBazooka(ServerPlayer player) {
		boolean gear2 = SkillDataManager.isGearSecond(player);
		ServerLevel level = player.level();
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.2F, 0.7F);
		if (gear2) {
			player.sendSystemMessage(Component.literal("§c「ゴムゴムのJETバズーカ！！」"));
		}

		SkillTickScheduler.schedule(gear2 ? 3 : 8, () -> {
			if (!player.isAlive() || player.isRemoved()) return false;
			ServerLevel lvl = player.level();
			Vec3 dir = player.getLookAngle().normalize();
			Vec3 origin = player.getEyePosition().add(0, -0.2, 0);
			Vec3 end = origin.add(dir.scale(10.0));

			for (double d = 1.0; d <= 10.0; d += 1.0) {
				Vec3 p = origin.add(dir.scale(d));
				SkillVfx.spawn(lvl, ParticleTypes.CLOUD, p.x, p.y, p.z, 4, 0.3, 0.3, 0.3, 0.03);
			}
			lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 1.1F);

			AABB box = new AABB(origin, end).inflate(1.5);
			for (Entity target : lvl.getEntities(player, box, e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator())) {
				if (target instanceof LivingEntity living) {
					living.hurtServer(lvl, player.damageSources().playerAttack(player), gear2 ? 20.0F : 14.0F);
					Vec3 knock = dir.scale(gear2 ? 3.0 : 2.4).add(0, 0.7, 0);
					living.push(knock.x, knock.y, knock.z);
				}
			}
			return false;
		});
	}

	private static void executeRocket(ServerPlayer player) {
		boolean gear2 = SkillDataManager.isGearSecond(player);
		ServerLevel level = player.level();
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.0F, 1.2F);

		Vec3 dir = player.getLookAngle().normalize().scale(gear2 ? 2.8 : 2.1).add(0, 0.35, 0);
		player.push(dir.x, dir.y, dir.z);
		player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
		SkillVfx.spawn(level, ParticleTypes.CLOUD, player.getX(), player.getY() + 0.5, player.getZ(), 15, 0.3, 0.3, 0.3, 0.05);
	}

	private static void executeBalloon(ServerPlayer player) {
		ServerLevel level = player.level();
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.3F, 0.5F);
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 3, false, false));

		AABB box = player.getBoundingBox().inflate(4.0);
		for (Entity target : level.getEntities(player, box, e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator())) {
			Vec3 away = target.position().subtract(player.position()).normalize().scale(1.8).add(0, 0.5, 0);
			target.push(away.x, away.y, away.z);
		}
		SkillVfx.spawn(level, ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.8, 0.6, 0.8, 0.05);
	}
}
