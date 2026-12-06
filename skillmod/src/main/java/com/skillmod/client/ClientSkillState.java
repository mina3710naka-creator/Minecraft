package com.skillmod.client;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/**
 * クライアント側で同期された技の解放状態・選択状態を保持する。
 */
public final class ClientSkillState {

	public static final Set<String> UNLOCKED_SKILLS = new HashSet<>();
	public static String SELECTED_SKILL = "";

	public static void updateFromTag(CompoundTag tag) {
		UNLOCKED_SKILLS.clear();
		if (tag.contains("unlocked")) {
			ListTag list = tag.getListOrEmpty("unlocked");
			for (int i = 0; i < list.size(); i++) {
				UNLOCKED_SKILLS.add(list.getStringOr(i, ""));
			}
		}
		SELECTED_SKILL = tag.getStringOr("selected", "");
	}

	public static boolean isUnlocked(String skillId) {
		return UNLOCKED_SKILLS.contains(skillId);
	}

	public static boolean isSelected(String skillId) {
		return skillId != null && skillId.equals(SELECTED_SKILL);
	}
}
