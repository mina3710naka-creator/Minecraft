package com.skillmod.skill;

/**
 * 技を持つキャラクターの定義。
 */
public record SkillCharacter(String id, String displayName, String title, int themeColor) {

	public static final SkillCharacter LUFFY = new SkillCharacter(
			"luffy",
			"モンキー・D・ルフィ",
			"麦わらの海賊",
			0xFFE53935
	);
}
