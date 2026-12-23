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
 * ゾロとサンジの技定義（計5技）。
 */
public final class OnePieceExtrasSkills {

	public static final String ONI_GIRI_ID = "oni_giri";
	public static final String SANZEN_SEKAI_ID = "sanzen_sekai";
	public static final String SHISHI_SONSON_ID = "shishi_sonson";
	public static final String DIABLE_JAMBE_ID = "diable_jambe";
	public static final String CONCASSE_ID = "concasse";

	public static final SkillDefinition ONI_GIRI = new SkillDefinition(
			ONI_GIRI_ID,
			"三刀流・鬼斬り",
			"両腕を交差させて構え、前方へ踏み込みながらX字の斬撃を叩き込む。",
			SkillCharacter.ZORO,
			List.of(new SkillCost(Items.IRON_SWORD, 2), new SkillCost(Items.IRON_INGOT, 6)),
			60, 20, OnePieceExtrasSkills::executeOniGiri
	);

	public static final SkillDefinition SANZEN_SEKAI = new SkillDefinition(
			SANZEN_SEKAI_ID,
			"三刀流奥義・三千世界",
			"剣を高速回転させながら前方へ突進し、周囲の敵を斬り伏せる奥義。",
			SkillCharacter.ZORO,
			List.of(new SkillCost(Items.DIAMOND_SWORD, 1), new SkillCost(Items.IRON_INGOT, 10)),
			100, 26, OnePieceExtrasSkills::executeSanzenSekai
	);

	public static final SkillDefinition SHISHI_SONSON = new SkillDefinition(
			SHISHI_SONSON_ID,
			"一刀流・獅子歌歌",
			"深い居合の構えから一瞬で前方12ブロックを駆け抜け、一閃で敵を斬る。",
			SkillCharacter.ZORO,
			List.of(new SkillCost(Items.IRON_SWORD, 1), new SkillCost(Items.FEATHER, 6)),
			70, 18, OnePieceExtrasSkills::executeShishiSonson
	);

	public static final SkillDefinition DIABLE_JAMBE = new SkillDefinition(
			DIABLE_JAMBE_ID,
			"悪魔風脚（ディアブルジャンブ）",
			"高速回転の摩擦で右脚に高熱の炎を纏い、30秒間移動・攻撃力が上昇する。",
			SkillCharacter.SANJI,
			List.of(new SkillCost(Items.BLAZE_POWDER, 6), new SkillCost(Items.COAL, 8)),
			200, 18, OnePieceExtrasSkills::executeDiableJambe
	);

	public static final SkillDefinition CONCASSE = new SkillDefinition(
			CONCASSE_ID,
			"粗砕（コンカッセ）",
			"空中に跳び上がり、回転しながら強烈な踵落としを叩き込む。（悪魔風脚中は炎上付与！）",
			SkillCharacter.SANJI,
			List.of(new SkillCost(Items.IRON_BOOTS, 1), new SkillCost(Items.FEATHER, 4)),
			65, 22, OnePieceExtrasSkills::executeConcasse
	);

	private static void executeOniGiri(ServerPlayer player) {
		player.sendSystemMessage(Component.literal("§2§l「三刀流…『鬼斬り』！！」"));
		SkillTickScheduler.schedule(5, () -> {
			if (!player.isAlive() || player.isRemoved()) return false;
			ServerLevel lvl = player.level();
			Vec3 dir = player.getLookAngle().normalize();
			player.push(dir.x * 1.4, 0.1, dir.z * 1.4);
			lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.3F, 0.85F);

			Vec3 center = player.getEyePosition().add(dir.scale(2.5));
			SkillVfx.stepDust(lvl, player);
			SkillVfx.swordTrail(lvl, player, ModParticles.ZORO_SLASH, true);
			SkillVfx.spawn(lvl, ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 6, 1.0, 0.8, 1.0, 0);
			SkillVfx.spawn(lvl, ParticleTypes.CRIT, center.x, center.y, center.z, 20, 1.2, 0.8, 1.2, 0.2);

			AABB box = player.getBoundingBox().inflate(3.5).move(dir.scale(2.0));
			for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
				if (e instanceof LivingEntity living) {
					living.hurtServer(lvl, player.damageSources().playerAttack(player), 15.0F);
				}
			}
			return false;
		});
	}

	private static void executeSanzenSekai(ServerPlayer player) {
		player.sendSystemMessage(Component.literal("§2§l「三刀流奥義…『三千世界』！！」"));
		final int[] step = { 0 };
		SkillTickScheduler.schedule(4, () -> {
			if (!player.isAlive() || player.isRemoved() || step[0] >= 5) return false;
			ServerLevel lvl = player.level();
			Vec3 dir = player.getLookAngle().normalize();
			player.push(dir.x * 0.9, 0.05, dir.z * 0.9);
			lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.2F, 1.1F + step[0] * 0.1F);

			Vec3 p = player.position().add(0, 1.0, 0).add(dir.scale(2.0));
			SkillVfx.swordTrail(lvl, player, ModParticles.ZORO_SLASH, true);
			SkillVfx.spawn(lvl, ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 5, 1.5, 1.0, 1.5, 0);
			SkillVfx.spawn(lvl, ParticleTypes.CLOUD, p.x, p.y, p.z, 8, 1.2, 0.8, 1.2, 0.05);

			AABB box = player.getBoundingBox().inflate(4.0).move(dir.scale(2.0));
			for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
				if (e instanceof LivingEntity living) {
					living.hurtServer(lvl, player.damageSources().playerAttack(player), 5.0F);
				}
			}
			step[0]++;
			return step[0] < 5;
		});
	}

	private static void executeShishiSonson(ServerPlayer player) {
		player.sendSystemMessage(Component.literal("§2「一刀流 居合…『獅子歌歌』！！」"));
		SkillTickScheduler.schedule(6, () -> {
			if (!player.isAlive() || player.isRemoved()) return false;
			ServerLevel lvl = player.level();
			Vec3 dir = player.getLookAngle().normalize();
			Vec3 start = player.position().add(0, 1.0, 0);
			SkillVfx.stepDust(lvl, player);
			SkillVfx.swordTrail(lvl, player, ModParticles.ZORO_SLASH, false);
			player.push(dir.x * 2.4, 0.08, dir.z * 2.4);
			lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.4F, 1.3F);

			for (double d = 0; d <= 12.0; d += 0.8) {
				Vec3 p = start.add(dir.scale(d));
				SkillVfx.spawn(lvl, ParticleTypes.END_ROD, p.x, p.y, p.z, 2, 0.2, 0.2, 0.2, 0.02);
				SkillVfx.spawn(lvl, ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.2, 0.2, 0.2, 0);
			}

			AABB box = new AABB(start, start.add(dir.scale(12.0))).inflate(1.5);
			for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
				if (e instanceof LivingEntity living) {
					living.hurtServer(lvl, player.damageSources().playerAttack(player), 16.0F);
				}
			}
			return false;
		});
	}

	private static void executeDiableJambe(ServerPlayer player) {
		int duration = 600;
		SkillDataManager.activateDiableJambe(player, duration);
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, duration, 1, false, false));
		player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, duration, 0, false, false));

		ServerLevel lvl = player.level();
		lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.1F, 1.1F);
		SkillVfx.spawn(lvl, ParticleTypes.FLAME, player.getX(), player.getY() + 0.5, player.getZ(), 30, 0.5, 0.4, 0.5, 0.08);
		player.sendSystemMessage(Component.literal("§6§l「悪魔風脚（ディアブルジャンブ）！！」 §7(効果時間: 30秒)"));

		SkillTickScheduler.schedule(0, () -> {
			if (!player.isAlive() || player.isRemoved()) return false;
			if (!SkillDataManager.isDiableJambe(player)) {
				player.sendSystemMessage(Component.literal("§7悪魔風脚の効果が切れた…"));
				return false;
			}
			if (player.level().getGameTime() % 3 == 0) {
				SkillVfx.spawn(player.level(), ParticleTypes.FLAME,
						player.getX(), player.getY() + 0.3, player.getZ(), 4, 0.25, 0.2, 0.25, 0.02);
			}
			return true;
		});
	}

	private static void executeConcasse(ServerPlayer player) {
		boolean diable = SkillDataManager.isDiableJambe(player);
		player.sendSystemMessage(Component.literal(diable ? "§6§l「悪魔風脚…粗砕（コンカッセ）！！」" : "§e「粗砕（コンカッセ）！！」"));
		Vec3 jump = player.getLookAngle().normalize().scale(0.8).add(0, 0.75, 0);
		player.push(jump.x, jump.y, jump.z);

		SkillTickScheduler.schedule(9, () -> {
			if (!player.isAlive() || player.isRemoved()) return false;
			ServerLevel lvl = player.level();
			lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 1.2F);
			SkillVfx.spawn(lvl, diable ? ParticleTypes.FLAME : ParticleTypes.CLOUD,
					player.getX(), player.getY() + 0.3, player.getZ(), 35, 1.5, 0.3, 1.5, 0.12);

			AABB box = player.getBoundingBox().inflate(3.5, 2.0, 3.5);
			for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
				if (e instanceof LivingEntity living) {
					living.hurtServer(lvl, player.damageSources().playerAttack(player), diable ? 22.0F : 16.0F);
					if (diable) living.igniteForSeconds(5);
				}
			}
			return false;
		});
	}
}
