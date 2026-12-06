package com.skillmod;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 謚縺ｮ逋ｻ骭ｲ縺ｫ蠢・ｦ√↑譚先侭繧｢繧､繝・Β縺ｨ蛟区焚縲・ */
public record SkillCost(Item item, int count) {

	public ItemStack toStack() {
		return new ItemStack(item, count);
	}
}
