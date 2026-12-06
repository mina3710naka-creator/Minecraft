package com.skillmod.client.motion;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.HumanoidArm;

/**
 * 技ごとの専用モーション（三人称の全身＋伸縮、および一人称の手）を定義するインターフェース。
 */
public interface SkillMotion {

	/**
	 * 三人称視点（スティーブの体全体）のモーションを適用する。
	 *
	 * @param model   プレイヤーモデル
	 * @param state   レンダーステート
	 * @param elapsed 経過tick（小数含む）
	 * @param total   モーション全体のtick数
	 */
	void applyThirdPerson(HumanoidModel<?> model, HumanoidRenderState state, float elapsed, int total);

	/**
	 * 一人称視点の腕モーションを適用する。
	 *
	 * @return true を返すとバニラの腕振りをキャンセルする
	 */
	default boolean applyFirstPerson(PoseStack poseStack, int invert, HumanoidArm arm, float elapsed, int total) {
		return false;
	}
}
