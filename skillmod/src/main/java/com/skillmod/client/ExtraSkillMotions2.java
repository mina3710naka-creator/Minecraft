package com.skillmod.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;

/**
 * 追加45技の個性を最大限に引き出す専用モーション集。
 */
public final class ExtraSkillMotions2 {

	/** ゴムゴムのガトリング: 左右の腕が超高速で交互に伸び縮みする連打 */
	public static final SkillMotion GOMU_GATLING = (model, state, elapsed, total) -> {
		model.body.xRot = 0.35F;
		float waveR = (float) Math.sin(elapsed * 2.6F);
		float waveL = (float) Math.sin(elapsed * 2.6F + Math.PI);
		model.rightArm.xRot = -1.57F;
		model.leftArm.xRot = -1.57F;
		model.rightArm.yScale = 1.0F + Math.max(0.0F, waveR) * 6.5F;
		model.leftArm.yScale = 1.0F + Math.max(0.0F, waveL) * 6.5F;
	};

	/** ゴムゴムの鞭: 体を1回転させながら右脚を水平に長く伸ばす */
	public static final SkillMotion GOMU_WHIP = (model, state, elapsed, total) -> {
		float t = Mth.clamp(elapsed / total, 0.0F, 1.0F);
		model.body.yRot = t * (float) (Math.PI * 2.0);
		model.rightLeg.xRot = -1.57F;
		model.rightLeg.yScale = 1.0F + (float) Math.sin(t * Math.PI) * 6.0F;
	};

	/** ゴムゴムの鐘: 頭を後ろに引いてから前に突き出す */
	public static final SkillMotion GOMU_BELL = (model, state, elapsed, total) -> {
		if (elapsed < 6.0F) {
			float t = elapsed / 6.0F;
			model.head.xRot = -0.7F * t;
			model.body.xRot = -0.3F * t;
		} else {
			float remain = 1.0F - Mth.clamp((elapsed - 6.0F) / 12.0F, 0.0F, 1.0F);
			model.head.xRot = 0.8F * remain;
			model.head.zScale = 1.0F + 2.5F * remain;
			model.body.xRot = 0.45F * remain;
		}
	};

	/** ゴムゴムの斧: 右脚を頭上高く振り上げて一気に振り下ろす */
	public static final SkillMotion GOMU_AXE = (model, state, elapsed, total) -> {
		if (elapsed < 8.0F) {
			float t = elapsed / 8.0F;
			model.rightLeg.xRot = -2.8F * t;
			model.rightLeg.yScale = 1.0F + 3.5F * t;
		} else {
			float t = Mth.clamp((elapsed - 8.0F) / 6.0F, 0.0F, 1.0F);
			model.rightLeg.xRot = -2.8F + 3.0F * t;
			model.rightLeg.yScale = 1.0F + 3.5F * (1.0F - t * 0.5F);
			model.body.xRot = 0.4F * t;
		}
	};

	/** ゴムゴムの象銃: 右腕を太く巨大化させてから前方に突き出す */
	public static final SkillMotion ELEPHANT_GUN = (model, state, elapsed, total) -> {
		if (elapsed < 7.0F) {
			float t = elapsed / 7.0F;
			model.body.yRot = -0.5F * t;
			model.rightArm.xRot = 1.2F * t;
			model.rightArm.xScale = 1.0F + 1.8F * t;
			model.rightArm.zScale = 1.0F + 1.8F * t;
		} else {
			float remain = 1.0F - Mth.clamp((elapsed - 7.0F) / 17.0F, 0.0F, 1.0F);
			model.body.yRot = 0.4F * remain;
			model.rightArm.xRot = -1.57F * remain;
			model.rightArm.xScale = 1.0F + 2.5F * remain;
			model.rightArm.zScale = 1.0F + 2.5F * remain;
			model.rightArm.yScale = 1.0F + 5.5F * remain;
		}
	};

	/** ゾロ・龍巻き: 両腕を広げて全身で高速スピン */
	public static final SkillMotion TATSUMAKI = (model, state, elapsed, total) -> {
		model.body.yRot = elapsed * 0.9F;
		model.head.yRot = elapsed * 0.9F;
		model.rightArm.zRot = 1.4F;
		model.leftArm.zRot = -1.4F;
		model.rightArm.xRot = -0.4F;
		model.leftArm.xRot = -0.4F;
	};

	/** 悟空・元気玉: 両手を天に掲げて溜め、一気に前へ投げ下ろす */
	public static final SkillMotion GENKIDAMA = (model, state, elapsed, total) -> {
		if (elapsed < 16.0F) {
			float t = Mth.clamp(elapsed / 6.0F, 0.0F, 1.0F);
			model.head.xRot = -0.4F * t;
			model.rightArm.xRot = -3.0F * t;
			model.leftArm.xRot = -3.0F * t;
		} else {
			float remain = 1.0F - Mth.clamp((elapsed - 16.0F) / 12.0F, 0.0F, 1.0F);
			model.body.xRot = 0.4F * remain;
			model.rightArm.xRot = -1.2F * remain;
			model.leftArm.xRot = -1.2F * remain;
		}
	};

	/** 悟空・界王拳: 両拳を握りしめて全身を震わせる */
	public static final SkillMotion KAIOKEN = (model, state, elapsed, total) -> {
		float shake = (float) Math.sin(elapsed * 2.5F) * 0.08F;
		model.body.xRot = 0.2F + shake;
		model.rightArm.xRot = -0.8F;
		model.rightArm.zRot = 0.5F + shake;
		model.leftArm.xRot = -0.8F;
		model.leftArm.zRot = -0.5F - shake;
		model.rightLeg.xRot = 0.3F;
		model.leftLeg.xRot = -0.3F;
	};

	/** 悟空・太陽拳: 両手を顔の横に開いて構える */
	public static final SkillMotion TAIYOKEN = (model, state, elapsed, total) -> {
		model.rightArm.xRot = -2.2F;
		model.rightArm.zRot = 0.7F;
		model.leftArm.xRot = -2.2F;
		model.leftArm.zRot = -0.7F;
	};

	/** 五条・蒼/赫: 片手を前に突き出し掌を向ける */
	public static final SkillMotion GOJO_PALM = (model, state, elapsed, total) -> {
		float t = elapsed < 10.0F ? Mth.clamp(elapsed / 4.0F, 0.0F, 1.0F) : 1.0F - Mth.clamp((elapsed - 10.0F) / 10.0F, 0.0F, 1.0F);
		model.rightArm.xRot = -1.57F * t;
		model.rightArm.yRot = -0.15F * t;
		model.leftArm.xRot = 0.2F * t;
	};

	/** 虎杖・穿血: 両手の掌を合わせて前に突き出す */
	public static final SkillMotion SENKETSU = (model, state, elapsed, total) -> {
		model.rightArm.xRot = -1.57F;
		model.rightArm.yRot = 0.35F;
		model.leftArm.xRot = -1.57F;
		model.leftArm.yRot = -0.35F;
	};

	/** 宿儺・伏魔御廚子: 両手を胸の前で組む印 */
	public static final SkillMotion FUKUMA = (model, state, elapsed, total) -> {
		model.rightArm.xRot = -1.1F;
		model.rightArm.yRot = 0.7F;
		model.leftArm.xRot = -1.1F;
		model.leftArm.yRot = -0.7F;
	};
}
