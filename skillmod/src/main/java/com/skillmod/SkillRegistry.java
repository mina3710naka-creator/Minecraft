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
		registerSkill(LuffySkills.GOMU_GOMU_NO_PISTOL);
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
