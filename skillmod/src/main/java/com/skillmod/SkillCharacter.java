package com.skillmod;

/**
 * 技を持つキャラクターの定義。
 */
public record SkillCharacter(String id, String displayName, String title, int themeColor, String anime) {

	public static final String ANIME_ONEPIECE = "onepiece";
	public static final String ANIME_DRAGONBALL = "dragonball";
	public static final String ANIME_KIMETSU = "kimetsu";
	public static final String ANIME_JUJUTSU = "jujutsu";

	public static final SkillCharacter LUFFY = new SkillCharacter(
			"luffy", "モンキー・D・ルフィ", "麦わらの海賊", 0xFFE53935, ANIME_ONEPIECE);

	public static final SkillCharacter ZORO = new SkillCharacter(
			"zoro", "ロロノア・ゾロ", "三刀流の剣豪", 0xFF2E7D32, ANIME_ONEPIECE);

	public static final SkillCharacter SANJI = new SkillCharacter(
			"sanji", "サンジ", "黒足の料理人", 0xFFFBC02D, ANIME_ONEPIECE);

	public static final SkillCharacter GOKU = new SkillCharacter(
			"goku", "孫悟空", "地球育ちのサイヤ人", 0xFFFB8C00, ANIME_DRAGONBALL);

	public static final SkillCharacter TANJIRO = new SkillCharacter(
			"tanjiro", "竈門炭治郎", "鬼殺隊士", 0xFF2E7D32, ANIME_KIMETSU);

	public static final SkillCharacter ZENITSU = new SkillCharacter(
			"zenitsu", "我妻善逸", "雷の呼吸の使い手", 0xFFFDD835, ANIME_KIMETSU);

	public static final SkillCharacter GOJO = new SkillCharacter(
			"gojo", "五条悟", "現代最強の呪術師", 0xFF1E88E5, ANIME_JUJUTSU);

	public static final SkillCharacter ITADORI = new SkillCharacter(
			"itadori", "虎杖悠仁", "呪術高専一年", 0xFFD81B60, ANIME_JUJUTSU);

	public static final SkillCharacter SUKUNA = new SkillCharacter(
			"sukuna", "両面宿儺", "呪いの王", 0xFF8E24AA, ANIME_JUJUTSU);
}
