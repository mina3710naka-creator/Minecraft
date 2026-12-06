package com.skillmod.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * 繝ｫ繝輔ぅ縲後ざ繝繧ｴ繝縺ｮ繝斐せ繝医Ν縲榊ｰら畑繝｢繝ｼ繧ｷ繝ｧ繝ｳ縲・ * 1. 讒九∴ (0縲・ tick): 菴薙ｒ蜿ｳ縺ｫ縺ｲ縺ｭ繧翫∝承閻輔ｒ螟ｧ縺阪￥蠕後ｍ縺ｸ蠑輔￥縲・ * 2. 逋ｺ蟆・・莨ｸ邵ｮ (5縲・4 tick): 菴薙ｒ蜑阪↓蛯ｾ縺代∝承閻輔ｒ蜑肴婿縺ｸ遯√″蜃ｺ縺励【Scale繧呈怙螟ｧ6.5蛟阪∪縺ｧ莨ｸ縺ｰ縺呻ｼ・ * 3. 謌ｻ繧・(14縲・4 tick): 莨ｸ縺ｳ縺溯・縺檎ｴ譌ｩ縺冗ｸｮ縺ｿ縲∝・縺ｮ蟋ｿ蜍｢縺ｫ謌ｻ繧九・ */
public final class GomuPistolMotion implements SkillMotion {

	@Override
	public void applyThirdPerson(HumanoidModel<?> model, HumanoidRenderState state, float elapsed, int total) {
		// 縺ｾ縺壼・繝代・繝・・繧ｹ繧ｱ繝ｼ繝ｫ繧偵Μ繧ｻ繝・ヨ
		resetScales(model);

		if (elapsed < 5.0F) {
			// 繝輔ぉ繝ｼ繧ｺ1: 讒九∴・亥ｾ後ｍ縺ｫ蠑輔￥・・			float t = Mth.clamp(elapsed / 5.0F, 0.0F, 1.0F);
			float ease = t * t;

			model.body.yRot = -0.55F * ease;
			model.body.xRot = 0.12F * ease;

			// 蜿ｳ閻輔ｒ蠕後ｍ縺ｫ螟ｧ縺阪￥蠑輔￥
			model.rightArm.xRot = 1.2F * ease;
			model.rightArm.yRot = -0.35F * ease;
			model.rightArm.zRot = 0.25F * ease;

			// 蟾ｦ閻輔・蜑阪↓讒九∴繧・			model.leftArm.xRot = -0.85F * ease;
			model.leftArm.yRot = 0.3F * ease;

			// 閼壹ｒ蜑榊ｾ後↓髢九￥
			model.leftLeg.xRot = -0.35F * ease;
			model.rightLeg.xRot = 0.35F * ease;

		} else if (elapsed < 14.0F) {
			// 繝輔ぉ繝ｼ繧ｺ2: 逋ｺ蟆・・閻輔′莨ｸ縺ｳ繧具ｼ・			float t = Mth.clamp((elapsed - 5.0F) / 9.0F, 0.0F, 1.0F);
			// 譛蛻昴・3tick縺ｧ荳豌励↓莨ｸ縺ｳ蛻・ｋ
			float stretchProgress = Mth.clamp(t / 0.45F, 0.0F, 1.0F);
			float stretch = 1.0F + 5.5F * (float) Math.sin(stretchProgress * Math.PI * 0.5);

			// 菴薙ｒ蜑阪↓遯√″蜃ｺ縺・			model.body.yRot = 0.35F;
			model.body.xRot = 0.28F;
			model.head.xRot = -0.15F;

			// 蜿ｳ閻輔ｒ逵溷燕縺ｫ遯√″蜃ｺ縺呻ｼ・Rot = -90蠎ｦ = -1.57F・会ｼ・yScale縺ｧ蜑肴婿縺ｫ莨ｸ縺ｳ繧具ｼ・			model.rightArm.xRot = -1.57F + model.body.xRot * 0.3F;
			model.rightArm.yRot = 0.0F;
			model.rightArm.zRot = 0.0F;
			model.rightArm.yScale = stretch;
			model.rightArm.xScale = 0.92F;
			model.rightArm.zScale = 0.92F;

			// 蟾ｦ閻輔・蠕後ｍ縺ｫ蠑輔＞縺ｦ繝舌Λ繝ｳ繧ｹ繧貞叙繧・			model.leftArm.xRot = 0.75F;
			model.leftArm.zRot = -0.25F;

			// 雕上∩霎ｼ縺ｿ
			model.leftLeg.xRot = -0.45F;
			model.rightLeg.xRot = 0.45F;

		} else {
			// 繝輔ぉ繝ｼ繧ｺ3: 謌ｻ繧・			float t = Mth.clamp((elapsed - 14.0F) / 10.0F, 0.0F, 1.0F);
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
			// 閻輔ｒ謇句燕繝ｻ荳九↓蠑輔￥
			poseStack.translate(0.1F * t, -0.15F * t, 0.35F * t);
		} else if (elapsed < 14.0F) {
			float t = Mth.clamp((elapsed - 5.0F) / 4.0F, 0.0F, 1.0F);
			// 螂･縺ｸ荳豌励↓遯√″蜃ｺ縺励〇譁ｹ蜷代↓莨ｸ縺ｰ縺・			poseStack.translate(-0.15F * t, 0.05F * t, -1.8F * t);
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
