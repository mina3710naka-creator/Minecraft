package com.skillmod.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;

/**
 * ルフィ「ギア2（セカンド）」発動時の踏ん張りポーズ。
 */
public final class GearSecondMotion implements SkillMotion {

	@Override
	public void applyThirdPerson(HumanoidModel<?> model, HumanoidRenderState state, float elapsed, int total) {
		float intensity = elapsed < 8.0F
				? Mth.clamp(elapsed / 4.0F, 0.0F, 1.0F)
				: 1.0F - Mth.clamp((elapsed - 8.0F) / 8.0F, 0.0F, 1.0F);

		model.body.xRot = 0.45F * intensity;
		model.head.xRot = -0.35F * intensity;

		// 右手を地面につくように下へ伸ばす
		model.rightArm.xRot = -0.55F * intensity;
		model.rightArm.zRot = 0.25F * intensity;

		// 左手は後ろへ引く
		model.leftArm.xRot = 0.65F * intensity;
		model.leftArm.zRot = -0.3F * intensity;

		model.rightLeg.xRot = 0.45F * intensity;
		model.leftLeg.xRot = -0.45F * intensity;
	}
}
