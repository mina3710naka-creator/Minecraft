package com.skillmod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.skillmod.SkillCharacter;
import com.skillmod.SkillCost;
import com.skillmod.SkillDefinition;
import com.skillmod.SkillTickScheduler;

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
 * 繝｢繝ｳ繧ｭ繝ｼ繝ｻD繝ｻ繝ｫ繝輔ぅ縺ｮ謚螳夂ｾｩ縺ｨ逋ｺ蜍輔Ο繧ｸ繝・け縲・ */
public final class LuffySkills {

	public static final String GOMU_PISTOL_ID = "gomu_gomu_no_pistol";

	public static final SkillDefinition GOMU_GOMU_NO_PISTOL = new SkillDefinition(
			GOMU_PISTOL_ID,
			"繧ｴ繝繧ｴ繝縺ｮ驫・ｼ医ヴ繧ｹ繝医Ν・・,
			"閻輔ｒ繧ｴ繝縺ｮ繧医≧縺ｫ蠕後ｍ縺ｸ蠑輔″縲∝ｼｷ辜医↑繧ｹ繝医Ξ繝ｼ繝医ヱ繝ｳ繝√ｒ蜑肴婿縺ｸ莨ｸ縺ｰ縺励※謨ｵ繧貞聖縺埼｣帙・縺吶・,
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

		// 讒九∴髻ｳ・医ざ繝縺御ｼｸ縺ｳ繧矩浹縺ｮ繧､繝｡繝ｼ繧ｸ・・		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.0F, 0.75F);

		// 逋ｺ蜍墓凾縺ｮ隕也ｷ壽婿蜷代ｒ蝗ｺ螳壹○縺壹∽ｼｸ縺ｳ繧狗椪髢・tick 5)縺ｮ隕也ｷ壹ｒ菴ｿ縺・		final Set<UUID> hitEntities = new HashSet<>();
		final int[] step = { 0 };
		final Vec3[] fixedDir = { null };
		final Vec3[] fixedOrigin = { null };

		// 5 tick蠕後↓閻輔′莨ｸ縺ｳ蟋九ａ縲・ tick縺九￠縺ｦ譛螟ｧ12繝悶Ο繝・け蜈医∪縺ｧ繝代Φ繝√′螻翫￥
		SkillTickScheduler.schedule(5, () -> {
			if (!player.isAlive() || player.isRemoved()) {
				return false;
			}
			ServerLevel lvl = player.level();
			if (step[0] == 0) {
				fixedDir[0] = player.getLookAngle().normalize();
				fixedOrigin[0] = player.getEyePosition().add(0, -0.2, 0);
				// 逋ｺ蟆・浹・磯｢ｨ繧貞・繧矩浹・・				lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
						SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.2F, 0.85F);
			}

			int currentStep = step[0];
			if (currentStep >= 8) {
				return false;
			}

			// 1繧ｹ繝・ャ繝励≠縺溘ｊ1.5繝悶Ο繝・け縺壹▽莨ｸ縺ｳ繧具ｼ域怙螟ｧ12繝悶Ο繝・け・・			double prevDist = currentStep * 1.5;
			double currDist = (currentStep + 1) * 1.5;
			Vec3 start = fixedOrigin[0].add(fixedDir[0].scale(prevDist));
			Vec3 end = fixedOrigin[0].add(fixedDir[0].scale(currDist));

			// 繝代Φ繝√・霆碁％縺ｫ繝代・繝・ぅ繧ｯ繝ｫ繧貞・縺・			Vec3 mid = start.lerp(end, 0.5);
			lvl.sendParticles(ParticleTypes.CLOUD, mid.x, mid.y, mid.z, 2, 0.1, 0.1, 0.1, 0.02);

			// 蛻､螳壹・繝・け繧ｹ・亥ｰ代＠螟ｪ繧√↓縺励※蠖薙※繧・☆縺上☆繧具ｼ・			AABB searchBox = new AABB(start, end).inflate(0.85);
			List<Entity> targets = lvl.getEntities(player, searchBox,
					e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator());

			for (Entity target : targets) {
				if (hitEntities.contains(target.getUUID())) {
					continue;
				}
				hitEntities.add(target.getUUID());

				if (target instanceof LivingEntity living) {
					// 繝繝｡繝ｼ繧ｸ・・0.0F = 繝上・繝・蛟句・・・					living.hurtServer(lvl, player.damageSources().playerAttack(player), 10.0F);
					// 蠑ｷ縺・ヮ繝・け繝舌ャ繧ｯ
					Vec3 knock = fixedDir[0].scale(1.6).add(0, 0.45, 0);
					living.push(knock.x, knock.y, knock.z);

					// 繝偵ャ繝医お繝輔ぉ繧ｯ繝・					lvl.sendParticles(ParticleTypes.EXPLOSION,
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
