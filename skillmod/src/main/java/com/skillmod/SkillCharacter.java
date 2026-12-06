package com.skillmod;

/**
 * 謚繧呈戟縺､繧ｭ繝｣繝ｩ繧ｯ繧ｿ繝ｼ縺ｮ螳夂ｾｩ縲・ */
public record SkillCharacter(String id, String displayName, String title, int themeColor) {

	public static final SkillCharacter LUFFY = new SkillCharacter(
			"luffy",
			"繝｢繝ｳ繧ｭ繝ｼ繝ｻD繝ｻ繝ｫ繝輔ぅ",
			"鮗ｦ繧上ｉ縺ｮ豬ｷ雉・,
			0xFFE53935
	);
}
