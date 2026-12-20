package com.skillmod.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import com.skillmod.DemonSlayerSkills;
import com.skillmod.GokuSkills;
import com.skillmod.JujutsuSkills;
import com.skillmod.LuffySkills;
import com.skillmod.OnePieceExtrasSkills;

/**
 * 繧ｯ繝ｩ繧､繧｢繝ｳ繝亥・縺ｧ蜷・・繝ｬ繧､繝､繝ｼ縺ｮ謚繝｢繝ｼ繧ｷ繝ｧ繝ｳ蜀咲函迥ｶ諷九ｒ邂｡逅・☆繧九・ */
public final class SkillMotionManager {

	private static final Map<String, SkillMotion> MOTIONS = new HashMap<>();
	private static final Map<UUID, ActiveMotion> ACTIVE = new HashMap<>();

	public static final class ActiveMotion {
		public final SkillMotion motion;
		public final int totalTicks;
		public int elapsedTicks = 0;

		public ActiveMotion(SkillMotion motion, int totalTicks) {
			this.motion = motion;
			this.totalTicks = totalTicks;
		}
	}

	static {
		MOTIONS.put(LuffySkills.GOMU_PISTOL_ID, new GomuPistolMotion());
		MOTIONS.put(LuffySkills.GOMU_BAZOOKA_ID, ExtraSkillMotions.BAZOOKA);
		MOTIONS.put(LuffySkills.GOMU_ROCKET_ID, ExtraSkillMotions.ROCKET);
		MOTIONS.put(LuffySkills.GOMU_BALLOON_ID, ExtraSkillMotions.BALLOON);
		MOTIONS.put(LuffySkills.GEAR_SECOND_ID, new GearSecondMotion());
		MOTIONS.put(LuffySkills.JET_PISTOL_MOTION_ID, new JetPistolMotion());

		MOTIONS.put(OnePieceExtrasSkills.ONI_GIRI_ID, ExtraSkillMotions.ONI_GIRI);
		MOTIONS.put(OnePieceExtrasSkills.SANZEN_SEKAI_ID, ExtraSkillMotions.SANZEN_SEKAI);
		MOTIONS.put(OnePieceExtrasSkills.SHISHI_SONSON_ID, ExtraSkillMotions.SHISHI_SONSON);
		MOTIONS.put(OnePieceExtrasSkills.DIABLE_JAMBE_ID, ExtraSkillMotions.DIABLE_JAMBE);
		MOTIONS.put(OnePieceExtrasSkills.CONCASSE_ID, ExtraSkillMotions.CONCASSE);

		MOTIONS.put(GokuSkills.KAMEHAMEHA_ID, new KamehamehaMotion());

		MOTIONS.put(DemonSlayerSkills.HINOKAMI_ENBU_ID, ExtraSkillMotions.HINOKAMI_ENBU);
		MOTIONS.put(DemonSlayerSkills.MIZU_SEISEI_RUTEN_ID, ExtraSkillMotions.SEISEI_RUTEN);
		MOTIONS.put(DemonSlayerSkills.MIZU_TAKITSUBO_ID, ExtraSkillMotions.TAKITSUBO);
		MOTIONS.put(DemonSlayerSkills.HEKIREKI_ISSEN_ID, ExtraSkillMotions.HEKIREKI_ISSEN);

		MOTIONS.put(JujutsuSkills.MURYOKUSHO_ID, ExtraSkillMotions.MURYOKUSHO);
		MOTIONS.put(JujutsuSkills.MURASAKI_ID, ExtraSkillMotions.MURASAKI);
		MOTIONS.put(JujutsuSkills.KOKUSEN_ID, ExtraSkillMotions.KOKUSEN);
		MOTIONS.put(JujutsuSkills.HACHI_FUGA_ID, ExtraSkillMotions.HACHI_FUGA);

		// 追加45技の専用モーション割り当て
		MOTIONS.put("gomu_gatling", ExtraSkillMotions2.GOMU_GATLING);
		MOTIONS.put("gomu_whip", ExtraSkillMotions2.GOMU_WHIP);
		MOTIONS.put("gomu_bell", ExtraSkillMotions2.GOMU_BELL);
		MOTIONS.put("gomu_axe", ExtraSkillMotions2.GOMU_AXE);
		MOTIONS.put("gomu_elephant_gun", ExtraSkillMotions2.ELEPHANT_GUN);

		MOTIONS.put("zoro_pound_ho", ExtraSkillMotions.SHISHI_SONSON);
		MOTIONS.put("zoro_tatsumaki", ExtraSkillMotions2.TATSUMAKI);
		MOTIONS.put("zoro_ushi_bari", ExtraSkillMotions.ONI_GIRI);
		MOTIONS.put("zoro_ashura", ExtraSkillMotions.SANZEN_SEKAI);
		MOTIONS.put("zoro_daishinkan", ExtraSkillMotions.SHISHI_SONSON);

		MOTIONS.put("sanji_collier", ExtraSkillMotions.CONCASSE);
		MOTIONS.put("sanji_epaule", ExtraSkillMotions.CONCASSE);
		MOTIONS.put("sanji_mouton", ExtraSkillMotions2.GOMU_WHIP);
		MOTIONS.put("sanji_spectre", ExtraSkillMotions2.GOMU_AXE);
		MOTIONS.put("sanji_flambage", ExtraSkillMotions.CONCASSE);

		MOTIONS.put("goku_kaioken", ExtraSkillMotions2.KAIOKEN);
		MOTIONS.put("goku_genkidama", ExtraSkillMotions2.GENKIDAMA);
		MOTIONS.put("goku_shunkan", ExtraSkillMotions.MURYOKUSHO);
		MOTIONS.put("goku_taiyoken", ExtraSkillMotions2.TAIYOKEN);
		MOTIONS.put("goku_ryuken", ExtraSkillMotions.KOKUSEN);

		MOTIONS.put("tanjiro_minamo", ExtraSkillMotions.SHISHI_SONSON);
		MOTIONS.put("tanjiro_mizuguruma", ExtraSkillMotions.HINOKAMI_ENBU);
		MOTIONS.put("tanjiro_uchishio", ExtraSkillMotions.SEISEI_RUTEN);
		MOTIONS.put("tanjiro_hekira", ExtraSkillMotions.HINOKAMI_ENBU);
		MOTIONS.put("tanjiro_shakkotsu", ExtraSkillMotions.HINOKAMI_ENBU);

		MOTIONS.put("zenitsu_rokuren", ExtraSkillMotions.HEKIREKI_ISSEN);
		MOTIONS.put("zenitsu_hachiren", ExtraSkillMotions.HEKIREKI_ISSEN);
		MOTIONS.put("zenitsu_shinsoku", ExtraSkillMotions.HEKIREKI_ISSEN);
		MOTIONS.put("zenitsu_honoikazuchi", ExtraSkillMotions.HEKIREKI_ISSEN);
		MOTIONS.put("zenitsu_ikaku", new GearSecondMotion());

		MOTIONS.put("gojo_ao", ExtraSkillMotions2.GOJO_PALM);
		MOTIONS.put("gojo_aka", ExtraSkillMotions2.GOJO_PALM);
		MOTIONS.put("gojo_infinity", ExtraSkillMotions.MURYOKUSHO);
		MOTIONS.put("gojo_murasaki_max", ExtraSkillMotions.MURASAKI);
		MOTIONS.put("gojo_kokusen", ExtraSkillMotions.KOKUSEN);

		MOTIONS.put("itadori_keiteiken", ExtraSkillMotions.KOKUSEN);
		MOTIONS.put("itadori_ren_kokusen", ExtraSkillMotions.KOKUSEN);
		MOTIONS.put("itadori_kai", ExtraSkillMotions.MURASAKI);
		MOTIONS.put("itadori_senketsu", ExtraSkillMotions2.SENKETSU);
		MOTIONS.put("itadori_jump", new GearSecondMotion());

		MOTIONS.put("sukuna_kai", ExtraSkillMotions.HACHI_FUGA);
		MOTIONS.put("sukuna_kumo", ExtraSkillMotions.HACHI_FUGA);
		MOTIONS.put("sukuna_fukuma", ExtraSkillMotions2.FUKUMA);
		MOTIONS.put("sukuna_sekai", ExtraSkillMotions.SHISHI_SONSON);
		MOTIONS.put("sukuna_hanten", ExtraSkillMotions.MURYOKUSHO);
	}

	public static void startMotion(UUID playerUuid, String skillId, int durationTicks) {
		SkillMotion motion = MOTIONS.get(skillId);
		if (motion != null) {
			ACTIVE.put(playerUuid, new ActiveMotion(motion, durationTicks));
		}
	}

	public static ActiveMotion getActive(UUID playerUuid) {
		return ACTIVE.get(playerUuid);
	}

	public static void tick() {
		if (ACTIVE.isEmpty()) {
			return;
		}
		Iterator<Map.Entry<UUID, ActiveMotion>> it = ACTIVE.entrySet().iterator();
		while (it.hasNext()) {
			ActiveMotion am = it.next().getValue();
			am.elapsedTicks++;
			if (am.elapsedTicks >= am.totalTicks) {
				it.remove();
			}
		}
	}
}
