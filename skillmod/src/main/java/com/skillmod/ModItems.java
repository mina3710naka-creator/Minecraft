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
 * MODのアイテム登録（全アニメ・アニメ別・キャラ別の技の書）。
 */
public final class ModItems {

	public static final Item SKILL_BOOK = registerBook("skill_book", null, null);

	public static final Item ONEPIECE_BOOK = registerBook("onepiece_book", SkillCharacter.ANIME_ONEPIECE, null);
	public static final Item DRAGONBALL_BOOK = registerBook("dragonball_book", SkillCharacter.ANIME_DRAGONBALL, null);
	public static final Item KIMETSU_BOOK = registerBook("kimetsu_book", SkillCharacter.ANIME_KIMETSU, null);
	public static final Item JUJUTSU_BOOK = registerBook("jujutsu_book", SkillCharacter.ANIME_JUJUTSU, null);

	public static final Item LUFFY_BOOK = registerBook("luffy_book", null, SkillCharacter.LUFFY.id());
	public static final Item ZORO_BOOK = registerBook("zoro_book", null, SkillCharacter.ZORO.id());
	public static final Item SANJI_BOOK = registerBook("sanji_book", null, SkillCharacter.SANJI.id());
	public static final Item GOKU_BOOK = registerBook("goku_book", null, SkillCharacter.GOKU.id());
	public static final Item TANJIRO_BOOK = registerBook("tanjiro_book", null, SkillCharacter.TANJIRO.id());
	public static final Item ZENITSU_BOOK = registerBook("zenitsu_book", null, SkillCharacter.ZENITSU.id());
	public static final Item GOJO_BOOK = registerBook("gojo_book", null, SkillCharacter.GOJO.id());
	public static final Item ITADORI_BOOK = registerBook("itadori_book", null, SkillCharacter.ITADORI.id());
	public static final Item SUKUNA_BOOK = registerBook("sukuna_book", null, SkillCharacter.SUKUNA.id());

	public static final Item NICHIRIN_TANJIRO = registerKatana("nichirin_tanjiro", SkillCharacter.TANJIRO.id(), 7.0F);
	public static final Item NICHIRIN_ZENITSU = registerKatana("nichirin_zenitsu", SkillCharacter.ZENITSU.id(), 7.0F);
	public static final Item ZORO_WADO = registerKatana("zoro_wado", SkillCharacter.ZORO.id(), 7.5F);
	public static final Item ZORO_ENMA = registerKatana("zoro_enma", SkillCharacter.ZORO.id(), 8.5F);

	private static Item registerKatana(String name, String characterFilter, float attackDamage) {
		Identifier id = Identifier.fromNamespaceAndPath(SkillMod.MOD_ID, name);
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		Item.Properties props = new Item.Properties()
				.setId(key)
				.stacksTo(1)
				.rarity(Rarity.EPIC)
				.sword(net.minecraft.world.item.ToolMaterial.DIAMOND, attackDamage - 4.0F, -2.2F);
		return Registry.register(BuiltInRegistries.ITEM, key, new SkillBookItem(props, null, characterFilter));
	}

	private static Item registerBook(String name, String animeFilter, String characterFilter) {
		Identifier id = Identifier.fromNamespaceAndPath(SkillMod.MOD_ID, name);
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		Item.Properties props = new Item.Properties()
				.setId(key)
				.stacksTo(1)
				.rarity(Rarity.RARE);
		return Registry.register(BuiltInRegistries.ITEM, key, new SkillBookItem(props, animeFilter, characterFilter));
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
					output.accept(LUFFY_BOOK);
					output.accept(ZORO_BOOK);
					output.accept(SANJI_BOOK);
					output.accept(GOKU_BOOK);
					output.accept(TANJIRO_BOOK);
					output.accept(ZENITSU_BOOK);
					output.accept(GOJO_BOOK);
					output.accept(ITADORI_BOOK);
					output.accept(SUKUNA_BOOK);
					output.accept(NICHIRIN_TANJIRO);
					output.accept(NICHIRIN_ZENITSU);
					output.accept(ZORO_WADO);
					output.accept(ZORO_ENMA);
				})
				.build());
	}
}
