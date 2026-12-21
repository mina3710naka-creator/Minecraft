package com.skillmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.skillmod.client.SkillModClient;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;

/**
 * 技の発動に合わせてカメラを揺らし、迫力を出すMixin。
 */
@Mixin(Camera.class)
public abstract class SkillCameraMixin {

	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	private float yRot;

	@Shadow
	private float xRot;

	@Inject(method = "setup", at = @At("TAIL"), require = 0)
	private void skillmod$cameraShake(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
		float shake = SkillModClient.getCameraShake();
		if (shake > 0.0F) {
			float dy = (float) ((Math.random() - 0.5) * 2.0 * shake);
			float dx = (float) ((Math.random() - 0.5) * 2.0 * shake);
			this.setRotation(this.yRot + dy, this.xRot + dx);
		}
	}
}
