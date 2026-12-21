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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 孫悟空の技定義と発動ロジック。
 */
public final class GokuSkills {

	public static final String KAMEHAMEHA_ID = "kamehameha";

	public static final SkillDefinition KAMEHAMEHA = new SkillDefinition(
			KAMEHAMEHA_ID,
			"かめはめ波",
			"両手に気を溜め、前方に強大なエネルギー波を放つ。直線上の敵を貫通し大ダメージを与える。",
			SkillCharacter.GOKU,
			List.of(
					new SkillCost(Items.BLAZE_POWDER, 6),
					new SkillCost(Items.LAPIS_LAZULI, 8),
					new SkillCost(Items.GLOWSTONE_DUST, 6)
			),
			80,
			36,
			GokuSkills::executeKamehameha
	);

	private static void executeKamehameha(ServerPlayer player) {
		ServerLevel level = player.level();
		player.sendSystemMessage(Component.literal("§b「か…め…は…め…」"));
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);

		final int[] chargeTick = { 0 };
		final Set<UUID> hitEntities = new HashSet<>();

		// 0〜17 tick: 溜めフェーズ
		SkillTickScheduler.schedule(0, () -> {
			if (!player.isAlive() || player.isRemoved()) {
				return false;
			}
			ServerLevel lvl = player.level();
			if (chargeTick[0] < 18) {
				SkillVfx.spawn(lvl, ParticleTypes.SOUL_FIRE_FLAME,
						player.getX(), player.getY() + 1.0, player.getZ(),
						4, 0.4, 0.4, 0.4, 0.03);
				SkillVfx.spawn(lvl, ParticleTypes.END_ROD,
						player.getX(), player.getY() + 1.0, player.getZ(),
						2, 0.3, 0.3, 0.3, 0.02);
				chargeTick[0]++;
				return true;
			}

			// 18 tick: 発射！
			player.sendSystemMessage(Component.literal("§b§l「波ーーーっ！！」"));
			lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2F, 0.9F);

			Vec3 dir = player.getLookAngle().normalize();
			Vec3 origin = player.getEyePosition().add(0, -0.2, 0);

			// 22ブロックの太いビーム＋衝撃波リングを描画
			for (double d = 1.0; d <= 22.0; d += 0.5) {
				Vec3 pos = origin.add(dir.scale(d));
				SkillVfx.spawn(lvl, ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y, pos.z, 14, 0.55, 0.55, 0.55, 0.04);
				SkillVfx.spawn(lvl, ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 6, 0.3, 0.3, 0.3, 0.02);
				if (((int) d) % 4 == 0) {
					SkillVfx.spawn(lvl, ParticleTypes.CLOUD, pos.x, pos.y, pos.z, 8, 0.9, 0.9, 0.9, 0.03);
					SkillVfx.breakWeakBlocks(lvl, pos.x, pos.y, pos.z, 1, false);
				}
			}
			Vec3 tip = origin.add(dir.scale(22.0));
			SkillVfx.spawn(lvl, ParticleTypes.EXPLOSION_EMITTER, tip.x, tip.y, tip.z, 2, 0.5, 0.5, 0.5, 0);

			Vec3 end = origin.add(dir.scale(20.0));
			AABB beamBox = new AABB(origin, end).inflate(1.3);
			List<Entity> targets = lvl.getEntities(player, beamBox,
					e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator());

			for (Entity target : targets) {
				if (hitEntities.contains(target.getUUID())) {
					continue;
				}
				hitEntities.add(target.getUUID());
				if (target instanceof LivingEntity living) {
					living.hurtServer(lvl, player.damageSources().playerAttack(player), 16.0F);
					Vec3 knock = dir.scale(2.0).add(0, 0.5, 0);
					living.push(knock.x, knock.y, knock.z);
					SkillVfx.spawn(lvl, ParticleTypes.EXPLOSION,
							living.getX(), living.getY() + living.getBbHeight() * 0.5, living.getZ(),
							1, 0, 0, 0, 0);
				}
			}
			return false;
		});
	}
}
