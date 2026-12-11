package com.skillmod.client;

import java.util.UUID;

import com.skillmod.client.SkillMotionManager;
import com.skillmod.ModParticles;
import com.skillmod.SkillBookData;
import com.skillmod.SkillNet;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.Minecraft;

/**
 * 繧ｯ繝ｩ繧､繧｢繝ｳ繝亥・繧ｨ繝ｳ繝医Μ繝ｼ繝昴う繝ｳ繝医・ */
public class SkillModClient implements ClientModInitializer {

	private boolean wasAttackDown = false;

	@Override
	public void onInitializeClient() {
		ParticleProviderRegistry.getInstance().register(ModParticles.HINOKAMI_SLASH, s -> new SkillParticle.Factory(s, 0.75F, 12));
		ParticleProviderRegistry.getInstance().register(ModParticles.WATER_SLASH, s -> new SkillParticle.Factory(s, 0.7F, 12));
		ParticleProviderRegistry.getInstance().register(ModParticles.THUNDER_SPARK, s -> new SkillParticle.Factory(s, 0.65F, 10));
		ParticleProviderRegistry.getInstance().register(ModParticles.BLACK_FLASH, s -> new SkillParticle.Factory(s, 0.9F, 14));
		ParticleProviderRegistry.getInstance().register(ModParticles.MURASAKI_ORB, s -> new SkillParticle.Factory(s, 1.3F, 18));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			SkillMotionManager.tick();
			if (client.player != null && client.gui.screen() == null) {
				boolean attackDown = client.options.keyAttack.isDown();
				if (attackDown && !wasAttackDown && !SkillBookData.findHeldBook(client.player).isEmpty()) {
					ClientPlayNetworking.send(new SkillNet.ExecuteSkillPayload(0));
				}
				wasAttackDown = attackDown;
			} else {
				wasAttackDown = false;
			}
		});

		ClientPlayNetworking.registerGlobalReceiver(SkillNet.SyncPayload.TYPE, (payload, ctx) -> {
			ctx.client().execute(() -> {
				ClientSkillState.updateFromTag(payload.tag());
				if (Minecraft.getInstance().gui.screen() instanceof SkillBookScreen bookScreen) {
					bookScreen.refresh();
				}
			});
		});

		ClientPlayNetworking.registerGlobalReceiver(SkillNet.OpenBookPayload.TYPE, (payload, ctx) -> {
			ctx.client().execute(() -> Minecraft.getInstance().setScreenAndShow(
					new SkillBookScreen(payload.animeFilter(), payload.characterFilter())));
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
