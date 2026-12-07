package com.skillmod;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;

/**
 * パーティクルエフェクトを確実にクライアントへ送信するヘルパー。
 */
public final class SkillVfx {

	public static <T extends ParticleOptions> void spawn(
			ServerLevel level, T particle,
			double x, double y, double z,
			int count, double dx, double dy, double dz, double speed) {
		level.sendParticles(particle, true, true, x, y, z, count, dx, dy, dz, speed);
	}
}
