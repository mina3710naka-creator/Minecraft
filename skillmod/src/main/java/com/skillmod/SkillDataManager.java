package com.skillmod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.skillmod.SkillNet;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * 繝励Ξ繧､繝､繝ｼ縺斐→縺ｮ謚縺ｮ隗｣謾ｾ繝ｻ驕ｸ謚槭・逋ｺ蜍輔ｒ邂｡逅・☆繧九け繝ｩ繧ｹ縲・ */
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
	 * 譚先侭繧呈鴛縺｣縺ｦ・医け繝ｪ繧ｨ繧､繝・ぅ繝悶・辟｡譁呻ｼ画橿繧堤匳骭ｲ縺励∬・蜍輔〒驕ｸ謚槭☆繧九・	 */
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
				player.sendSystemMessage(Component.literal("ﾂｧc譚先侭縺瑚ｶｳ繧翫∪縺帙ｓ・・));
				return false;
			}
			consumeRequiredItems(player, skill);
		}

		state.unlockedSkills.add(skillId);
		state.selectedSkill = skillId;

		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.2F);
		player.sendSystemMessage(Component.literal("ﾂｧa謚縲・ + skill.displayName() + "縲阪ｒ譛ｬ縺ｫ逋ｻ骭ｲ縺励∪縺励◆・・));
		SkillNet.syncToPlayer(player);
		return true;
	}

	/**
	 * 隗｣謾ｾ貂医∩縺ｮ謚繧帝∈謚槭☆繧九・	 */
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
		player.sendSystemMessage(Component.literal("ﾂｧb謚縲・ + skill.displayName() + "縲阪ｒ驕ｸ謚槭＠縺ｾ縺励◆"));
		SkillNet.syncToPlayer(player);
		return true;
	}

	/**
	 * 驕ｸ謚樔ｸｭ縺ｮ謚繧堤匱蜍輔☆繧九・	 */
	public static boolean executeSelectedSkill(ServerPlayer player) {
		PlayerState state = get(player.getUUID());
		if (state.selectedSkill == null || state.selectedSkill.isEmpty()) {
			player.sendSystemMessage(Component.literal("ﾂｧe謚縺碁∈謚槭＆繧後※縺・∪縺帙ｓ縲４hift+蜿ｳ繧ｯ繝ｪ繝・け縺ｧ譛ｬ繧帝幕縺・※縺上□縺輔＞縲・));
			return false;
		}
		SkillDefinition skill = SkillRegistry.getSkill(state.selectedSkill);
		if (skill == null) {
			return false;
		}
		long gameTime = player.level().getGameTime();
		if (!player.isCreative() && gameTime < state.cooldownEndTick) {
			long remainSec = (state.cooldownEndTick - gameTime + 19) / 20;
			player.sendSystemMessage(Component.literal("ﾂｧc繧ｯ繝ｼ繝ｫ繝繧ｦ繝ｳ荳ｭ・医≠縺ｨ " + remainSec + " 遘抵ｼ・));
			return false;
		}

		state.cooldownEndTick = gameTime + skill.cooldownTicks();

		// 蜻ｨ蝗ｲ縺ｮ繝励Ξ繧､繝､繝ｼ・域悽莠ｺ蜷ｫ繧・峨↓繝｢繝ｼ繧ｷ繝ｧ繝ｳ髢句ｧ九ｒ騾夂衍
		SkillNet.broadcastMotion(player, skill.id(), skill.motionDurationTicks());

		// 繧ｵ繝ｼ繝舌・蛛ｴ縺ｧ謚縺ｮ蜉ｹ譫懊ｒ螳溯｡・		skill.executor().execute(player);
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
