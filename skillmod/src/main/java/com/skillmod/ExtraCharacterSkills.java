package com.skillmod;

import java.util.List;

import net.minecraft.core.particles.ParticleOptions;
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
 * 全9キャラクターの追加技（各キャラ5種・計45技）。
 */
public final class ExtraCharacterSkills {

	public static void registerAll() {
		// ルフィ (+5)
		reg("gomu_gatling", "ゴムゴムの銃乱打（ガトリング）", "両腕を高速で連続して伸ばし、前方の敵を連打で吹き飛ばす。", SkillCharacter.LUFFY,
				List.of(new SkillCost(Items.SLIME_BALL, 12), new SkillCost(Items.IRON_INGOT, 6)), 70, 24,
				p -> gatlingEffect(p, "§c「ゴムゴムの銃乱打（ガトリング）！！」", 10.0, 18.0F, ModParticles.GOMU_IMPACT));
		reg("gomu_whip", "ゴムゴムの鞭（ウィップ）", "脚を長く伸ばして横薙ぎに振り回し、周囲の敵を一掃する。", SkillCharacter.LUFFY,
				List.of(new SkillCost(Items.SLIME_BALL, 8), new SkillCost(Items.LEATHER_BOOTS, 1)), 55, 20,
				p -> aoeAttack(p, "§c「ゴムゴムの鞭！！」", 5.0, 12.0F, ModParticles.GOMU_IMPACT, SoundEvents.PLAYER_ATTACK_SWEEP, false));
		reg("gomu_bell", "ゴムゴムの鐘（ベル）", "首を伸ばして強烈な頭突きを叩き込む。", SkillCharacter.LUFFY,
				List.of(new SkillCost(Items.SLIME_BALL, 8), new SkillCost(Items.IRON_HELMET, 1)), 55, 18,
				p -> beamAttack(p, "§c「ゴムゴムの鐘！！」", 6.0, 15.0F, ModParticles.GOMU_IMPACT, SoundEvents.GENERIC_EXPLODE.value()));
		reg("gomu_axe", "ゴムゴムの斧（アックス）", "高く伸ばした脚を一気に振り下ろし、地面を砕く。", SkillCharacter.LUFFY,
				List.of(new SkillCost(Items.SLIME_BALL, 10), new SkillCost(Items.IRON_AXE, 1)), 65, 22,
				p -> aoeAttack(p, "§c「ゴムゴムの斧！！」", 4.5, 16.0F, ModParticles.GOMU_IMPACT, SoundEvents.GENERIC_EXPLODE.value(), false));
		reg("gomu_elephant_gun", "ゴムゴムの象銃（エレファントガン）", "巨大な拳を叩き込み、敵を粉砕する。", SkillCharacter.LUFFY,
				List.of(new SkillCost(Items.SLIME_BLOCK, 2), new SkillCost(Items.OBSIDIAN, 4)), 90, 24,
				p -> beamAttack(p, "§c§l「ゴムゴムの象銃（エレファントガン）！！」", 12.0, 22.0F, ModParticles.GOMU_IMPACT, SoundEvents.GENERIC_EXPLODE.value()));

		// ゾロ (+5)
		reg("zoro_pound_ho", "百八煩悩鳳（ポンドほう）", "斬撃の衝撃波を前方へ飛ばす遠距離技。", SkillCharacter.ZORO,
				List.of(new SkillCost(Items.IRON_SWORD, 1), new SkillCost(Items.FEATHER, 6)), 55, 18,
				p -> beamAttack(p, "§2「百八煩悩鳳！！」", 16.0, 14.0F, ModParticles.ZORO_SLASH, SoundEvents.PLAYER_ATTACK_SWEEP));
		reg("zoro_tatsumaki", "三刀流・龍巻き", "剣を振り回して巨大な竜巻を起こし、周囲の敵を巻き上げる。", SkillCharacter.ZORO,
				List.of(new SkillCost(Items.IRON_SWORD, 2), new SkillCost(Items.FEATHER, 8)), 75, 24,
				p -> vortexEffect(p, "§2「三刀流・龍巻き！！」", 5.5, 15.0F, ModParticles.ZORO_SLASH));
		reg("zoro_ushi_bari", "三刀流・牛針", "両腕を構えて前方へ連続突きを繰り出す。", SkillCharacter.ZORO,
				List.of(new SkillCost(Items.IRON_SWORD, 2), new SkillCost(Items.IRON_INGOT, 4)), 60, 20,
				p -> dashAttack(p, "§2「三刀流・牛針！！」", 10.0, 14.0F, ModParticles.ZORO_SLASH));
		reg("zoro_ashura", "鬼気九刀流・阿修羅", "九本の剣の幻影で敵を圧倒し、致命的な一撃を与える。", SkillCharacter.ZORO,
				List.of(new SkillCost(Items.DIAMOND_SWORD, 1), new SkillCost(Items.ENDER_PEARL, 2)), 110, 26,
				p -> aoeAttack(p, "§5§l「鬼気 九刀流…『阿修羅』！！」", 5.5, 22.0F, ModParticles.DOMAIN_AURA, SoundEvents.PLAYER_ATTACK_STRONG, false));
		reg("zoro_daishinkan", "大辰撼（だいしんかん）", "圧倒的な覇気とともに振り下ろす必殺の一刀。", SkillCharacter.ZORO,
				List.of(new SkillCost(Items.IRON_SWORD, 2), new SkillCost(Items.BLAZE_POWDER, 4)), 80, 20,
				p -> beamAttack(p, "§2「大辰撼！！」", 10.0, 18.0F, ModParticles.ZORO_SLASH, SoundEvents.PLAYER_ATTACK_STRONG));

		// サンジ (+5)
		reg("sanji_collier", "首肉（コリエ）", "素早い蹴りを敵の首元へ叩き込む。", SkillCharacter.SANJI,
				List.of(new SkillCost(Items.IRON_BOOTS, 1), new SkillCost(Items.FEATHER, 4)), 45, 16,
				p -> beamAttack(p, "§e「首肉（コリエ）！！」", 5.0, 12.0F, ModParticles.SANJI_FLAME, SoundEvents.PLAYER_ATTACK_STRONG));
		reg("sanji_epaule", "肩肉（エポール）", "踏み込みから肩への強烈な蹴り上げを放つ。", SkillCharacter.SANJI,
				List.of(new SkillCost(Items.IRON_BOOTS, 1), new SkillCost(Items.IRON_INGOT, 4)), 50, 16,
				p -> dashAttack(p, "§e「肩肉（エポール）！！」", 8.0, 13.0F, ModParticles.SANJI_FLAME));
		reg("sanji_mouton", "羊肉（ムートン）ショット", "空中で回転し、強烈な回し蹴りで敵を吹き飛ばす。", SkillCharacter.SANJI,
				List.of(new SkillCost(Items.IRON_BOOTS, 1), new SkillCost(Items.GUNPOWDER, 4)), 65, 20,
				p -> beamAttack(p, "§e「羊肉（ムートン）ショット！！」", 8.0, 16.0F, ModParticles.SANJI_FLAME, SoundEvents.GENERIC_EXPLODE.value()));
		reg("sanji_spectre", "焼き鉄鍋スペクトル", "空から無数の炎の蹴りを地上へ降り注がせる。", SkillCharacter.SANJI,
				List.of(new SkillCost(Items.BLAZE_POWDER, 6), new SkillCost(Items.FEATHER, 6)), 80, 24,
				p -> aoeAttack(p, "§6「焼き鉄鍋（ポアル・ア・フリール）スペクトル！！」", 5.0, 18.0F, ModParticles.SANJI_FLAME, SoundEvents.FIRECHARGE_USE, true));
		reg("sanji_flambage", "画竜点睛（フランバージュ）ショット", "炎を纏った一撃を叩き込み、敵を爆炎で包む。", SkillCharacter.SANJI,
				List.of(new SkillCost(Items.BLAZE_POWDER, 8), new SkillCost(Items.IRON_BOOTS, 1)), 90, 22,
				p -> beamAttack(p, "§6§l「悪魔風脚…画竜点睛ショット！！」", 9.0, 21.0F, ModParticles.SANJI_FLAME, SoundEvents.GENERIC_EXPLODE.value()));

		// 孫悟空 (+5)
		reg("goku_kaioken", "界王拳", "赤い気を纏い、30秒間攻撃力と移動速度を大幅に引き上げる。", SkillCharacter.GOKU,
				List.of(new SkillCost(Items.REDSTONE, 12), new SkillCost(Items.BLAZE_POWDER, 4)), 200, 16,
				p -> buffSkill(p, "§c§l「界王拳！！」", MobEffects.STRENGTH, MobEffects.SPEED, ModParticles.HINOKAMI_SLASH));
		reg("goku_genkidama", "元気玉", "巨大な光の玉を放ち、周囲を巻き込む大爆発を起こす。", SkillCharacter.GOKU,
				List.of(new SkillCost(Items.GLOWSTONE, 4), new SkillCost(Items.DIAMOND, 2)), 140, 28,
				p -> slamEffect(p, "§b§l「元気玉ーーーっ！！」", 10.0, 28.0F, ModParticles.KI_BLAST));
		reg("goku_shunkan", "瞬間移動", "視線の先（最大16ブロック）へ一瞬でワープする。", SkillCharacter.GOKU,
				List.of(new SkillCost(Items.ENDER_PEARL, 4), new SkillCost(Items.FEATHER, 4)), 60, 12,
				ExtraCharacterSkills::executeTeleport);
		reg("goku_taiyoken", "太陽拳", "強烈な閃光で周囲の敵に盲目と移動低下を与える。", SkillCharacter.GOKU,
				List.of(new SkillCost(Items.GLOWSTONE_DUST, 8), new SkillCost(Items.GOLD_INGOT, 2)), 90, 16,
				ExtraCharacterSkills::executeTaiyoken);
		reg("goku_ryuken", "龍拳", "黄金の龍を纏って前方へ突進し、敵を貫く。", SkillCharacter.GOKU,
				List.of(new SkillCost(Items.GOLD_BLOCK, 1), new SkillCost(Items.BLAZE_ROD, 4)), 120, 24,
				p -> dashAttack(p, "§6§l「龍拳爆発！！」", 14.0, 24.0F, ModParticles.THUNDER_SPARK));

		// 炭治郎 (+5)
		reg("tanjiro_minamo", "水の呼吸・水面斬り", "水平一閃の鋭い斬撃で前方の敵を斬り伏せる。", SkillCharacter.TANJIRO,
				List.of(new SkillCost(Items.WATER_BUCKET, 1), new SkillCost(Items.IRON_INGOT, 4)), 45, 16,
				p -> beamAttack(p, "§b「水の呼吸 壱ノ型…水面斬り！！」", 7.0, 13.0F, ModParticles.WATER_SLASH, SoundEvents.PLAYER_ATTACK_SWEEP));
		reg("tanjiro_mizuguruma", "水の呼吸・水車", "空中で縦に回転しながら斬りつける。", SkillCharacter.TANJIRO,
				List.of(new SkillCost(Items.WATER_BUCKET, 1), new SkillCost(Items.FEATHER, 4)), 55, 20,
				p -> aoeAttack(p, "§b「水の呼吸 弐ノ型…水車！！」", 4.5, 14.0F, ModParticles.WATER_SLASH, SoundEvents.GENERIC_SPLASH, false));
		reg("tanjiro_uchishio", "水の呼吸・打潮", "波打つような連続斬撃を前方へ放つ。", SkillCharacter.TANJIRO,
				List.of(new SkillCost(Items.WATER_BUCKET, 1), new SkillCost(Items.LAPIS_LAZULI, 6)), 60, 20,
				p -> beamAttack(p, "§b「水の呼吸 陸ノ型…ねじれ渦・打潮！！」", 9.0, 15.0F, ModParticles.WATER_SLASH, SoundEvents.PLAYER_ATTACK_SWEEP));
		reg("tanjiro_hekira", "ヒノカミ神楽・碧羅の天", "太陽のような円環の斬撃を頭上から叩き込む。", SkillCharacter.TANJIRO,
				List.of(new SkillCost(Items.BLAZE_POWDER, 8), new SkillCost(Items.GOLD_INGOT, 4)), 80, 22,
				p -> aoeAttack(p, "§6「ヒノカミ神楽…碧羅の天！！」", 5.0, 18.0F, ModParticles.HINOKAMI_SLASH, SoundEvents.FIRECHARGE_USE, true));
		reg("tanjiro_shakkotsu", "ヒノカミ神楽・灼骨炎陽", "渦巻く炎の斬撃で敵を焼き尽くす。", SkillCharacter.TANJIRO,
				List.of(new SkillCost(Items.BLAZE_ROD, 3), new SkillCost(Items.COAL, 8)), 90, 24,
				p -> beamAttack(p, "§6§l「ヒノカミ神楽…灼骨炎陽！！」", 10.0, 20.0F, ModParticles.HINOKAMI_SLASH, SoundEvents.FIRECHARGE_USE));

		// 善逸 (+5)
		reg("zenitsu_rokuren", "霹靂一閃・六連", "6連続の雷速ダッシュで周囲の敵を切り刻む。", SkillCharacter.ZENITSU,
				List.of(new SkillCost(Items.GOLD_INGOT, 8), new SkillCost(Items.REDSTONE, 12)), 85, 22,
				p -> dashAttack(p, "§e「霹靂一閃…六連！！」", 16.0, 18.0F, ModParticles.THUNDER_SPARK));
		reg("zenitsu_hachiren", "霹靂一閃・八連", "8連続の電光石火の連撃を叩き込む。", SkillCharacter.ZENITSU,
				List.of(new SkillCost(Items.GOLD_INGOT, 12), new SkillCost(Items.REDSTONE, 16)), 100, 24,
				p -> dashAttack(p, "§e「霹靂一閃…八連！！」", 18.0, 21.0F, ModParticles.THUNDER_SPARK));
		reg("zenitsu_shinsoku", "霹靂一閃・神速", "限界を超えた神速の一閃を放つ。", SkillCharacter.ZENITSU,
				List.of(new SkillCost(Items.DIAMOND, 2), new SkillCost(Items.GOLD_INGOT, 8)), 110, 16,
				p -> dashAttack(p, "§e§l「霹靂一閃…神速！！」", 22.0, 24.0F, ModParticles.THUNDER_SPARK));
		reg("zenitsu_honoikazuchi", "漆ノ型・火雷神", "雷の龍を伴い、全てを貫く究極の一閃。", SkillCharacter.ZENITSU,
				List.of(new SkillCost(Items.GOLD_BLOCK, 1), new SkillCost(Items.BLAZE_POWDER, 8)), 140, 24,
				p -> dashAttack(p, "§6§l「雷の呼吸 漆ノ型…火雷神！！」", 24.0, 28.0F, ModParticles.THUNDER_SPARK));
		reg("zenitsu_ikaku", "雷鳴の轟き", "周囲に雷撃の衝撃波を放ち、敵を吹き飛ばす。", SkillCharacter.ZENITSU,
				List.of(new SkillCost(Items.REDSTONE, 10), new SkillCost(Items.GUNPOWDER, 4)), 65, 18,
				p -> aoeAttack(p, "§e「雷鳴！！」", 5.5, 13.0F, ModParticles.THUNDER_SPARK, SoundEvents.LIGHTNING_BOLT_THUNDER, false));

		// 五条悟 (+5)
		reg("gojo_ao", "術式順転「蒼」", "強大な引力で前方の敵を引き寄せ、圧縮してダメージを与える。", SkillCharacter.GOJO,
				List.of(new SkillCost(Items.LAPIS_LAZULI, 10), new SkillCost(Items.ENDER_PEARL, 2)), 70, 20,
				p -> pullEffect(p, "§b「術式順転…『蒼』」", 10.0, 15.0F, ModParticles.KI_BLAST));
		reg("gojo_aka", "術式反転「赫」", "強烈な斥力で前方の敵を遥か彼方へ吹き飛ばす。", SkillCharacter.GOJO,
				List.of(new SkillCost(Items.REDSTONE, 10), new SkillCost(Items.ENDER_PEARL, 2)), 75, 20,
				p -> beamAttack(p, "§c「術式反転…『赫』」", 16.0, 17.0F, ModParticles.HINOKAMI_SLASH, SoundEvents.GENERIC_EXPLODE.value()));
		reg("gojo_infinity", "無下限呪術「無限」", "15秒間、高い耐性と再生能力を得る。", SkillCharacter.GOJO,
				List.of(new SkillCost(Items.AMETHYST_SHARD, 8), new SkillCost(Items.DIAMOND, 1)), 220, 16,
				p -> buffSkill(p, "§b「大丈夫、僕最強だから」", MobEffects.RESISTANCE, MobEffects.REGENERATION, ModParticles.DOMAIN_AURA));
		reg("gojo_murasaki_max", "虚式「茈」・最大出力", "全てを消し飛ばす特大の虚式「茈」を放つ。", SkillCharacter.GOJO,
				List.of(new SkillCost(Items.NETHER_STAR, 1), new SkillCost(Items.ENDER_PEARL, 6)), 200, 28,
				p -> beamAttack(p, "§5§l「虚式…『茈』（最大出力）」", 28.0, 32.0F, ModParticles.MURASAKI_ORB, SoundEvents.GENERIC_EXPLODE.value()));
		reg("gojo_kokusen", "黒閃（五条）", "無下限の打撃に黒閃を乗せた強烈な一撃。", SkillCharacter.GOJO,
				List.of(new SkillCost(Items.OBSIDIAN, 4), new SkillCost(Items.AMETHYST_SHARD, 6)), 70, 18,
				p -> beamAttack(p, "§4§l「黒閃！！」", 6.0, 20.0F, ModParticles.BLACK_FLASH, SoundEvents.GENERIC_EXPLODE.value()));

		// 虎杖悠仁 (+5)
		reg("itadori_keiteiken", "逕庭拳（けいていけん）", "打撃の直後に遅れて呪力の衝撃が炸裂する二段攻撃。", SkillCharacter.ITADORI,
				List.of(new SkillCost(Items.IRON_INGOT, 6), new SkillCost(Items.COAL, 6)), 55, 18,
				p -> beamAttack(p, "§d「逕庭拳！！」", 5.5, 14.0F, ModParticles.KI_BLAST, SoundEvents.PLAYER_ATTACK_STRONG));
		reg("itadori_ren_kokusen", "連続黒閃", "黒閃を連続で叩き込み、敵を圧倒する。", SkillCharacter.ITADORI,
				List.of(new SkillCost(Items.OBSIDIAN, 6), new SkillCost(Items.BLAZE_POWDER, 6)), 95, 22,
				p -> beamAttack(p, "§4§l「黒閃…連撃！！」", 7.0, 24.0F, ModParticles.BLACK_FLASH, SoundEvents.GENERIC_EXPLODE.value()));
		reg("itadori_kai", "解（カイ・虎杖）", "対象に斬撃を飛ばす。", SkillCharacter.ITADORI,
				List.of(new SkillCost(Items.IRON_SWORD, 1), new SkillCost(Items.REDSTONE, 6)), 65, 18,
				p -> beamAttack(p, "§c「解（カイ）！！」", 12.0, 15.0F, ModParticles.SUKUNA_SLASH, SoundEvents.PLAYER_ATTACK_SWEEP));
		reg("itadori_senketsu", "赤血操術・穿血", "圧縮した血のレーザーを一直線に放つ。", SkillCharacter.ITADORI,
				List.of(new SkillCost(Items.REDSTONE_BLOCK, 1), new SkillCost(Items.IRON_INGOT, 4)), 80, 20,
				p -> beamAttack(p, "§4「穿血！！」", 18.0, 17.0F, ModParticles.SUKUNA_SLASH, SoundEvents.ARROW_SHOOT));
		reg("itadori_jump", "超人跳躍", "驚異的な脚力で前方へ大きく跳躍し、移動速度が上がる。", SkillCharacter.ITADORI,
				List.of(new SkillCost(Items.FEATHER, 8), new SkillCost(Items.SLIME_BALL, 4)), 50, 16,
				p -> buffSkill(p, "§d「行くぞ！！」", MobEffects.JUMP_BOOST, MobEffects.SPEED, ModParticles.GOMU_IMPACT));

		// 両面宿儺 (+5)
		reg("sukuna_kai", "解（カイ）", "不可視の斬撃を前方へ飛ばし、敵を切り裂く。", SkillCharacter.SUKUNA,
				List.of(new SkillCost(Items.IRON_SWORD, 2), new SkillCost(Items.NETHERRACK, 8)), 50, 16,
				p -> beamAttack(p, "§c「解（カイ）」", 16.0, 16.0F, ModParticles.SUKUNA_SLASH, SoundEvents.PLAYER_ATTACK_SWEEP));
		reg("sukuna_kumo", "蜘蛛の糸", "足元から周囲に無数の斬撃を広げ、地形ごと切り刻む。", SkillCharacter.SUKUNA,
				List.of(new SkillCost(Items.STRING, 8), new SkillCost(Items.IRON_INGOT, 6)), 75, 20,
				p -> aoeAttack(p, "§c「蜘蛛の糸」", 6.0, 17.0F, ModParticles.SUKUNA_SLASH, SoundEvents.PLAYER_ATTACK_SWEEP, false));
		reg("sukuna_fukuma", "領域展開「伏魔御廚子」", "周囲10ブロックに無数の斬撃の雨を降らせる。", SkillCharacter.SUKUNA,
				List.of(new SkillCost(Items.NETHER_STAR, 1), new SkillCost(Items.BONE_BLOCK, 4)), 180, 28,
				p -> aoeAttack(p, "§4§l「領域展開…『伏魔御廚子』」", 10.0, 26.0F, ModParticles.SUKUNA_SLASH, SoundEvents.GENERIC_EXPLODE.value(), false));
		reg("sukuna_sekai", "世界を断つ斬撃", "空間そのものを断ち切る究極の斬撃を放つ。", SkillCharacter.SUKUNA,
				List.of(new SkillCost(Items.NETHERITE_SCRAP, 1), new SkillCost(Items.DIAMOND_SWORD, 1)), 160, 24,
				p -> beamAttack(p, "§4§l「世界を断つ斬撃」", 24.0, 30.0F, ModParticles.SUKUNA_SLASH, SoundEvents.PLAYER_ATTACK_STRONG));
		reg("sukuna_hanten", "反転術式", "呪力で傷を瞬時に癒やし、体力を大幅に回復する。", SkillCharacter.SUKUNA,
				List.of(new SkillCost(Items.GOLDEN_APPLE, 1), new SkillCost(Items.REDSTONE, 8)), 140, 16,
				ExtraCharacterSkills::executeHeal);
	}

	private static void reg(String id, String name, String desc, SkillCharacter ch,
			List<SkillCost> costs, int cd, int dur, SkillDefinition.SkillExecutor exec) {
		SkillRegistry.registerSkill(new SkillDefinition(id, name, desc, ch, costs, cd, dur, exec));
	}

	private static void gatlingEffect(ServerPlayer player, String msg, double range, float dmg, ParticleOptions particle) {
		player.sendSystemMessage(Component.literal(msg));
		final int[] tick = { 0 };
		SkillTickScheduler.schedule(0, () -> {
			if (!player.isAlive() || player.isRemoved() || tick[0] >= 10) return false;
			ServerLevel lvl = player.level();
			Vec3 dir = player.getLookAngle().normalize();
			Vec3 right = new Vec3(-dir.z, 0, dir.x).normalize();
			for (int i = 0; i < 3; i++) {
				double ox = (Math.random() - 0.5) * 2.2;
				double oy = (Math.random() - 0.5) * 1.6;
				Vec3 p = player.getEyePosition().add(dir.scale(2.0 + Math.random() * (range - 2.0))).add(right.scale(ox)).add(0, oy, 0);
				SkillVfx.spawn(lvl, particle, p.x, p.y, p.z, 3, 0.15, 0.15, 0.15, 0.02);
			}
			lvl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.7F, 1.3F);
			if (tick[0] == 5) {
				AABB box = new AABB(player.getEyePosition(), player.getEyePosition().add(dir.scale(range))).inflate(2.0);
				for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
					if (e instanceof LivingEntity living) living.hurtServer(lvl, player.damageSources().playerAttack(player), dmg);
				}
			}
			tick[0]++;
			return tick[0] < 10;
		});
	}

	private static void vortexEffect(ServerPlayer player, String msg, double radius, float dmg, ParticleOptions particle) {
		player.sendSystemMessage(Component.literal(msg));
		ServerLevel lvl = player.level();
		lvl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.3F, 0.8F);
		for (int i = 0; i < 36; i++) {
			double a = i * 0.45;
			double r = 1.0 + (i / 36.0) * radius;
			double y = player.getY() + 0.3 + (i / 36.0) * 5.0;
			SkillVfx.spawn(lvl, particle, player.getX() + Math.cos(a) * r, y, player.getZ() + Math.sin(a) * r, 3, 0.1, 0.1, 0.1, 0.02);
		}
		AABB box = player.getBoundingBox().inflate(radius, 3.0, radius);
		for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
			if (e instanceof LivingEntity living) {
				living.hurtServer(lvl, player.damageSources().playerAttack(player), dmg);
				living.push(0, 0.8, 0);
			}
		}
	}

	private static void slamEffect(ServerPlayer player, String msg, double range, float dmg, ParticleOptions particle) {
		player.sendSystemMessage(Component.literal(msg));
		ServerLevel lvl = player.level();
		Vec3 center = player.position().add(player.getLookAngle().normalize().scale(range));
		for (double y = 10.0; y >= 0.5; y -= 1.0) {
			SkillVfx.spawn(lvl, particle, center.x, center.y + y, center.z, 10, 1.2, 0.4, 1.2, 0.03);
		}
		lvl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.6F, 0.7F);
		SkillVfx.spawn(lvl, ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 1.0, center.z, 2, 0.5, 0.5, 0.5, 0);
		AABB box = new AABB(center.x - 5.0, center.y - 2.0, center.z - 5.0, center.x + 5.0, center.y + 5.0, center.z + 5.0);
		for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
			if (e instanceof LivingEntity living) living.hurtServer(lvl, player.damageSources().playerAttack(player), dmg);
		}
	}

	private static void pullEffect(ServerPlayer player, String msg, double range, float dmg, ParticleOptions particle) {
		player.sendSystemMessage(Component.literal(msg));
		ServerLevel lvl = player.level();
		Vec3 center = player.getEyePosition().add(player.getLookAngle().normalize().scale(range));
		lvl.playSound(null, center.x, center.y, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.3F, 1.4F);
		SkillVfx.spawn(lvl, particle, center.x, center.y, center.z, 40, 2.5, 2.5, 2.5, -0.15);
		AABB box = new AABB(center.x - 6.0, center.y - 4.0, center.z - 6.0, center.x + 6.0, center.y + 4.0, center.z + 6.0);
		for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
			if (e instanceof LivingEntity living) {
				living.hurtServer(lvl, player.damageSources().playerAttack(player), dmg);
				Vec3 pull = center.subtract(living.position()).normalize().scale(1.6);
				living.push(pull.x, pull.y + 0.3, pull.z);
			}
		}
	}

	private static void beamAttack(ServerPlayer player, String msg, double range, float dmg,
			ParticleOptions particle, net.minecraft.sounds.SoundEvent sound) {
		ServerLevel lvl = player.level();
		player.sendSystemMessage(Component.literal(msg));
		lvl.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.2F, 1.0F);
		Vec3 dir = player.getLookAngle().normalize();
		Vec3 origin = player.getEyePosition().add(0, -0.2, 0);
		for (double d = 1.0; d <= range; d += 0.6) {
			Vec3 p = origin.add(dir.scale(d));
			SkillVfx.spawn(lvl, particle, p.x, p.y, p.z, 8, 0.4, 0.4, 0.4, 0.04);
			if (((int) d) % 3 == 0) {
				SkillVfx.spawn(lvl, ParticleTypes.CLOUD, p.x, p.y, p.z, 4, 0.6, 0.6, 0.6, 0.02);
			}
		}
		Vec3 tip = origin.add(dir.scale(range));
		SkillVfx.spawn(lvl, ParticleTypes.EXPLOSION, tip.x, tip.y, tip.z, 2, 0.4, 0.4, 0.4, 0.0);
		AABB box = new AABB(origin, tip).inflate(1.5);
		for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
			if (e instanceof LivingEntity living) {
				living.hurtServer(lvl, player.damageSources().playerAttack(player), dmg);
				living.push(dir.x * 1.6, 0.4, dir.z * 1.6);
				SkillVfx.spawn(lvl, particle, living.getX(), living.getY() + 1.0, living.getZ(), 12, 0.4, 0.5, 0.4, 0.08);
			}
		}
	}

	private static void aoeAttack(ServerPlayer player, String msg, double radius, float dmg,
			ParticleOptions particle, net.minecraft.sounds.SoundEvent sound, boolean ignite) {
		ServerLevel lvl = player.level();
		player.sendSystemMessage(Component.literal(msg));
		lvl.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.2F, 0.9F);
		for (int i = 0; i < 16; i++) {
			double a = i * (Math.PI * 2.0 / 16.0);
			double x = player.getX() + Math.cos(a) * (radius * 0.75);
			double z = player.getZ() + Math.sin(a) * (radius * 0.75);
			SkillVfx.spawn(lvl, particle, x, player.getY() + 1.0, z, 8, 0.3, 0.5, 0.3, 0.05);
		}
		SkillVfx.spawn(lvl, ParticleTypes.CLOUD, player.getX(), player.getY() + 0.5, player.getZ(), 20, radius * 0.4, 0.3, radius * 0.4, 0.08);
		AABB box = player.getBoundingBox().inflate(radius, 2.5, radius);
		for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
			if (e instanceof LivingEntity living) {
				living.hurtServer(lvl, player.damageSources().playerAttack(player), dmg);
				if (ignite) living.igniteForSeconds(5);
			}
		}
	}

	private static void dashAttack(ServerPlayer player, String msg, double range, float dmg, ParticleOptions particle) {
		ServerLevel lvl = player.level();
		player.sendSystemMessage(Component.literal(msg));
		Vec3 dir = player.getLookAngle().normalize();
		Vec3 start = player.position().add(0, 1.0, 0);
		player.push(dir.x * 2.2, 0.08, dir.z * 2.2);
		lvl.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.2F, 1.2F);
		for (double d = 0; d <= range; d += 0.5) {
			Vec3 p = start.add(dir.scale(d));
			SkillVfx.spawn(lvl, particle, p.x, p.y, p.z, 8, 0.35, 0.35, 0.35, 0.06);
			SkillVfx.spawn(lvl, ParticleTypes.END_ROD, p.x, p.y, p.z, 2, 0.15, 0.15, 0.15, 0.02);
		}
		AABB box = new AABB(start, start.add(dir.scale(range))).inflate(1.5);
		for (Entity e : lvl.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
			if (e instanceof LivingEntity living) {
				living.hurtServer(lvl, player.damageSources().playerAttack(player), dmg);
				SkillVfx.spawn(lvl, particle, living.getX(), living.getY() + 1.0, living.getZ(), 10, 0.3, 0.4, 0.3, 0.08);
			}
		}
	}

	private static void buffSkill(ServerPlayer player, String msg,
			net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> e1,
			net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> e2,
			ParticleOptions particle) {
		player.sendSystemMessage(Component.literal(msg));
		player.addEffect(new MobEffectInstance(e1, 600, 1, false, false));
		player.addEffect(new MobEffectInstance(e2, 600, 1, false, false));
		for (int i = 0; i < 12; i++) {
			double a = i * (Math.PI * 2.0 / 12.0);
			double x = player.getX() + Math.cos(a) * 1.2;
			double z = player.getZ() + Math.sin(a) * 1.2;
			SkillVfx.spawn(player.level(), particle, x, player.getY() + 0.3 + i * 0.15, z, 5, 0.15, 0.15, 0.15, 0.05);
		}
	}

	private static void executeTeleport(ServerPlayer player) {
		ServerLevel lvl = player.level();
		Vec3 target = player.getEyePosition().add(player.getLookAngle().normalize().scale(12.0));
		SkillVfx.spawn(lvl, ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 25, 0.4, 0.8, 0.4, 0.2);
		player.teleportTo(target.x, target.y, target.z);
		lvl.playSound(null, target.x, target.y, target.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
		SkillVfx.spawn(lvl, ParticleTypes.PORTAL, target.x, target.y + 1.0, target.z, 25, 0.4, 0.8, 0.4, 0.2);
	}

	private static void executeTaiyoken(ServerPlayer player) {
		ServerLevel lvl = player.level();
		player.sendSystemMessage(Component.literal("§e§l「太陽拳！！」"));
		SkillVfx.spawn(lvl, ParticleTypes.END_ROD, player.getX(), player.getY() + 1.5, player.getZ(), 60, 2.0, 1.5, 2.0, 0.1);
		for (Entity e : lvl.getEntities(player, player.getBoundingBox().inflate(10.0), ent -> ent instanceof LivingEntity && ent.isAlive())) {
			if (e instanceof LivingEntity living) {
				living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120, 0, false, false));
				living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, 2, false, false));
			}
		}
	}

	private static void executeHeal(ServerPlayer player) {
		player.sendSystemMessage(Component.literal("§d「反転術式」"));
		player.heal(12.0F);
		SkillVfx.spawn(player.level(), ParticleTypes.HEART, player.getX(), player.getY() + 1.5, player.getZ(), 15, 0.5, 0.5, 0.5, 0.05);
	}
}
