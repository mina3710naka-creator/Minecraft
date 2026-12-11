package com.skillmod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * キャラの技を登録・セット・発動できる「技の書」。
 * 左クリック：選択中の技を発動
 * 右クリック：技メニューを開く
 */
public class SkillBookItem extends Item {

	private final String animeFilter;
	private final String characterFilter;

	public SkillBookItem(Properties properties, String animeFilter, String characterFilter) {
		super(properties);
		this.animeFilter = animeFilter;
		this.characterFilter = characterFilter;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
			SkillNet.sendOpenBook(serverPlayer,
					animeFilter == null ? "" : animeFilter,
					characterFilter == null ? "" : characterFilter);
		}
		return InteractionResult.SUCCESS;
	}
}
