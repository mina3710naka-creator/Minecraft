package com.skillmod.client;

import java.util.UUID;

import com.skillmod.client.SkillMotionManager;
import com.skillmod.ModParticles;
import com.skillmod.SkillBookData;
import com.skillmod.SkillNet;

import net.fabricmc.api.ClientModInitializer;
import com.skillmod.SkillMod;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;

/**
 * 繧ｯ繝ｩ繧､繧｢繝ｳ繝亥・繧ｨ繝ｳ繝医Μ繝ｼ繝昴う繝ｳ繝医・ */
public class SkillModClient implements ClientModInitializer {

	private boolean wasAttackDown = false;
	private static int shakeTicks = 0;
	private static float shakePower = 0.0F;

	public static void triggerCameraShake(int ticks, float power) {
		shakeTicks = Math.max(shakeTicks, ticks);
		shakePower = Math.max(shakePower, power);
	}

	public static float getCameraShake() {
		return shakeTicks > 0 ? shakePower * (shakeTicks / 10.0F) : 0.0F;
	}

	@Override
	public void onInitializeClient() {
		ParticleProviderRegistry.getInstance().register(ModParticles.HINOKAMI_SLASH, s -> new SkillParticle.Factory(s, 0.9F, 14));
		ParticleProviderRegistry.getInstance().register(ModParticles.WATER_SLASH, s -> new SkillParticle.Factory(s, 0.85F, 14));
		ParticleProviderRegistry.getInstance().register(ModParticles.THUNDER_SPARK, s -> new SkillParticle.Factory(s, 0.8F, 12));
		ParticleProviderRegistry.getInstance().register(ModParticles.BLACK_FLASH, s -> new SkillParticle.Factory(s, 1.1F, 16));
		ParticleProviderRegistry.getInstance().register(ModParticles.MURASAKI_ORB, s -> new SkillParticle.Factory(s, 1.5F, 20));
		ParticleProviderRegistry.getInstance().register(ModParticles.GOMU_IMPACT, s -> new SkillParticle.Factory(s, 1.0F, 12));
		ParticleProviderRegistry.getInstance().register(ModParticles.ZORO_SLASH, s -> new SkillParticle.Factory(s, 0.95F, 12));
		ParticleProviderRegistry.getInstance().register(ModParticles.SANJI_FLAME, s -> new SkillParticle.Factory(s, 0.85F, 14));
		ParticleProviderRegistry.getInstance().register(ModParticles.KI_BLAST, s -> new SkillParticle.Factory(s, 1.1F, 16));
		ParticleProviderRegistry.getInstance().register(ModParticles.SUKUNA_SLASH, s -> new SkillParticle.Factory(s, 0.95F, 12));
		ParticleProviderRegistry.getInstance().register(ModParticles.DOMAIN_AURA, s -> new SkillParticle.Factory(s, 1.0F, 20));

		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
				Identifier.fromNamespaceAndPath(SkillMod.MOD_ID, "skill_hud"), SkillHud::render);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			SkillMotionManager.tick();
			SkillHud.tickCutin();
			if (shakeTicks > 0) shakeTicks--;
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
					var mc = Minecraft.getInstance();
					if (mc.player != null && mc.player.getUUID().equals(uuid)) {
						applyClientDash(mc.player, payload.skillId());
						triggerCameraShake(8, 2.2F);
						SkillHud.triggerCutin(payload.skillId());
					}
				} catch (IllegalArgumentException ignored) {
				}
			});
		});
	}

	private static void applyClientDash(net.minecraft.client.player.LocalPlayer player, String skillId) {
		var dir = player.getLookAngle().normalize();
		switch (skillId) {
			case "gomu_gomu_no_rocket" -> player.push(dir.x * 2.1, 0.55, dir.z * 2.1);
			case "hekireki_issen", "zenitsu_rokuren", "zenitsu_hachiren", "zenitsu_shinsoku", "zenitsu_honoikazuchi",
				 "shishi_sonson", "goku_ryuken" -> player.push(dir.x * 2.3, 0.12, dir.z * 2.3);
			case "oni_giri", "sanzen_sekai", "zoro_ushi_bari", "sanji_epaule", "mizu_seisei_ruten" ->
				player.push(dir.x * 1.4, 0.1, dir.z * 1.4);
			case "concasse", "sanji_spectre", "tanjiro_mizuguruma" -> player.push(dir.x * 0.7, 0.85, dir.z * 0.7);
			case "mizu_takitsubo", "gomu_axe", "tanjiro_hekira" -> player.push(dir.x * 0.45, 0.75, dir.z * 0.45);
			case "itadori_jump" -> player.push(dir.x * 1.2, 0.95, dir.z * 1.2);
			case "sanji_mouton" -> player.push(dir.x * 0.9, 0.5, dir.z * 0.9);
			default -> {}
		}
	}
}
