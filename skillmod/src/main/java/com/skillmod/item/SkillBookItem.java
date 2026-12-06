package com.skillmod.item;

import com.skillmod.network.SkillNet;
import com.skillmod.skill.SkillDataManager;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * キャラの技を登録・選択・発動できる「技の書」。
 * 通常右クリック：選択中の技を発動（未選択なら本を開く）
 * Shift + 右クリック：本を開く
 */
public class SkillBookItem extends Item {

	public SkillBookItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
			String selected = SkillDataManager.getSelectedSkill(serverPlayer);
			if (player.isShiftKeyDown() || selected == null || selected.isEmpty()) {
				SkillNet.sendOpenBook(serverPlayer);
			} else {
				SkillDataManager.executeSelectedSkill(serverPlayer);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
