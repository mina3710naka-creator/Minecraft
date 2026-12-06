package com.skillmod.skill;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.skillmod.network.SkillNet;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * プレイヤーごとの技の解放・選択・発動を管理するクラス。
 */
public final class SkillDataManager {

	public static final class PlayerState {
		public final Set<String> unlockedSkills = new HashSet<>();
		public String selectedSkill = "";
		public long cooldownEndTick = 0;
	}

	private static final Map<UUID, PlayerState> STATES = new HashMap<>();

	public static PlayerState get(UUID uuid) {
		return STATES.computeIfAbsent(uuid, k -> new PlayerState());
	}

	public static boolean isUnlocked(ServerPlayer player, String skillId) {
		return get(player.getUUID()).unlockedSkills.contains(skillId);
	}

	public static String getSelectedSkill(ServerPlayer player) {
		return get(player.getUUID()).selectedSkill;
	}

	/**
	 * 材料を払って（クリエイティブは無料）技を登録し、自動で選択する。
	 */
	public static boolean tryUnlockSkill(ServerPlayer player, String skillId) {
		SkillDefinition skill = SkillRegistry.getSkill(skillId);
		if (skill == null) {
			return false;
		}
		PlayerState state = get(player.getUUID());
		if (state.unlockedSkills.contains(skillId)) {
			state.selectedSkill = skillId;
			SkillNet.syncToPlayer(player);
			return true;
		}

		if (!player.isCreative()) {
			if (!hasRequiredItems(player, skill)) {
				player.displayClientMessage(Component.literal("§c材料が足りません！"), true);
				return false;
			}
			consumeRequiredItems(player, skill);
		}

		state.unlockedSkills.add(skillId);
		state.selectedSkill = skillId;

		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.2F);
		player.displayClientMessage(Component.literal("§a技「" + skill.displayName() + "」を本に登録しました！"), true);
		SkillNet.syncToPlayer(player);
		return true;
	}

	/**
	 * 解放済みの技を選択する。
	 */
	public static boolean selectSkill(ServerPlayer player, String skillId) {
		PlayerState state = get(player.getUUID());
		if (!state.unlockedSkills.contains(skillId)) {
			return false;
		}
		SkillDefinition skill = SkillRegistry.getSkill(skillId);
		if (skill == null) {
			return false;
		}
		state.selectedSkill = skillId;
		player.displayClientMessage(Component.literal("§b技「" + skill.displayName() + "」を選択しました"), true);
		SkillNet.syncToPlayer(player);
		return true;
	}

	/**
	 * 選択中の技を発動する。
	 */
	public static boolean executeSelectedSkill(ServerPlayer player) {
		PlayerState state = get(player.getUUID());
		if (state.selectedSkill == null || state.selectedSkill.isEmpty()) {
			player.displayClientMessage(Component.literal("§e技が選択されていません。Shift+右クリックで本を開いてください。"), true);
			return false;
		}
		SkillDefinition skill = SkillRegistry.getSkill(state.selectedSkill);
		if (skill == null) {
			return false;
		}
		long gameTime = player.level().getGameTime();
		if (!player.isCreative() && gameTime < state.cooldownEndTick) {
			long remainSec = (state.cooldownEndTick - gameTime + 19) / 20;
			player.displayClientMessage(Component.literal("§cクールダウン中（あと " + remainSec + " 秒）"), true);
			return false;
		}

		state.cooldownEndTick = gameTime + skill.cooldownTicks();

		// 周囲のプレイヤー（本人含む）にモーション開始を通知
		SkillNet.broadcastMotion(player, skill.id(), skill.motionDurationTicks());

		// サーバー側で技の効果を実行
		skill.executor().execute(player);
		return true;
	}

	public static boolean hasRequiredItems(ServerPlayer player, SkillDefinition skill) {
		Inventory inv = player.getInventory();
		for (SkillCost cost : skill.costs()) {
			int total = 0;
			for (int i = 0; i < inv.getContainerSize(); i++) {
				ItemStack stack = inv.getItem(i);
				if (stack.is(cost.item())) {
					total += stack.getCount();
				}
			}
			if (total < cost.count()) {
				return false;
			}
		}
		return true;
	}

	private static void consumeRequiredItems(ServerPlayer player, SkillDefinition skill) {
		Inventory inv = player.getInventory();
		for (SkillCost cost : skill.costs()) {
			int remaining = cost.count();
			for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
				ItemStack stack = inv.getItem(i);
				if (stack.is(cost.item())) {
					int take = Math.min(remaining, stack.getCount());
					stack.shrink(take);
					remaining -= take;
				}
			}
		}
	}
}
