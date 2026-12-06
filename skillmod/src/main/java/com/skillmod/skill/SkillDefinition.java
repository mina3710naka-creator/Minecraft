package com.skillmod.skill;

import java.util.List;

import net.minecraft.server.level.ServerPlayer;

/**
 * 技の定義。キャラ・材料・クールダウン・モーション時間・発動処理を持つ。
 */
public record SkillDefinition(
		String id,
		String displayName,
		String description,
		SkillCharacter character,
		List<SkillCost> costs,
		int cooldownTicks,
		int motionDurationTicks,
		SkillExecutor executor
) {
	@FunctionalInterface
	public interface SkillExecutor {
		void execute(ServerPlayer player);
	}
}
