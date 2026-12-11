package com.skillmod;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.skillmod.LuffySkills;

/**
 * 蜈ｨ繧ｭ繝｣繝ｩ繧ｯ繧ｿ繝ｼ縺ｨ謚縺ｮ逋ｻ骭ｲ繝ｻ讀懃ｴ｢繧定｡後≧繝ｬ繧ｸ繧ｹ繝医Μ縲・ */
public final class SkillRegistry {

	private static final Map<String, SkillCharacter> CHARACTERS = new LinkedHashMap<>();
	private static final Map<String, SkillDefinition> SKILLS = new LinkedHashMap<>();

	public static void init() {
		registerCharacter(SkillCharacter.LUFFY);
		registerCharacter(SkillCharacter.ZORO);
		registerCharacter(SkillCharacter.SANJI);
		registerCharacter(SkillCharacter.GOKU);
		registerCharacter(SkillCharacter.TANJIRO);
		registerCharacter(SkillCharacter.ZENITSU);
		registerCharacter(SkillCharacter.GOJO);
		registerCharacter(SkillCharacter.ITADORI);
		registerCharacter(SkillCharacter.SUKUNA);

		registerSkill(LuffySkills.GOMU_GOMU_NO_PISTOL);
		registerSkill(LuffySkills.GOMU_GOMU_NO_BAZOOKA);
		registerSkill(LuffySkills.GOMU_GOMU_NO_ROCKET);
		registerSkill(LuffySkills.GOMU_GOMU_NO_BALLOON);
		registerSkill(LuffySkills.GEAR_SECOND);

		registerSkill(OnePieceExtrasSkills.ONI_GIRI);
		registerSkill(OnePieceExtrasSkills.SANZEN_SEKAI);
		registerSkill(OnePieceExtrasSkills.SHISHI_SONSON);
		registerSkill(OnePieceExtrasSkills.DIABLE_JAMBE);
		registerSkill(OnePieceExtrasSkills.CONCASSE);

		registerSkill(GokuSkills.KAMEHAMEHA);

		registerSkill(DemonSlayerSkills.HINOKAMI_ENBU);
		registerSkill(DemonSlayerSkills.MIZU_SEISEI_RUTEN);
		registerSkill(DemonSlayerSkills.MIZU_TAKITSUBO);
		registerSkill(DemonSlayerSkills.HEKIREKI_ISSEN);

		registerSkill(JujutsuSkills.MURYOKUSHO);
		registerSkill(JujutsuSkills.MURASAKI);
		registerSkill(JujutsuSkills.KOKUSEN);
		registerSkill(JujutsuSkills.HACHI_FUGA);

		ExtraCharacterSkills.registerAll();
	}

	public static void registerCharacter(SkillCharacter character) {
		CHARACTERS.put(character.id(), character);
	}

	public static void registerSkill(SkillDefinition skill) {
		SKILLS.put(skill.id(), skill);
	}

	public static Collection<SkillCharacter> getCharacters() {
		return CHARACTERS.values();
	}

	public static SkillDefinition getSkill(String id) {
		return id == null ? null : SKILLS.get(id);
	}

	public static List<SkillDefinition> getSkillsForCharacter(String characterId) {
		List<SkillDefinition> list = new ArrayList<>();
		for (SkillDefinition skill : SKILLS.values()) {
			if (skill.character().id().equals(characterId)) {
				list.add(skill);
			}
		}
		return list;
	}
}
