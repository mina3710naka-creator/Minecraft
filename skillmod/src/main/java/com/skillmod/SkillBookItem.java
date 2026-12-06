package com.skillmod;

import com.skillmod.SkillNet;
import com.skillmod.SkillDataManager;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * 繧ｭ繝｣繝ｩ縺ｮ謚繧堤匳骭ｲ繝ｻ驕ｸ謚槭・逋ｺ蜍輔〒縺阪ｋ縲梧橿縺ｮ譖ｸ縲阪・ * 騾壼ｸｸ蜿ｳ繧ｯ繝ｪ繝・け・夐∈謚樔ｸｭ縺ｮ謚繧堤匱蜍包ｼ域悴驕ｸ謚槭↑繧画悽繧帝幕縺擾ｼ・ * Shift + 蜿ｳ繧ｯ繝ｪ繝・け・壽悽繧帝幕縺・ */
public class SkillBookItem extends Item {

	public SkillBookItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
			var stack = player.getItemInHand(hand);
			String selected = SkillBookData.getSelected(stack);
			if (player.isShiftKeyDown() || selected == null || selected.isEmpty()) {
				SkillNet.sendOpenBook(serverPlayer);
			} else {
				SkillDataManager.executeSelectedSkill(serverPlayer, stack);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
