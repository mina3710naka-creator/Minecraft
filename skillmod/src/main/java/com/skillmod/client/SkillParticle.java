package com.skillmod.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * 技専用の発光カスタムパーティクル。
 */
public class SkillParticle extends SingleQuadParticle {

	private final SpriteSet sprites;

	protected SkillParticle(ClientLevel level, double x, double y, double z,
			double vx, double vy, double vz, SpriteSet sprites, float size, int life) {
		super(level, x, y, z, vx, vy, vz, sprites.first());
		this.sprites = sprites;
		this.quadSize = size;
		this.lifetime = life;
		this.gravity = 0.0F;
		this.hasPhysics = false;
		this.setSpriteFromAge(sprites);
	}

	@Override
	public void tick() {
		super.tick();
		this.setSpriteFromAge(sprites);
		this.alpha = 1.0F - (float) this.age / (float) this.lifetime;
	}

	@Override
	public Layer getLayer() {
		return Layer.TRANSLUCENT;
	}

	protected int getLightColor(float partialTick) {
		return 0xF000F0;
	}

	public static ParticleProvider<SimpleParticleType> provider(float size, int life) {
		return (type, level, x, y, z, vx, vy, vz, random) ->
				new SkillParticle(level, x, y, z, vx, vy, vz, null, size, life);
	}

	public record Factory(SpriteSet sprites, float size, int life) implements ParticleProvider<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level,
				double x, double y, double z, double vx, double vy, double vz, RandomSource random) {
			return new SkillParticle(level, x, y, z, vx, vy, vz, sprites, size, life);
		}
	}
}
