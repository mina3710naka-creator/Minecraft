package com.skillmod.skill;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 技の登録に必要な材料アイテムと個数。
 */
public record SkillCost(Item item, int count) {

	public ItemStack toStack() {
		return new ItemStack(item, count);
	}
}
