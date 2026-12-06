package com.skillmod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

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
		public long gearSecondEndTick = 0;
	}

	private static final Map<UUID, PlayerState> STATES = new HashMap<>();

	public static PlayerState get(UUID uuid) {
		return STATES.computeIfAbsent(uuid, k -> new PlayerState());
	}

	public static boolean isGearSecond(ServerPlayer player) {
		return player.level().getGameTime() < get(player.getUUID()).gearSecondEndTick;
	}

	public static void activateGearSecond(ServerPlayer player, int durationTicks) {
		get(player.getUUID()).gearSecondEndTick = player.level().getGameTime() + durationTicks;
	}

	public static boolean isUnlocked(ServerPlayer player, String skillId) {
		return get(player.getUUID()).unlockedSkills.contains(skillId);
	}

	public static String getSelectedSkill(ServerPlayer player) {
		return get(player.getUUID()).selectedSkill;
	}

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
				player.sendSystemMessage(Component.literal("§c材料が足りません！"));
				return false;
			}
			consumeRequiredItems(player, skill);
		}

		state.unlockedSkills.add(skillId);
		state.selectedSkill = skillId;

		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.2F);
		player.sendSystemMessage(Component.literal("§a技「" + skill.displayName() + "」を本に登録しました！"));
		SkillNet.syncToPlayer(player);
		return true;
	}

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
		player.sendSystemMessage(Component.literal("§b技「" + skill.displayName() + "」を選択しました"));
		SkillNet.syncToPlayer(player);
		return true;
	}

	public static boolean executeSelectedSkill(ServerPlayer player) {
		PlayerState state = get(player.getUUID());
		if (state.selectedSkill == null || state.selectedSkill.isEmpty()) {
			player.sendSystemMessage(Component.literal("§e技が選択されていません。Shift+右クリックで本を開いてください。"));
			return false;
		}
		SkillDefinition skill = SkillRegistry.getSkill(state.selectedSkill);
		if (skill == null) {
			return false;
		}
		long gameTime = player.level().getGameTime();
		if (!player.isCreative() && gameTime < state.cooldownEndTick) {
			long remainSec = (state.cooldownEndTick - gameTime + 19) / 20;
			player.sendSystemMessage(Component.literal("§cクールダウン中（あと " + remainSec + " 秒）"));
			return false;
		}

		boolean isJetPistol = skill.id().equals(LuffySkills.GOMU_PISTOL_ID) && isGearSecond(player);
		int cd = isJetPistol ? skill.cooldownTicks() / 2 : skill.cooldownTicks();
		String motionId = isJetPistol ? LuffySkills.JET_PISTOL_MOTION_ID : skill.id();
		int motionDuration = isJetPistol ? 12 : skill.motionDurationTicks();

		state.cooldownEndTick = gameTime + cd;
		SkillNet.broadcastMotion(player, motionId, motionDuration);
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
