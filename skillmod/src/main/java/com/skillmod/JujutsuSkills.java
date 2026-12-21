package com.skillmod;

import java.util.List;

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
 * 呪術廻戦キャラクター（五条・虎杖・宿儺）の技定義。
 */
public final class JujutsuSkills {

	public static final String MURYOKUSHO_ID = "muryokusho";
	public static final String MURASAKI_ID = "murasaki";
	public static final String KOKUSEN_ID = "kokusen";
	public static final String HACHI_FUGA_ID = "hachi_fuga";

	public static final SkillDefinition MURYOKUSHO = new SkillDefinition(
			MURYOKUSHO_ID,
			"領域展開「無量空処」",
			"周囲の敵に無限の情報を流し込み、8秒間完全に行動不能にする。",
			SkillCharacter.GOJO,
			List.of(
					new SkillCost(Items.ENDER_PEARL, 4),
					new SkillCost(Items.AMETHYST_SHARD, 8),
					new SkillCost(Items.DIAMOND, 2)
			),
			200,
			24,
			JujutsuSkills::executeMuryokusho
	);

	public static final SkillDefinition MURASAKI = new SkillDefinition(
			MURASAKI_ID,
			"虚式「茈」（むらさき）",
			"蒼と赫を衝突させた仮想の質量を押し出し、直線上の全てを消し飛ばす。",
			SkillCharacter.GOJO,
			List.of(
					new SkillCost(Items.ENDER_PEARL, 4),
					new SkillCost(Items.REDSTONE_BLOCK, 1),
					new SkillCost(Items.LAPIS_BLOCK, 1)
			),
			140,
			28,
			JujutsuSkills::executeMurasaki
	);

	public static final SkillDefinition KOKUSEN = new SkillDefinition(
			KOKUSEN_ID,
			"黒閃（こくせん）",
			"打撃との誤差0.000001秒以内に呪力を衝突させ、空間を歪める黒赤の閃光の一撃を放つ。",
			SkillCharacter.ITADORI,
			List.of(
					new SkillCost(Items.OBSIDIAN, 4),
					new SkillCost(Items.BLAZE_POWDER, 4),
					new SkillCost(Items.COAL, 8)
			),
			60,
			18,
			JujutsuSkills::executeKokusen
	);

	public static final SkillDefinition HACHI_FUGA = new SkillDefinition(
			HACHI_FUGA_ID,
			"捌（はち） / 開（フーガ）",
			"無数の斬撃「捌」で切り刻んだ後、巨大な炎の矢「開（フーガ）」で焼き尽くす。",
			SkillCharacter.SUKUNA,
			List.of(
					new SkillCost(Items.NETHERRACK, 16),
					new SkillCost(Items.BLAZE_ROD, 4),
					new SkillCost(Items.IRON_INGOT, 8)
			),
			120,
			32,
			JujutsuSkills::executeHachiFuga
	);

	private static void executeMuryokusho(ServerPlayer player) {
		ServerLevel lvl = player.level();
		player.sendSystemMessage(Component.literal("§9§l「領域展開…『無量空処』」"));
		lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.9F, 1.3F);

		// 球状の領域結界を展開
		for (int i = 0; i < 36; i++) {
			double a = i * (Math.PI * 2.0 / 36.0);
			double x = player.getX() + Math.cos(a) * 8.0;
			double z = player.getZ() + Math.sin(a) * 8.0;
			SkillVfx.spawn(lvl, ParticleTypes.END_ROD, x, player.getY() + 1.5, z, 3, 0.2, 1.5, 0.2, 0.02);
			SkillVfx.spawn(lvl, ParticleTypes.PORTAL, x, player.getY() + 2.0, z, 8, 0.5, 2.0, 0.5, 0.5);
		}
		SkillVfx.spawn(lvl, ParticleTypes.ENCHANT, player.getX(), player.getY() + 2.0, player.getZ(), 180, 7.0, 3.0, 7.0, 0.6);

		AABB box = player.getBoundingBox().inflate(10.0);
		for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
			if (e instanceof LivingEntity living) {
				living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 160, 255, false, false));
				living.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 160, 255, false, false));
				living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 160, 0, false, false));
			}
		}
	}

	private static void executeMurasaki(ServerPlayer player) {
		player.sendSystemMessage(Component.literal("§5§l「虚式…『茈』」"));
		SkillTickScheduler.schedule(10, () -> {
			if (!player.isAlive() || player.isRemoved()) return false;
			ServerLevel lvl = player.level();
			lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5F, 0.6F);

			Vec3 dir = player.getLookAngle().normalize();
			Vec3 origin = player.getEyePosition().add(0, -0.2, 0);
			for (double d = 1.0; d <= 24.0; d += 0.7) {
				Vec3 p = origin.add(dir.scale(d));
				SkillVfx.spawn(lvl, ModParticles.MURASAKI_ORB, p.x, p.y, p.z, 6, 0.6, 0.6, 0.6, 0.04);
				SkillVfx.spawn(lvl, ParticleTypes.PORTAL, p.x, p.y, p.z, 12, 0.9, 0.9, 0.9, 0.1);
				SkillVfx.spawn(lvl, ParticleTypes.WITCH, p.x, p.y, p.z, 12, 0.8, 0.8, 0.8, 0.04);
			}
			Vec3 endPos = origin.add(dir.scale(24.0));
			SkillVfx.spawn(lvl, ParticleTypes.EXPLOSION_EMITTER, endPos.x, endPos.y, endPos.z, 1, 0, 0, 0, 0);

			AABB box = new AABB(origin, origin.add(dir.scale(24.0))).inflate(2.0);
			for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
				if (e instanceof LivingEntity living) {
					living.hurtServer(lvl, player.damageSources().playerAttack(player), 24.0F);
					living.push(dir.x * 2.5, 0.6, dir.z * 2.5);
				}
			}
			return false;
		});
	}

	private static void executeKokusen(ServerPlayer player) {
		player.sendSystemMessage(Component.literal("§4§l「黒閃！！」"));
		SkillTickScheduler.schedule(4, () -> {
			if (!player.isAlive() || player.isRemoved()) return false;
			ServerLevel lvl = player.level();
			Vec3 dir = player.getLookAngle().normalize();
			Vec3 hitPos = player.getEyePosition().add(dir.scale(2.5));

			lvl.playSound(null, hitPos.x, hitPos.y, hitPos.z,
					SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2F, 1.4F);
			lvl.playSound(null, hitPos.x, hitPos.y, hitPos.z,
					SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.8F, 1.8F);
			SkillVfx.spawn(lvl, ModParticles.BLACK_FLASH, hitPos.x, hitPos.y, hitPos.z, 18, 0.6, 0.6, 0.6, 0.12);
			SkillVfx.spawn(lvl, ParticleTypes.LARGE_SMOKE, hitPos.x, hitPos.y, hitPos.z, 15, 0.6, 0.6, 0.6, 0.08);
			SkillVfx.spawn(lvl, ParticleTypes.FLAME, hitPos.x, hitPos.y, hitPos.z, 25, 0.6, 0.6, 0.6, 0.15);
			SkillVfx.spawn(lvl, ParticleTypes.SQUID_INK, hitPos.x, hitPos.y, hitPos.z, 20, 0.5, 0.5, 0.5, 0.1);

			AABB box = new AABB(hitPos.x - 2.0, hitPos.y - 2.0, hitPos.z - 2.0,
					hitPos.x + 2.0, hitPos.y + 2.0, hitPos.z + 2.0);
			for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
				if (e instanceof LivingEntity living) {
					living.hurtServer(lvl, player.damageSources().playerAttack(player), 18.0F);
					living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 15, 5, false, false));
					living.push(dir.x * 2.2, 0.5, dir.z * 2.2);
				}
			}
			return false;
		});
	}

	private static void executeHachiFuga(ServerPlayer player) {
		ServerLevel lvl = player.level();
		player.sendSystemMessage(Component.literal("§c「捌（はち）」"));
		Vec3 dir = player.getLookAngle().normalize();
		Vec3 origin = player.getEyePosition().add(0, -0.2, 0);

		lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.3F, 0.7F);
		for (double d = 1.5; d <= 8.0; d += 1.5) {
			Vec3 p = origin.add(dir.scale(d));
			SkillVfx.spawn(lvl, ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 2, 0.4, 0.4, 0.4, 0.0);
		}
		AABB slashBox = new AABB(origin, origin.add(dir.scale(8.0))).inflate(1.5);
		for (Entity e : lvl.getEntities(player, slashBox, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
			if (e instanceof LivingEntity living) {
				living.hurtServer(lvl, player.damageSources().playerAttack(player), 10.0F);
			}
		}

		// 14 tick後に「開（フーガ）」の炎の矢を放つ
		SkillTickScheduler.schedule(14, () -> {
			if (!player.isAlive() || player.isRemoved()) return false;
			ServerLevel l = player.level();
			player.sendSystemMessage(Component.literal("§6§l「■ 開（フーガ）」"));
			l.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.5F, 0.6F);

			Vec3 d2 = player.getLookAngle().normalize();
			Vec3 o2 = player.getEyePosition().add(0, -0.2, 0);
			for (double dist = 1.0; dist <= 18.0; dist += 0.7) {
				Vec3 p = o2.add(d2.scale(dist));
				SkillVfx.spawn(l, ParticleTypes.FLAME, p.x, p.y, p.z, 14, 0.5, 0.5, 0.5, 0.04);
				SkillVfx.spawn(l, ParticleTypes.LAVA, p.x, p.y, p.z, 3, 0.25, 0.25, 0.25, 0.0);
			}
			Vec3 impact = o2.add(d2.scale(14.0));
			for (double y = 0; y <= 7.0; y += 0.7) {
				SkillVfx.spawn(l, ParticleTypes.FLAME, impact.x, impact.y + y, impact.z, 20, 1.2, 0.4, 1.2, 0.08);
				SkillVfx.spawn(l, ParticleTypes.CAMPFIRE_COSY_SMOKE, impact.x, impact.y + y, impact.z, 5, 1.0, 0.3, 1.0, 0.03);
			}
			AABB fireBox = new AABB(o2, o2.add(d2.scale(18.0))).inflate(1.8);
			for (Entity e : l.getEntities(player, fireBox, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
				if (e instanceof LivingEntity living) {
					living.hurtServer(l, player.damageSources().playerAttack(player), 16.0F);
					living.igniteForSeconds(6);
				}
			}
			return false;
		});
	}
}
