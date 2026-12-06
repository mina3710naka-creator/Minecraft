package com.skillmod.client;

import java.util.UUID;

import com.skillmod.client.motion.SkillMotionManager;
import com.skillmod.network.SkillNet;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

/**
 * クライアント側エントリーポイント。
 */
public class SkillModClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> SkillMotionManager.tick());

		ClientPlayNetworking.registerGlobalReceiver(SkillNet.SyncPayload.TYPE, (payload, ctx) -> {
			ctx.client().execute(() -> {
				ClientSkillState.updateFromTag(payload.tag());
				if (Minecraft.getInstance().gui.screen() instanceof SkillBookScreen bookScreen) {
					bookScreen.refresh();
				}
			});
		});

		ClientPlayNetworking.registerGlobalReceiver(SkillNet.OpenBookPayload.TYPE, (payload, ctx) -> {
			ctx.client().execute(() -> Minecraft.getInstance().setScreenAndShow(new SkillBookScreen()));
		});

		ClientPlayNetworking.registerGlobalReceiver(SkillNet.MotionPayload.TYPE, (payload, ctx) -> {
			ctx.client().execute(() -> {
				try {
					UUID uuid = UUID.fromString(payload.playerUuid());
					SkillMotionManager.startMotion(uuid, payload.skillId(), payload.durationTicks());
				} catch (IllegalArgumentException ignored) {
				}
			});
		});
	}
}
