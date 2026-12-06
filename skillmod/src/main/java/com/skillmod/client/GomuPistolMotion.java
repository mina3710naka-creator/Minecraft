package com.skillmod.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * ルフィ「ゴムゴムのピストル」専用モーション。
 */
public final class GomuPistolMotion implements SkillMotion {

	@Override
	public void applyThirdPerson(HumanoidModel<?> model, HumanoidRenderState state, float elapsed, int total) {
		resetScales(model);

		if (elapsed < 5.0F) {
			float t = Mth.clamp(elapsed / 5.0F, 0.0F, 1.0F);
			float ease = t * t;

			model.body.yRot = -0.55F * ease;
			model.body.xRot = 0.12F * ease;

			model.rightArm.xRot = 1.2F * ease;
			model.rightArm.yRot = -0.35F * ease;
			model.rightArm.zRot = 0.25F * ease;

			model.leftArm.xRot = -0.85F * ease;
			model.leftArm.yRot = 0.3F * ease;

			model.leftLeg.xRot = -0.35F * ease;
			model.rightLeg.xRot = 0.35F * ease;

		} else if (elapsed < 14.0F) {
			float t = Mth.clamp((elapsed - 5.0F) / 9.0F, 0.0F, 1.0F);
			float stretchProgress = Mth.clamp(t / 0.45F, 0.0F, 1.0F);
			float stretch = 1.0F + 5.5F * (float) Math.sin(stretchProgress * Math.PI * 0.5);

			model.body.yRot = 0.35F;
			model.body.xRot = 0.28F;
			model.head.xRot = -0.15F;

			model.rightArm.xRot = -1.57F + model.body.xRot * 0.3F;
			model.rightArm.yRot = 0.0F;
			model.rightArm.zRot = 0.0F;
			model.rightArm.yScale = stretch;
			model.rightArm.xScale = 0.92F;
			model.rightArm.zScale = 0.92F;

			model.leftArm.xRot = 0.75F;
			model.leftArm.zRot = -0.25F;

			model.leftLeg.xRot = -0.45F;
			model.rightLeg.xRot = 0.45F;

		} else {
			float t = Mth.clamp((elapsed - 14.0F) / 10.0F, 0.0F, 1.0F);
			float remain = 1.0F - t;
			float stretch = 1.0F + 5.5F * remain * remain;

			model.body.yRot = 0.35F * remain;
			model.body.xRot = 0.28F * remain;

			model.rightArm.xRot = -1.57F * remain;
			model.rightArm.yScale = stretch;

			model.leftArm.xRot = 0.75F * remain;
			model.leftLeg.xRot = -0.45F * remain;
			model.rightLeg.xRot = 0.45F * remain;
		}
	}

	@Override
	public boolean applyFirstPerson(PoseStack poseStack, int invert, HumanoidArm arm, float elapsed, int total) {
		if (arm != HumanoidArm.RIGHT) {
			return false;
		}
		if (elapsed < 5.0F) {
			float t = elapsed / 5.0F;
			poseStack.translate(0.1F * t, -0.15F * t, 0.35F * t);
		} else if (elapsed < 14.0F) {
			float t = Mth.clamp((elapsed - 5.0F) / 4.0F, 0.0F, 1.0F);
			poseStack.translate(-0.15F * t, 0.05F * t, -1.8F * t);
			poseStack.scale(1.0F, 1.0F, 1.0F + 4.0F * t);
		} else {
			float remain = 1.0F - Mth.clamp((elapsed - 14.0F) / 10.0F, 0.0F, 1.0F);
			poseStack.translate(-0.15F * remain, 0.05F * remain, -1.8F * remain);
			poseStack.scale(1.0F, 1.0F, 1.0F + 4.0F * remain);
		}
		return true;
	}

	private static void resetScales(HumanoidModel<?> model) {
		model.rightArm.xScale = 1.0F;
		model.rightArm.yScale = 1.0F;
		model.rightArm.zScale = 1.0F;
	}
}
