package com.skillmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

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
}
