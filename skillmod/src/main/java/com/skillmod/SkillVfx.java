package com.skillmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * パーティクルエフェクトと地形破壊・焦げ跡を発生させるヘルパー。
 */
public final class SkillVfx {

	public static <T extends ParticleOptions> void spawn(
			ServerLevel level, T particle,
			double x, double y, double z,
			int count, double dx, double dy, double dz, double speed) {
		level.sendParticles(particle, true, true, x, y, z, count, dx, dy, dz, speed);
	}

	/** 軌道上の弱いブロック（草・葉・ガラス・雪など）を砕く */
	public static void breakWeakBlocks(ServerLevel level, double x, double y, double z, int radius, boolean ignite) {
		BlockPos center = BlockPos.containing(x, y, z);
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dz = -radius; dz <= radius; dz++) {
					BlockPos pos = center.offset(dx, dy, dz);
					BlockState state = level.getBlockState(pos);
					if (state.isAir()) continue;
					float destroySpeed = state.getDestroySpeed(level, pos);
					if (destroySpeed >= 0 && destroySpeed <= 0.6F) {
						level.destroyBlock(pos, false);
					}
				}
			}
		}
		if (ignite && level.getBlockState(center).isAir() && !level.getBlockState(center.below()).isAir()) {
			level.setBlockAndUpdate(center, Blocks.FIRE.defaultBlockState());
		}
	}

	/** 踏み込み・跳躍時の足元の土煙と風圧リング */
	public static void stepDust(ServerLevel lvl, ServerPlayer player) {
		for (int i = 0; i < 12; i++) {
			double a = i * (Math.PI * 2.0 / 12.0);
			double x = player.getX() + Math.cos(a) * 1.1;
			double z = player.getZ() + Math.sin(a) * 1.1;
			spawn(lvl, ParticleTypes.CLOUD, x, player.getY() + 0.15, z, 2, 0.1, 0.05, 0.1, 0.04);
		}
	}

	/** 刀の斬撃軌跡（threeSwords=true で右手・左手・口元の三刀流軌跡） */
	public static void swordTrail(ServerLevel lvl, ServerPlayer player, ParticleOptions slashParticle, boolean threeSwords) {
		Vec3 dir = player.getLookAngle().normalize();
		Vec3 right = new Vec3(-dir.z, 0, dir.x).normalize();
		Vec3 base = player.getEyePosition().add(dir.scale(1.6));
		for (int i = -3; i <= 3; i++) {
			Vec3 p = base.add(right.scale(i * 0.45)).add(0, -i * 0.18, 0);
			spawn(lvl, slashParticle, p.x, p.y, p.z, 2, 0.08, 0.08, 0.08, 0.01);
			if (threeSwords) {
				Vec3 pL = base.add(right.scale(-i * 0.45)).add(0, 0.2 + i * 0.15, 0);
				Vec3 pM = base.add(right.scale(i * 0.35)).add(0, 0.45, 0);
				spawn(lvl, slashParticle, pL.x, pL.y, pL.z, 2, 0.08, 0.08, 0.08, 0.01);
				spawn(lvl, slashParticle, pM.x, pM.y, pM.z, 2, 0.08, 0.08, 0.08, 0.01);
			}
		}
	}

	/** ヒット時の衝撃波・火花・ヒットストップ・吹き飛び軌跡 */
	public static void hitImpact(ServerLevel lvl, LivingEntity target, ParticleOptions mainParticle, boolean heavy) {
		double x = target.getX();
		double y = target.getY() + target.getBbHeight() * 0.5;
		double z = target.getZ();

		spawn(lvl, mainParticle, x, y, z, heavy ? 22 : 12, 0.45, 0.45, 0.45, 0.12);
		spawn(lvl, ParticleTypes.CRIT, x, y, z, heavy ? 18 : 10, 0.4, 0.4, 0.4, 0.25);

		if (heavy) {
			spawn(lvl, ParticleTypes.EXPLOSION, x, y, z, 2, 0.2, 0.2, 0.2, 0);
			lvl.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 1.3F);
			lvl.playSound(null, x, y, z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.5F, 1.8F);
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 10, 5, false, false));

			// 吹き飛び軌跡を8tick間残す
			final int[] t = { 0 };
			SkillTickScheduler.schedule(1, () -> {
				if (target.isRemoved() || !target.isAlive() || t[0] >= 8) return false;
				spawn(target.level() instanceof ServerLevel sl ? sl : lvl,
						ParticleTypes.CLOUD, target.getX(), target.getY() + 0.5, target.getZ(),
						3, 0.2, 0.2, 0.2, 0.02);
				t[0]++;
				return t[0] < 8;
			});
		}
	}
}
