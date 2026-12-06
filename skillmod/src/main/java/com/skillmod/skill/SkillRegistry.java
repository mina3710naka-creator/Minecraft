package com.skillmod.skill;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.skillmod.skill.impl.LuffySkills;

/**
 * 全キャラクターと技の登録・検索を行うレジストリ。
 */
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
