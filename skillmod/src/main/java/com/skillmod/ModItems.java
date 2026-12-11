package com.skillmod;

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
 * MODのアイテム登録。
 */
public final class ModItems {

	public static final Item SKILL_BOOK = registerBook("skill_book", null);
	public static final Item ONEPIECE_BOOK = registerBook("onepiece_book", SkillCharacter.ANIME_ONEPIECE);
	public static final Item DRAGONBALL_BOOK = registerBook("dragonball_book", SkillCharacter.ANIME_DRAGONBALL);
	public static final Item KIMETSU_BOOK = registerBook("kimetsu_book", SkillCharacter.ANIME_KIMETSU);
	public static final Item JUJUTSU_BOOK = registerBook("jujutsu_book", SkillCharacter.ANIME_JUJUTSU);

	private static Item registerBook(String name, String animeFilter) {
		Identifier id = Identifier.fromNamespaceAndPath(SkillMod.MOD_ID, name);
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		Item.Properties props = new Item.Properties()
				.setId(key)
				.stacksTo(1)
				.rarity(Rarity.RARE);
		return Registry.register(BuiltInRegistries.ITEM, key, new SkillBookItem(props, animeFilter));
	}

	public static final ResourceKey<CreativeModeTab> TAB = ResourceKey.create(
			Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(SkillMod.MOD_ID, "tab"));

	public static void init() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB, FabricCreativeModeTab.builder()
				.title(Component.literal("キャラ技MOD"))
				.icon(() -> new ItemStack(SKILL_BOOK))
				.displayItems((params, output) -> {
					output.accept(SKILL_BOOK);
					output.accept(ONEPIECE_BOOK);
					output.accept(DRAGONBALL_BOOK);
					output.accept(KIMETSU_BOOK);
					output.accept(JUJUTSU_BOOK);
				})
				.build());
	}
}
