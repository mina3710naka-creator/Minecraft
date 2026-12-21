package com.skillmod.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;

/**
 * ルフィ追加技・鬼滅の刃・呪術廻戦の専用モーション集。
 */
public final class ExtraSkillMotions {

	/** ゴムゴムのバズーカ: 両腕を後ろに引いてから同時に前方へ伸ばす */
	public static final SkillMotion BAZOOKA = (model, state, elapsed, total) -> {
		if (elapsed < 8.0F) {
			float t = Mth.clamp(elapsed / 8.0F, 0.0F, 1.0F);
			model.body.xRot = -0.35F * t;
			model.rightArm.xRot = 1.8F * t;
			model.leftArm.xRot = 1.8F * t;
			model.rightArm.zRot = 0.45F * t;
			model.leftArm.zRot = -0.45F * t;
		} else if (elapsed < 18.0F) {
			float t = Mth.clamp((elapsed - 8.0F) / 3.0F, 0.0F, 1.0F);
			float stretch = 1.0F + 6.5F * t;
			model.body.xRot = 0.55F;
			model.rightArm.xRot = -1.57F;
			model.leftArm.xRot = -1.57F;
			model.rightArm.yScale = stretch;
			model.leftArm.yScale = stretch;
		} else {
			float remain = 1.0F - Mth.clamp((elapsed - 18.0F) / 8.0F, 0.0F, 1.0F);
			model.rightArm.xRot = -1.57F * remain;
			model.leftArm.xRot = -1.57F * remain;
			model.rightArm.yScale = 1.0F + 4.5F * remain;
			model.leftArm.yScale = 1.0F + 4.5F * remain;
		}
	};

	/** ゴムゴムのロケット: 両腕を前方に伸ばして飛び出す */
	public static final SkillMotion ROCKET = (model, state, elapsed, total) -> {
		float t = elapsed < 9.0F ? Mth.clamp(elapsed / 4.0F, 0.0F, 1.0F) : 1.0F - Mth.clamp((elapsed - 9.0F) / 9.0F, 0.0F, 1.0F);
		model.body.xRot = 0.5F * t;
		model.rightArm.xRot = -1.57F * t;
		model.leftArm.xRot = -1.57F * t;
		model.rightArm.yScale = 1.0F + 4.0F * t;
		model.leftArm.yScale = 1.0F + 4.0F * t;
	};

	/** ゴムゴムの風船: 胴体が大きく膨らむ */
	public static final SkillMotion BALLOON = (model, state, elapsed, total) -> {
		float t = elapsed < 12.0F ? Mth.clamp(elapsed / 5.0F, 0.0F, 1.0F) : 1.0F - Mth.clamp((elapsed - 12.0F) / 12.0F, 0.0F, 1.0F);
		model.body.xScale = 1.0F + 2.4F * t;
		model.body.zScale = 1.0F + 2.6F * t;
		model.rightArm.zRot = 1.2F * t;
		model.leftArm.zRot = -1.2F * t;
	};

	/** ヒノカミ神楽・円舞: 振りかぶりから斜め一閃に円を描くように斬り抜く全身モーション */
	public static final SkillMotion HINOKAMI_ENBU = (model, state, elapsed, total) -> {
		if (elapsed < 5.0F) {
			// 振りかぶり
			float t = Mth.clamp(elapsed / 5.0F, 0.0F, 1.0F);
			model.body.xRot = -0.25F * t;
			model.body.yRot = -0.95F * t;
			model.head.yRot = -0.45F * t;

			model.rightArm.xRot = -2.9F * t;
			model.rightArm.yRot = -0.7F * t;
			model.rightArm.zRot = 0.85F * t;

			model.leftArm.xRot = -0.9F * t;
			model.leftArm.yRot = 0.5F * t;

			model.rightLeg.xRot = -0.35F * t;
			model.leftLeg.xRot = 0.35F * t;
		} else if (elapsed < 15.0F) {
			// 円を描くように斜め下へ力強く振り抜く
			float t = Mth.clamp((elapsed - 5.0F) / 10.0F, 0.0F, 1.0F);
			float swing = (float) Math.sin(t * Math.PI * 0.5);

			model.body.xRot = -0.25F + 0.8F * swing;
			model.body.yRot = -0.95F + 2.2F * swing;
			model.head.yRot = -0.45F + 1.1F * swing;

			model.rightArm.xRot = -2.9F + 3.8F * swing;
			model.rightArm.yRot = -0.7F + 2.0F * swing;
			model.rightArm.zRot = 0.85F - 1.6F * swing;

			model.leftArm.xRot = -0.9F + 1.4F * swing;
			model.leftArm.zRot = -0.4F * swing;

			model.rightLeg.xRot = 0.45F * swing;
			model.leftLeg.xRot = -0.45F * swing;
		} else {
			// 残心・戻り
			float remain = 1.0F - Mth.clamp((elapsed - 15.0F) / 5.0F, 0.0F, 1.0F);
			model.body.xRot = 0.4F * remain;
			model.body.yRot = 0.9F * remain;
			model.rightArm.xRot = 0.6F * remain;
			model.rightArm.yRot = 1.1F * remain;
			model.rightArm.zRot = -0.6F * remain;
			model.leftArm.xRot = 0.5F * remain;
		}
	};

	/** 水の呼吸・生生流転: 連続斬りの前進モーション */
	public static final SkillMotion SEISEI_RUTEN = (model, state, elapsed, total) -> {
		float swing = (float) Math.sin(elapsed * 1.1F);
		model.body.xRot = 0.4F;
		model.body.yRot = swing * 0.95F;
		model.rightArm.xRot = -1.4F + swing * 1.1F;
		model.rightArm.yRot = swing * 0.8F;
		model.leftArm.xRot = -0.9F;
	};

	/** 水の呼吸・滝壺: 振り上げて叩きつける */
	public static final SkillMotion TAKITSUBO = (model, state, elapsed, total) -> {
		if (elapsed < 6.0F) {
			float t = elapsed / 6.0F;
			model.rightArm.xRot = -2.8F * t;
			model.leftArm.xRot = -2.8F * t;
		} else {
			float t = Mth.clamp((elapsed - 6.0F) / 4.0F, 0.0F, 1.0F);
			model.body.xRot = 0.45F * t;
			model.rightArm.xRot = -2.8F + 3.2F * t;
			model.leftArm.xRot = -2.8F + 3.2F * t;
		}
	};

	/** 雷の呼吸・霹靂一閃: 深い居合の構えから雷速の抜刀突進 */
	public static final SkillMotion HEKIREKI_ISSEN = (model, state, elapsed, total) -> {
		if (elapsed < 5.0F) {
			// 低い居合の構え（左手で鞘、右手で柄）
			model.body.xRot = 0.85F;
			model.body.yRot = -0.65F;
			model.head.xRot = -0.5F;
			model.rightArm.xRot = 0.65F;
			model.rightArm.yRot = -0.65F;
			model.leftArm.xRot = -0.45F;
			model.leftArm.yRot = 0.85F;
			model.rightLeg.xRot = -0.95F;
			model.leftLeg.xRot = 0.95F;
		} else {
			float remain = 1.0F - Mth.clamp((elapsed - 5.0F) / 11.0F, 0.0F, 1.0F);
			model.body.xRot = 0.7F * remain;
			model.body.yRot = 0.5F * remain;
			model.rightArm.xRot = -1.6F * remain;
			model.rightArm.yRot = 0.9F * remain;
			model.leftArm.xRot = 0.6F * remain;
		}
	};

	/** 領域展開・無量空処: 右手を上げて印を結ぶ */
	public static final SkillMotion MURYOKUSHO = (model, state, elapsed, total) -> {
		float t = elapsed < 12.0F ? Mth.clamp(elapsed / 5.0F, 0.0F, 1.0F) : 1.0F - Mth.clamp((elapsed - 12.0F) / 12.0F, 0.0F, 1.0F);
		model.rightArm.xRot = -1.4F * t;
		model.rightArm.yRot = -0.4F * t;
		model.leftArm.xRot = 0.2F * t;
	};

	/** 虚式「茈」: 右腕を前に突き出し指を弾く */
	public static final SkillMotion MURASAKI = (model, state, elapsed, total) -> {
		float t = elapsed < 10.0F ? Mth.clamp(elapsed / 5.0F, 0.0F, 1.0F) : 1.0F - Mth.clamp((elapsed - 10.0F) / 18.0F, 0.0F, 1.0F);
		model.body.yRot = 0.25F * t;
		model.rightArm.xRot = -1.57F * t;
		model.leftArm.xRot = 0.3F * t;
	};

	/** 黒閃: 踏み込み強パンチ */
	public static final SkillMotion KOKUSEN = (model, state, elapsed, total) -> {
		if (elapsed < 4.0F) {
			float t = elapsed / 4.0F;
			model.body.yRot = -0.9F * t;
			model.rightArm.xRot = 1.6F * t;
		} else {
			float remain = 1.0F - Mth.clamp((elapsed - 4.0F) / 14.0F, 0.0F, 1.0F);
			model.body.yRot = 0.75F * remain;
			model.body.xRot = 0.5F * remain;
			model.rightArm.xRot = -1.6F * remain;
		}
	};

	/** 捌 / 開（フーガ）: 斬撃の構え → 弓を引くような炎の構え */
	public static final SkillMotion HACHI_FUGA = (model, state, elapsed, total) -> {
		if (elapsed < 12.0F) {
			model.rightArm.xRot = -1.2F;
			model.rightArm.zRot = 0.6F;
			model.leftArm.xRot = -1.2F;
			model.leftArm.zRot = -0.6F;
		} else {
			float t = Mth.clamp((elapsed - 12.0F) / 6.0F, 0.0F, 1.0F);
			model.body.yRot = -0.5F * t;
			model.leftArm.xRot = -1.57F * t;
			model.rightArm.xRot = -1.4F * t;
			model.rightArm.yRot = -0.6F * t;
		}
	};

	/** ゾロ・鬼斬り: 両腕を胸の前で交差させて構え、左右に振り抜く */
	public static final SkillMotion ONI_GIRI = (model, state, elapsed, total) -> {
		if (elapsed < 5.0F) {
			float t = elapsed / 5.0F;
			model.rightArm.xRot = -1.2F * t;
			model.rightArm.yRot = 0.9F * t;
			model.leftArm.xRot = -1.2F * t;
			model.leftArm.yRot = -0.9F * t;
		} else {
			float remain = 1.0F - Mth.clamp((elapsed - 5.0F) / 15.0F, 0.0F, 1.0F);
			model.body.xRot = 0.35F * remain;
			model.rightArm.xRot = -0.8F * remain;
			model.rightArm.zRot = 1.1F * remain;
			model.leftArm.xRot = -0.8F * remain;
			model.leftArm.zRot = -1.1F * remain;
		}
	};

	/** ゾロ・三千世界: 両腕を大きく回転させながら突進斬り */
	public static final SkillMotion SANZEN_SEKAI = (model, state, elapsed, total) -> {
		float spin = elapsed * 0.85F;
		model.body.xRot = 0.3F;
		model.rightArm.xRot = -1.4F + (float) Math.sin(spin) * 0.8F;
		model.rightArm.zRot = 0.7F;
		model.leftArm.xRot = -1.4F - (float) Math.sin(spin) * 0.8F;
		model.leftArm.zRot = -0.7F;
	};

	/** ゾロ・獅子歌歌: 居合の構えから一閃 */
	public static final SkillMotion SHISHI_SONSON = (model, state, elapsed, total) -> {
		if (elapsed < 6.0F) {
			model.body.xRot = 0.5F;
			model.rightArm.xRot = 0.5F;
			model.leftArm.xRot = -0.7F;
		} else {
			float remain = 1.0F - Mth.clamp((elapsed - 6.0F) / 12.0F, 0.0F, 1.0F);
			model.body.xRot = 0.3F * remain;
			model.rightArm.xRot = -1.5F * remain;
			model.rightArm.yRot = 0.8F * remain;
		}
	};

	/** サンジ・悪魔風脚: 片足立ちで高速回転する構え */
	public static final SkillMotion DIABLE_JAMBE = (model, state, elapsed, total) -> {
		float t = elapsed < 12.0F ? Mth.clamp(elapsed / 3.0F, 0.0F, 1.0F) : 1.0F - Mth.clamp((elapsed - 12.0F) / 6.0F, 0.0F, 1.0F);
		float spin = elapsed * 1.4F * t;
		model.body.yRot = spin;
		model.head.yRot = spin;
		model.rightLeg.xRot = -1.15F * t;
		model.rightLeg.zRot = 0.45F * t;
		model.rightArm.zRot = 0.85F * t;
		model.leftArm.zRot = -0.85F * t;
	};

	/** サンジ・粗砕: 跳び上がって空中前転しながら踵落とし */
	public static final SkillMotion CONCASSE = (model, state, elapsed, total) -> {
		if (elapsed < 9.0F) {
			float flip = (elapsed / 9.0F) * (float) (Math.PI * 2.0);
			model.body.xRot = flip;
			model.rightLeg.xRot = -1.8F;
			model.leftLeg.xRot = 0.5F;
		} else {
			float remain = 1.0F - Mth.clamp((elapsed - 9.0F) / 13.0F, 0.0F, 1.0F);
			model.body.xRot = 0.6F * remain;
			model.rightLeg.xRot = -1.4F * remain;
			model.rightArm.xRot = 0.7F * remain;
			model.leftArm.xRot = 0.7F * remain;
		}
	};
}
