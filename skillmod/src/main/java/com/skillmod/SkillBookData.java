package com.skillmod;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * 「技の書」ItemStack ごとに技の登録リスト（最大6つ）と選択中の技を保存・読み出しするヘルパー。
 */
public final class SkillBookData {

	public static final int MAX_SKILLS = 6;
	private static final String KEY_UNLOCKED = "skillmod_unlocked";
	private static final String KEY_SELECTED = "skillmod_selected";

	public static ItemStack findHeldBook(Player player) {
		ItemStack main = player.getItemInHand(InteractionHand.MAIN_HAND);
		if (main.getItem() instanceof SkillBookItem) {
			return main;
		}
		ItemStack off = player.getItemInHand(InteractionHand.OFF_HAND);
		if (off.getItem() instanceof SkillBookItem) {
			return off;
		}
		return ItemStack.EMPTY;
	}

	public static List<String> getUnlocked(ItemStack stack) {
		List<String> result = new ArrayList<>();
		if (stack.isEmpty()) {
			return result;
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) {
			return result;
		}
		CompoundTag tag = data.copyTag();
		if (tag.contains(KEY_UNLOCKED)) {
			ListTag list = tag.getListOrEmpty(KEY_UNLOCKED);
			for (int i = 0; i < list.size(); i++) {
				String id = list.getStringOr(i, "");
				if (!id.isEmpty()) {
					result.add(id);
				}
			}
		}
		return result;
	}

	public static String getSelected(ItemStack stack) {
		if (stack.isEmpty()) {
			return "";
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) {
			return "";
		}
		return data.copyTag().getStringOr(KEY_SELECTED, "");
	}

	public static void save(ItemStack stack, List<String> unlocked, String selected) {
		if (stack.isEmpty()) {
			return;
		}
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
			ListTag list = new ListTag();
			for (String id : unlocked) {
				list.add(StringTag.valueOf(id));
			}
			tag.put(KEY_UNLOCKED, list);
			tag.putString(KEY_SELECTED, selected == null ? "" : selected);
		});
	}

	public static CompoundTag toSyncTag(ServerPlayer player) {
		ItemStack book = findHeldBook(player);
		var state = SkillDataManager.get(player.getUUID());
		CompoundTag tag = new CompoundTag();

		ListTag unlockedList = new ListTag();
		for (String id : state.unlockedSkills) {
			unlockedList.add(StringTag.valueOf(id));
		}
		tag.put("unlocked", unlockedList);

		ListTag equippedList = new ListTag();
		for (String id : getUnlocked(book)) {
			equippedList.add(StringTag.valueOf(id));
		}
		tag.put("equipped", equippedList);
		tag.putString("selected", getSelected(book));
		tag.putLong("cdEnd", state.cooldownEndTick);
		tag.putLong("gear2End", state.gearSecondEndTick);
		tag.putLong("diableEnd", state.diableJambeEndTick);
		return tag;
	}
}
