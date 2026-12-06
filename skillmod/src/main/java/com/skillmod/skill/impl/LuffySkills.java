package com.skillmod.skill.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.skillmod.skill.SkillCharacter;
import com.skillmod.skill.SkillCost;
import com.skillmod.skill.SkillDefinition;
import com.skillmod.skill.SkillTickScheduler;

import net.minecraft.core.particles.ParticleTypes;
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
 * モンキー・D・ルフィの技定義と発動ロジック。
 */
public final class LuffySkills {

	public static final String GOMU_PISTOL_ID = "gomu_gomu_no_pistol";

	public static final SkillDefinition GOMU_GOMU_NO_PISTOL = new SkillDefinition(
			GOMU_PISTOL_ID,
			"ゴムゴムの銃（ピストル）",
			"腕をゴムのように後ろへ引き、強烈なストレートパンチを前方へ伸ばして敵を吹き飛ばす。",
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

	private static void executeGomuPistol(ServerPlayer player) {
		ServerLevel level = player.level();

		// 構え音（ゴムが伸びる音のイメージ）
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.0F, 0.75F);

		// 発動時の視線方向を固定せず、伸びる瞬間(tick 5)の視線を使う
		final Set<UUID> hitEntities = new HashSet<>();
		final int[] step = { 0 };
		final Vec3[] fixedDir = { null };
		final Vec3[] fixedOrigin = { null };

		// 5 tick後に腕が伸び始め、8 tickかけて最大12ブロック先までパンチが届く
		SkillTickScheduler.schedule(5, () -> {
			if (!player.isAlive() || player.isRemoved()) {
				return false;
			}
			ServerLevel lvl = player.level();
			if (step[0] == 0) {
				fixedDir[0] = player.getLookAngle().normalize();
				fixedOrigin[0] = player.getEyePosition().add(0, -0.2, 0);
				// 発射音（風を切る音）
				lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
						SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.2F, 0.85F);
			}

			int currentStep = step[0];
			if (currentStep >= 8) {
				return false;
			}

			// 1ステップあたり1.5ブロックずつ伸びる（最大12ブロック）
			double prevDist = currentStep * 1.5;
			double currDist = (currentStep + 1) * 1.5;
			Vec3 start = fixedOrigin[0].add(fixedDir[0].scale(prevDist));
			Vec3 end = fixedOrigin[0].add(fixedDir[0].scale(currDist));

			// パンチの軌道にパーティクルを出す
			Vec3 mid = start.lerp(end, 0.5);
			lvl.sendParticles(ParticleTypes.CLOUD, mid.x, mid.y, mid.z, 2, 0.1, 0.1, 0.1, 0.02);

			// 判定ボックス（少し太めにして当てやすくする）
			AABB searchBox = new AABB(start, end).inflate(0.85);
			List<Entity> targets = lvl.getEntities(player, searchBox,
					e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator());

			for (Entity target : targets) {
				if (hitEntities.contains(target.getUUID())) {
					continue;
				}
				hitEntities.add(target.getUUID());

				if (target instanceof LivingEntity living) {
					// ダメージ（10.0F = ハート5個分）
					living.hurtServer(lvl, player.damageSources().playerAttack(player), 10.0F);
					// 強いノックバック
					Vec3 knock = fixedDir[0].scale(1.6).add(0, 0.45, 0);
					living.push(knock.x, knock.y, knock.z);
					living.hurtMarked = true;

					// ヒットエフェクト
					lvl.sendParticles(ParticleTypes.EXPLOSION,
							living.getX(), living.getY() + living.getBbHeight() * 0.5, living.getZ(),
							1, 0, 0, 0, 0);
					lvl.sendParticles(ParticleTypes.CRIT,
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
}
