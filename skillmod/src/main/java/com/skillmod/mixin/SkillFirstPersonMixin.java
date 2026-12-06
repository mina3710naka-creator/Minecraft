package com.skillmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.skillmod.client.SkillMotionManager;
import com.skillmod.client.SkillMotionManager.ActiveMotion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.entity.HumanoidArm;

/**
 * 荳莠ｺ遘ｰ隕也せ縺ｮ閻輔↓謚蟆ら畑繝｢繝ｼ繧ｷ繝ｧ繝ｳ繧帝←逕ｨ縺吶ｋMixin縲・ */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class SkillFirstPersonMixin {

	@Inject(method = "swingArm", at = @At("HEAD"), cancellable = true, require = 0)
	private void skillmod$firstPersonSwing(float animation, PoseStack poseStack, int invert, HumanoidArm arm, CallbackInfo ci) {
		var player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		ActiveMotion active = SkillMotionManager.getActive(player.getUUID());
		if (active == null) {
			return;
		}
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float elapsed = active.elapsedTicks + partial;
		if (active.motion.applyFirstPerson(poseStack, invert, arm, elapsed, active.totalTicks)) {
			ci.cancel();
		}
	}
}
