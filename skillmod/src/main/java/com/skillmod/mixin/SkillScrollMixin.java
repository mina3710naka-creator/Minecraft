package com.skillmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.platform.InputConstants;
import com.skillmod.SkillBookData;
import com.skillmod.SkillNet;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;

/**
 * 技の書を持っているときに Ctrl + ホイールで技を切り替えるMixin。
 */
@Mixin(MouseHandler.class)
public abstract class SkillScrollMixin {

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true, require = 0)
	private void skillmod$onScroll(long handle, double xo, double yo, CallbackInfo ci) {
		if (yo == 0) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.screen() != null) {
			return;
		}
		boolean ctrl = InputConstants.isKeyDown(InputConstants.KEY_LCONTROL)
				|| InputConstants.isKeyDown(InputConstants.KEY_RCONTROL);
		if (!ctrl) {
			return;
		}
		if (SkillBookData.findHeldBook(mc.player).isEmpty()) {
			return;
		}
		ClientPlayNetworking.send(new SkillNet.CycleSkillPayload(yo > 0 ? 1 : -1));
		ci.cancel();
	}
}
