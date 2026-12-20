package com.skillmod;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * 本ごとの技の登録・選択・ホイール切り替え・発動を管理するクラス。
 */
public final class SkillDataManager {

	public static final class PlayerState {
		public final java.util.Set<String> unlockedSkills = new java.util.HashSet<>();
		public long cooldownEndTick = 0;
		public long gearSecondEndTick = 0;
		public long diableJambeEndTick = 0;
	}

	private static final Map<UUID, PlayerState> STATES = new HashMap<>();
	private static File saveFile;

	public static void load(net.minecraft.server.MinecraftServer server) {
		STATES.clear();
		saveFile = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("skillmod_data.dat").toFile();
		if (!saveFile.exists()) return;
		try {
			CompoundTag root = NbtIo.readCompressed(saveFile.toPath(), NbtAccounter.unlimitedHeap());
			for (String key : root.keySet()) {
				try {
					UUID uuid = UUID.fromString(key);
					PlayerState st = get(uuid);
					ListTag list = root.getListOrEmpty(key);
					for (int i = 0; i < list.size(); i++) {
						String id = list.getStringOr(i, "");
						if (!id.isEmpty()) st.unlockedSkills.add(id);
					}
				} catch (Exception ignored) {}
			}
		} catch (Exception ignored) {}
	}

	public static void saveAll() {
		if (saveFile == null) return;
		try {
			CompoundTag root = new CompoundTag();
			for (var entry : STATES.entrySet()) {
				ListTag list = new ListTag();
				for (String id : entry.getValue().unlockedSkills) {
					list.add(StringTag.valueOf(id));
				}
				root.put(entry.getKey().toString(), list);
			}
			NbtIo.writeCompressed(root, saveFile.toPath());
		} catch (Exception ignored) {}
	}

	public static PlayerState get(UUID uuid) {
		return STATES.computeIfAbsent(uuid, k -> new PlayerState());
	}

	public static boolean isGearSecond(ServerPlayer player) {
		return player.level().getGameTime() < get(player.getUUID()).gearSecondEndTick;
	}

	public static void activateGearSecond(ServerPlayer player, int durationTicks) {
		get(player.getUUID()).gearSecondEndTick = player.level().getGameTime() + durationTicks;
	}

	public static boolean isDiableJambe(ServerPlayer player) {
		return player.level().getGameTime() < get(player.getUUID()).diableJambeEndTick;
	}

	public static void activateDiableJambe(ServerPlayer player, int durationTicks) {
		get(player.getUUID()).diableJambeEndTick = player.level().getGameTime() + durationTicks;
	}

	public static boolean tryUnlockSkill(ServerPlayer player, String skillId) {
		SkillDefinition skill = SkillRegistry.getSkill(skillId);
		if (skill == null) {
			return false;
		}
		PlayerState state = get(player.getUUID());
		if (state.unlockedSkills.contains(skillId)) {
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
		saveAll();
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.2F);
		player.sendSystemMessage(Component.literal("§a技「" + skill.displayName() + "」を登録しました！（全本共通）"));
		SkillNet.syncToPlayer(player);
		return true;
	}

	public static boolean selectSkill(ServerPlayer player, String skillId) {
		ItemStack book = SkillBookData.findHeldBook(player);
		if (book.isEmpty()) {
			return false;
		}
		PlayerState state = get(player.getUUID());
		if (!state.unlockedSkills.contains(skillId)) {
			return false;
		}
		SkillDefinition skill = SkillRegistry.getSkill(skillId);
		if (skill == null) {
			return false;
		}

		List<String> equipped = SkillBookData.getUnlocked(book);
		String selected = SkillBookData.getSelected(book);

		if (equipped.contains(skillId)) {
			// セット解除
			equipped.remove(skillId);
			String nextSelected = skillId.equals(selected) ? (equipped.isEmpty() ? "" : equipped.get(0)) : selected;
			SkillBookData.save(book, equipped, nextSelected);
			player.sendSystemMessage(Component.literal("§7技「" + skill.displayName() + "」をこの本から外しました（" + equipped.size() + "/" + SkillBookData.MAX_SKILLS + "）"));
		} else {
			if (equipped.size() >= SkillBookData.MAX_SKILLS) {
				player.sendSystemMessage(Component.literal("§cこの本には最大 " + SkillBookData.MAX_SKILLS + " つまでしかセットできません！"));
				return false;
			}
			equipped.add(skillId);
			SkillBookData.save(book, equipped, skillId);
			player.sendSystemMessage(Component.literal("§b技「" + skill.displayName() + "」をこの本にセットしました（" + equipped.size() + "/" + SkillBookData.MAX_SKILLS + "）"));
		}
		SkillNet.syncToPlayer(player);
		return true;
	}

	public static void cycleSkill(ServerPlayer player, int direction) {
		ItemStack book = SkillBookData.findHeldBook(player);
		if (book.isEmpty()) {
			return;
		}
		List<String> unlocked = SkillBookData.getUnlocked(book);
		if (unlocked.isEmpty()) {
			return;
		}
		String current = SkillBookData.getSelected(book);
		int idx = unlocked.indexOf(current);
		if (idx < 0) {
			idx = 0;
		} else {
			int step = direction > 0 ? -1 : 1;
			idx = (idx + step + unlocked.size()) % unlocked.size();
		}
		String nextId = unlocked.get(idx);
		SkillBookData.save(book, unlocked, nextId);
		SkillDefinition skill = SkillRegistry.getSkill(nextId);
		if (skill != null) {
			player.sendSystemMessage(Component.literal("§b選択中の技: §l" + skill.displayName() + " §7(" + (idx + 1) + "/" + unlocked.size() + ")"));
		}
		SkillNet.syncToPlayer(player);
	}

	public static boolean executeSelectedSkill(ServerPlayer player, ItemStack book) {
		String selected = SkillBookData.getSelected(book);
		if (selected == null || selected.isEmpty()) {
			player.sendSystemMessage(Component.literal("§e技が選択されていません。Shift+右クリックで本を開いてください。"));
			return false;
		}
		SkillDefinition skill = SkillRegistry.getSkill(selected);
		if (skill == null) {
			return false;
		}
		PlayerState state = get(player.getUUID());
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
		SkillNet.syncToPlayer(player);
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
