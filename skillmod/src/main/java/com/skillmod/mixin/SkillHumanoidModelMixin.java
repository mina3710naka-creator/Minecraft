package com.skillmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.skillmod.client.motion.SkillMotionManager;
import com.skillmod.client.motion.SkillMotionManager.ActiveMotion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * スティーブ（プレイヤー）の体全体に技専用モーションと腕の伸縮を適用するMixin。
 */
@Mixin(HumanoidModel.class)
public abstract class SkillHumanoidModelMixin {

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"), require = 0)
	private void skillmod$applyMotion(HumanoidRenderState state, CallbackInfo ci) {
		HumanoidModel<?> self = (HumanoidModel<?>) (Object) this;
		// まず通常状態ではスケールを1.0に保つ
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
