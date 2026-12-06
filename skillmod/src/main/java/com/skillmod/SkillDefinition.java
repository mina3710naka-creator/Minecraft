package com.skillmod;

import java.util.List;

import net.minecraft.server.level.ServerPlayer;

/**
 * 謚縺ｮ螳夂ｾｩ縲ゅく繝｣繝ｩ繝ｻ譚先侭繝ｻ繧ｯ繝ｼ繝ｫ繝繧ｦ繝ｳ繝ｻ繝｢繝ｼ繧ｷ繝ｧ繝ｳ譎る俣繝ｻ逋ｺ蜍募・逅・ｒ謖√▽縲・ */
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
