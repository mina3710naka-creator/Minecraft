package com.skillmod.client;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/**
 * クライアント側で同期された技の登録状態（全本共通）・セット状態（本ごと）を保持する。
 */
public final class ClientSkillState {

	public static final Set<String> UNLOCKED_SKILLS = new HashSet<>();
	public static final Set<String> EQUIPPED_SKILLS = new HashSet<>();
	public static String SELECTED_SKILL = "";
	public static long COOLDOWN_END_TICK = 0;
	public static long GEAR2_END_TICK = 0;
	public static long DIABLE_END_TICK = 0;

	public static void updateFromTag(CompoundTag tag) {
		UNLOCKED_SKILLS.clear();
		if (tag.contains("unlocked")) {
			ListTag list = tag.getListOrEmpty("unlocked");
			for (int i = 0; i < list.size(); i++) {
				UNLOCKED_SKILLS.add(list.getStringOr(i, ""));
			}
		}
		EQUIPPED_SKILLS.clear();
		if (tag.contains("equipped")) {
			ListTag list = tag.getListOrEmpty("equipped");
			for (int i = 0; i < list.size(); i++) {
				EQUIPPED_SKILLS.add(list.getStringOr(i, ""));
			}
		}
		SELECTED_SKILL = tag.getStringOr("selected", "");
		COOLDOWN_END_TICK = tag.getLongOr("cdEnd", 0L);
		GEAR2_END_TICK = tag.getLongOr("gear2End", 0L);
		DIABLE_END_TICK = tag.getLongOr("diableEnd", 0L);
	}

	public static boolean isUnlocked(String skillId) {
		return UNLOCKED_SKILLS.contains(skillId);
	}

	public static boolean isEquipped(String skillId) {
		return EQUIPPED_SKILLS.contains(skillId);
	}

	public static boolean isSelected(String skillId) {
		return skillId != null && skillId.equals(SELECTED_SKILL);
	}
}
