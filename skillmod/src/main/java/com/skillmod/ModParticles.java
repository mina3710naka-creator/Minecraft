package com.skillmod;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/**
 * 技専用のカスタムパーティクル登録（全11種）。
 */
public final class ModParticles {

	public static final SimpleParticleType HINOKAMI_SLASH = reg("hinokami_slash");
	public static final SimpleParticleType WATER_SLASH = reg("water_slash");
	public static final SimpleParticleType THUNDER_SPARK = reg("thunder_spark");
	public static final SimpleParticleType BLACK_FLASH = reg("black_flash");
	public static final SimpleParticleType MURASAKI_ORB = reg("murasaki_orb");

	public static final SimpleParticleType GOMU_IMPACT = reg("gomu_impact");
	public static final SimpleParticleType ZORO_SLASH = reg("zoro_slash");
	public static final SimpleParticleType SANJI_FLAME = reg("sanji_flame");
	public static final SimpleParticleType KI_BLAST = reg("ki_blast");
	public static final SimpleParticleType SUKUNA_SLASH = reg("sukuna_slash");
	public static final SimpleParticleType DOMAIN_AURA = reg("domain_aura");

	private static SimpleParticleType reg(String name) {
		return Registry.register(BuiltInRegistries.PARTICLE_TYPE,
				Identifier.fromNamespaceAndPath(SkillMod.MOD_ID, name),
				FabricParticleTypes.simple(true));
	}

	public static void init() {
	}
}
