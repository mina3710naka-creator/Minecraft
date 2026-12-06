package com.skillmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.skillmod.client.SkillMotionManager;
import com.skillmod.client.SkillMotionManager.ActiveMotion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * 繧ｹ繝・ぅ繝ｼ繝厄ｼ医・繝ｬ繧､繝､繝ｼ・峨・菴灘・菴薙↓謚蟆ら畑繝｢繝ｼ繧ｷ繝ｧ繝ｳ縺ｨ閻輔・莨ｸ邵ｮ繧帝←逕ｨ縺吶ｋMixin縲・ */
@Mixin(HumanoidModel.class)
public abstract class SkillHumanoidModelMixin {

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"), require = 0)
	private void skillmod$applyMotion(HumanoidRenderState state, CallbackInfo ci) {
		HumanoidModel<?> self = (HumanoidModel<?>) (Object) this;
		// 縺ｾ縺夐壼ｸｸ迥ｶ諷九〒縺ｯ繧ｹ繧ｱ繝ｼ繝ｫ繧・.0縺ｫ菫昴▽
		self.rightArm.xScale = 1.0F;
		self.rightArm.yScale = 1.0F;
		self.rightArm.zScale = 1.0F;
		self.leftArm.xScale = 1.0F;
		self.leftArm.yScale = 1.0F;
		self.leftArm.zScale = 1.0F;

		if (!(state instanceof AvatarRenderState avatarState)) {
			return;
		}
		var level = Minecraft.getInstance().level;
		if (level == null) {
			return;
		}
		Entity entity = level.getEntity(avatarState.id);
		if (!(entity instanceof Player player)) {
			return;
		}
		ActiveMotion active = SkillMotionManager.getActive(player.getUUID());
		if (active == null) {
			return;
		}
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float elapsed = active.elapsedTicks + partial;
		active.motion.applyThirdPerson(self, state, elapsed, active.totalTicks);
	}
}
