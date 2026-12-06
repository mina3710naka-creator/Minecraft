package com.skillmod.item;

import com.skillmod.SkillMod;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/**
 * MODのアイテム登録。
 */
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

	public static void init() {
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> entries.accept(SKILL_BOOK));
	}
}
