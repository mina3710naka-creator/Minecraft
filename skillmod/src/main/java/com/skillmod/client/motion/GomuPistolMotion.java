package com.skillmod.client.motion;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * ルフィ「ゴムゴムのピストル」専用モーション。
 * 1. 構え (0〜5 tick): 体を右にひねり、右腕を大きく後ろへ引く。
 * 2. 発射・伸縮 (5〜14 tick): 体を前に傾け、右腕を前方へ突き出し、yScaleを最大6.5倍まで伸ばす！
 * 3. 戻り (14〜24 tick): 伸びた腕が素早く縮み、元の姿勢に戻る。
 */
public final class GomuPistolMotion implements SkillMotion {

	@Override
	public void applyThirdPerson(HumanoidModel<?> model, HumanoidRenderState state, float elapsed, int total) {
		// まず全パーツのスケールをリセット
		resetScales(model);

		if (elapsed < 5.0F) {
			// フェーズ1: 構え（後ろに引く）
			float t = Mth.clamp(elapsed / 5.0F, 0.0F, 1.0F);
			float ease = t * t;

			model.body.yRot = -0.55F * ease;
			model.body.xRot = 0.12F * ease;

			// 右腕を後ろに大きく引く
			model.rightArm.xRot = 1.2F * ease;
			model.rightArm.yRot = -0.35F * ease;
			model.rightArm.zRot = 0.25F * ease;

			// 左腕は前に構える
			model.leftArm.xRot = -0.85F * ease;
			model.leftArm.yRot = 0.3F * ease;

			// 脚を前後に開く
			model.leftLeg.xRot = -0.35F * ease;
			model.rightLeg.xRot = 0.35F * ease;

		} else if (elapsed < 14.0F) {
			// フェーズ2: 発射・腕が伸びる！
			float t = Mth.clamp((elapsed - 5.0F) / 9.0F, 0.0F, 1.0F);
			// 最初の3tickで一気に伸び切る
			float stretchProgress = Mth.clamp(t / 0.45F, 0.0F, 1.0F);
			float stretch = 1.0F + 5.5F * (float) Math.sin(stretchProgress * Math.PI * 0.5);

			// 体を前に突き出す
			model.body.yRot = 0.35F;
			model.body.xRot = 0.28F;
			model.head.xRot = -0.15F;

			// 右腕を真前に突き出す（xRot = -90度 = -1.57F）＋ yScaleで前方に伸びる！
			model.rightArm.xRot = -1.57F + model.body.xRot * 0.3F;
			model.rightArm.yRot = 0.0F;
			model.rightArm.zRot = 0.0F;
			model.rightArm.yScale = stretch;
			model.rightArm.xScale = 0.92F;
			model.rightArm.zScale = 0.92F;

			// 左腕は後ろに引いてバランスを取る
			model.leftArm.xRot = 0.75F;
			model.leftArm.zRot = -0.25F;

			// 踏み込み
			model.leftLeg.xRot = -0.45F;
			model.rightLeg.xRot = 0.45F;

		} else {
			// フェーズ3: 戻り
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
			// 腕を手前・下に引く
			poseStack.translate(0.1F * t, -0.15F * t, 0.35F * t);
		} else if (elapsed < 14.0F) {
			float t = Mth.clamp((elapsed - 5.0F) / 4.0F, 0.0F, 1.0F);
			// 奥へ一気に突き出し、Z方向に伸ばす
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
