package com.skillmod;

import com.skillmod.ModItems;
import com.skillmod.SkillNet;
import com.skillmod.SkillRegistry;
import com.skillmod.SkillTickScheduler;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public class SkillMod implements ModInitializer {

	public static final String MOD_ID = "skillmod";

	@Override
	public void onInitialize() {
		SkillRegistry.init();
		ModItems.init();
		ModParticles.init();
		SkillNet.registerServer();

		ServerLifecycleEvents.SERVER_STARTED.register(SkillDataManager::load);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> SkillDataManager.saveAll());
		ServerTickEvents.END_SERVER_TICK.register(server -> SkillTickScheduler.tick());
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> SkillNet.syncToPlayer(handler.player));
	}
}
