package com.skillmod.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * ギア2中の超高速「ゴムゴムのJETピストル」専用モーション（12 tick）。
 */
public final class JetPistolMotion implements SkillMotion {

	@Override
	public void applyThirdPerson(HumanoidModel<?> model, HumanoidRenderState state, float elapsed, int total) {
		model.rightArm.xScale = 1.0F;
		model.rightArm.yScale = 1.0F;
		model.rightArm.zScale = 1.0F;

		if (elapsed < 7.0F) {
			float t = Mth.clamp(elapsed / 2.0F, 0.0F, 1.0F);
			float stretch = 1.0F + 6.5F * t;

			model.body.yRot = 0.4F;
			model.body.xRot = 0.35F;
			model.rightArm.xRot = -1.57F;
			model.rightArm.yScale = stretch;
			model.leftArm.xRot = 0.8F;
			model.leftLeg.xRot = -0.5F;
			model.rightLeg.xRot = 0.5F;
		} else {
			float remain = 1.0F - Mth.clamp((elapsed - 7.0F) / 5.0F, 0.0F, 1.0F);
			model.body.yRot = 0.4F * remain;
			model.body.xRot = 0.35F * remain;
			model.rightArm.xRot = -1.57F * remain;
			model.rightArm.yScale = 1.0F + 6.5F * remain;
		}
	}

	@Override
	public boolean applyFirstPerson(PoseStack poseStack, int invert, HumanoidArm arm, float elapsed, int total) {
		if (arm != HumanoidArm.RIGHT) {
			return false;
		}
		if (elapsed < 7.0F) {
			float t = Mth.clamp(elapsed / 2.0F, 0.0F, 1.0F);
			poseStack.translate(-0.15F * t, 0.05F * t, -2.2F * t);
			poseStack.scale(1.0F, 1.0F, 1.0F + 5.0F * t);
		} else {
			float remain = 1.0F - Mth.clamp((elapsed - 7.0F) / 5.0F, 0.0F, 1.0F);
			poseStack.translate(-0.15F * remain, 0.05F * remain, -2.2F * remain);
			poseStack.scale(1.0F, 1.0F, 1.0F + 5.0F * remain);
		}
		return true;
	}
}
