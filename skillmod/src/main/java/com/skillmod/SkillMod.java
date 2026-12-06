package com.skillmod;

import com.skillmod.item.ModItems;
import com.skillmod.network.SkillNet;
import com.skillmod.skill.SkillRegistry;
import com.skillmod.skill.SkillTickScheduler;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public class SkillMod implements ModInitializer {

	public static final String MOD_ID = "skillmod";

	@Override
	public void onInitialize() {
		SkillRegistry.init();
		ModItems.init();
		SkillNet.registerServer();

		ServerTickEvents.END_SERVER_TICK.register(server -> SkillTickScheduler.tick());
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> SkillNet.syncToPlayer(handler.player));
	}
}
