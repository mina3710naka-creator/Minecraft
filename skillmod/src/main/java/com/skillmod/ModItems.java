package com.skillmod;

import com.skillmod.SkillMod;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/**
 * MOD縺ｮ繧｢繧､繝・Β逋ｻ骭ｲ縲・ */
public final class ModItems {

	public static final Item SKILL_BOOK = registerSkillBook();

	private static Item registerSkillBook() {
		Identifier id = Identifier.fromNamespaceAndPath(SkillMod.MOD_ID, "skill_book");
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		Item.Properties props = new Item.Properties()
				.setId(key)
				.stacksTo(1)
				.rarity(Rarity.RARE);
		return Registry.register(BuiltInRegistries.ITEM, key, new SkillBookItem(props));
	}

	public static final ResourceKey<CreativeModeTab> TAB = ResourceKey.create(
			Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(SkillMod.MOD_ID, "tab"));

	public static void init() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB, FabricCreativeModeTab.builder()
				.title(Component.literal("繧ｭ繝｣繝ｩ謚MOD"))
				.icon(() -> new ItemStack(SKILL_BOOK))
				.displayItems((params, output) -> output.accept(SKILL_BOOK))
				.build());
	}
}
