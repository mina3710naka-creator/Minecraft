package com.skillmod.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * 孫悟空「かめはめ波」専用モーション。
 */
public final class KamehamehaMotion implements SkillMotion {

	@Override
	public void applyThirdPerson(HumanoidModel<?> model, HumanoidRenderState state, float elapsed, int total) {
		if (elapsed < 18.0F) {
			// 溜めポーズ: 腰を落とし、両腕を右腰の後ろに引く
			float t = Mth.clamp(elapsed / 6.0F, 0.0F, 1.0F);
			model.body.xRot = 0.45F * t;
			model.body.yRot = -0.95F * t;

			model.rightArm.xRot = 0.9F * t;
			model.rightArm.yRot = -0.85F * t;
			model.rightArm.zRot = 0.45F * t;

			model.leftArm.xRot = 0.45F * t;
			model.leftArm.yRot = -0.85F * t;
			model.leftArm.zRot = -0.2F * t;

			model.rightLeg.xRot = -0.35F * t;
			model.leftLeg.xRot = 0.35F * t;
		} else if (elapsed < 30.0F) {
			// 発射ポーズ: 両腕を真前に突き出す！
			float t = Mth.clamp((elapsed - 18.0F) / 3.0F, 0.0F, 1.0F);
			float shake = (float) Math.sin(elapsed * 3.0F) * 0.06F;
			model.body.xRot = 0.35F + shake;
			model.body.yRot = 0.0F;

			model.rightArm.xRot = -1.57F * t;
			model.rightArm.yRot = 0.12F * t;
			model.rightArm.zRot = 0.0F;

			model.leftArm.xRot = -1.57F * t;
			model.leftArm.yRot = -0.12F * t;
			model.leftArm.zRot = 0.0F;

			model.rightLeg.xRot = 0.3F;
			model.leftLeg.xRot = -0.3F;
		} else {
			// 戻り
			float remain = 1.0F - Mth.clamp((elapsed - 30.0F) / 6.0F, 0.0F, 1.0F);
			model.body.xRot = 0.15F * remain;
			model.rightArm.xRot = -1.57F * remain;
			model.leftArm.xRot = -1.57F * remain;
			model.rightLeg.xRot = 0.3F * remain;
			model.leftLeg.xRot = -0.3F * remain;
		}
	}

	@Override
	public boolean applyFirstPerson(PoseStack poseStack, int invert, HumanoidArm arm, float elapsed, int total) {
		if (elapsed < 18.0F) {
			float t = Mth.clamp(elapsed / 8.0F, 0.0F, 1.0F);
			poseStack.translate(0.15F * t, -0.2F * t, 0.3F * t);
		} else if (elapsed < 30.0F) {
			float t = Mth.clamp((elapsed - 18.0F) / 3.0F, 0.0F, 1.0F);
			poseStack.translate(0.0F, 0.0F, -0.6F * t);
		} else {
			float remain = 1.0F - Mth.clamp((elapsed - 30.0F) / 6.0F, 0.0F, 1.0F);
			poseStack.translate(0.0F, 0.0F, -0.6F * remain);
		}
		return true;
	}
}
