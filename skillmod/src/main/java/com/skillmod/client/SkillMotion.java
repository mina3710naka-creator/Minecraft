package com.skillmod.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.HumanoidArm;

/**
 * 謚縺斐→縺ｮ蟆ら畑繝｢繝ｼ繧ｷ繝ｧ繝ｳ・井ｸ我ｺｺ遘ｰ縺ｮ蜈ｨ霄ｫ・倶ｼｸ邵ｮ縲√♀繧医・荳莠ｺ遘ｰ縺ｮ謇具ｼ峨ｒ螳夂ｾｩ縺吶ｋ繧､繝ｳ繧ｿ繝ｼ繝輔ぉ繝ｼ繧ｹ縲・ */
public interface SkillMotion {

	/**
	 * 荳我ｺｺ遘ｰ隕也せ・医せ繝・ぅ繝ｼ繝悶・菴灘・菴難ｼ峨・繝｢繝ｼ繧ｷ繝ｧ繝ｳ繧帝←逕ｨ縺吶ｋ縲・	 *
	 * @param model   繝励Ξ繧､繝､繝ｼ繝｢繝・Ν
	 * @param state   繝ｬ繝ｳ繝繝ｼ繧ｹ繝・・繝・	 * @param elapsed 邨碁℃tick・亥ｰ乗焚蜷ｫ繧・・	 * @param total   繝｢繝ｼ繧ｷ繝ｧ繝ｳ蜈ｨ菴薙・tick謨ｰ
	 */
	void applyThirdPerson(HumanoidModel<?> model, HumanoidRenderState state, float elapsed, int total);

	/**
	 * 荳莠ｺ遘ｰ隕也せ縺ｮ閻輔Δ繝ｼ繧ｷ繝ｧ繝ｳ繧帝←逕ｨ縺吶ｋ縲・	 *
	 * @return true 繧定ｿ斐☆縺ｨ繝舌ル繝ｩ縺ｮ閻墓険繧翫ｒ繧ｭ繝｣繝ｳ繧ｻ繝ｫ縺吶ｋ
	 */
	default boolean applyFirstPerson(PoseStack poseStack, int invert, HumanoidArm arm, float elapsed, int total) {
		return false;
	}
}
