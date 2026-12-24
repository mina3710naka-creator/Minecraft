package com.skillmod.client;

import java.util.List;

import com.skillmod.SkillCharacter;
import com.skillmod.SkillCost;
import com.skillmod.SkillDefinition;
import com.skillmod.SkillNet;
import com.skillmod.SkillRegistry;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * 「技の書」のGUI画面。キャラクターと技を選び、材料を払って登録・選択できる。
 */
public class SkillBookScreen extends Screen {

	private final String animeFilter;
	private final String characterFilter;
	private String selectedCharId;
	private int skillPage = 0;
	private static final int SKILLS_PER_PAGE = 2;

	public SkillBookScreen(String animeFilter, String characterFilter) {
		super(Component.literal("技の書"));
		this.animeFilter = animeFilter == null ? "" : animeFilter;
		this.characterFilter = characterFilter == null ? "" : characterFilter;
		this.selectedCharId = findFirstCharId();
	}

	private String findFirstCharId() {
		if (!characterFilter.isEmpty()) {
			return characterFilter;
		}
		for (SkillCharacter ch : SkillRegistry.getCharacters()) {
			if (animeFilter.isEmpty() || ch.anime().equals(animeFilter)) {
				return ch.id();
			}
		}
		return SkillCharacter.LUFFY.id();
	}

	@Override
	protected void init() {
		rebuildWidgetsList();
	}

	public void refresh() {
		this.clearWidgets();
		rebuildWidgetsList();
	}

	private void rebuildWidgetsList() {
		int panelW = 380;
		int panelH = 230;
		int left = (this.width - panelW) / 2;
		int top = (this.height - panelH) / 2;

		int charY = top + 30;
		for (SkillCharacter ch : SkillRegistry.getCharacters()) {
			if (!characterFilter.isEmpty() && !ch.id().equals(characterFilter)) {
				continue;
			}
			if (!animeFilter.isEmpty() && !ch.anime().equals(animeFilter)) {
				continue;
			}
			boolean active = ch.id().equals(selectedCharId);
			String label = (active ? "▶ " : "") + ch.displayName();
			this.addRenderableWidget(Button.builder(Component.literal(label), btn -> {
				selectedCharId = ch.id();
				skillPage = 0;
				refresh();
			}).bounds(left + 10, charY, 110, 20).build());
			charY += 23;
		}

		List<SkillDefinition> skills = SkillRegistry.getSkillsForCharacter(selectedCharId);
		int maxPage = Math.max(0, (skills.size() - 1) / SKILLS_PER_PAGE);
		if (skillPage > maxPage) skillPage = maxPage;

		int startIdx = skillPage * SKILLS_PER_PAGE;
		int endIdx = Math.min(skills.size(), startIdx + SKILLS_PER_PAGE);
		int skillY = top + 30;
		boolean isCreative = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative();

		for (int i = startIdx; i < endIdx; i++) {
			SkillDefinition skill = skills.get(i);
			boolean unlocked = ClientSkillState.isUnlocked(skill.id());
			boolean equipped = ClientSkillState.isEquipped(skill.id());

			if (!unlocked) {
				String btnText = isCreative ? "無料で登録 (クリエ)" : "材料を払って登録";
				this.addRenderableWidget(Button.builder(Component.literal(btnText), btn -> {
					ClientPlayNetworking.send(new SkillNet.UnlockSkillPayload(skill.id()));
				}).bounds(left + 130, skillY + 58, 130, 20).build());
			} else if (equipped) {
				this.addRenderableWidget(Button.builder(Component.literal("★ セット解除"), btn -> {
					ClientPlayNetworking.send(new SkillNet.SelectSkillPayload(skill.id()));
				}).bounds(left + 130, skillY + 58, 100, 20).build());
			} else {
				this.addRenderableWidget(Button.builder(Component.literal("この本にセット"), btn -> {
					ClientPlayNetworking.send(new SkillNet.SelectSkillPayload(skill.id()));
				}).bounds(left + 130, skillY + 58, 110, 20).build());
			}
			skillY += 90;
		}

		// 下部: セット中の6スロット直接表示（クリックで解除）
		int slotX = left + 10;
		int slotY = top + panelH - 52;
		int idx = 0;
		for (String eqId : ClientSkillState.EQUIPPED_SKILLS) {
			if (idx >= 6) break;
			SkillDefinition eq = SkillRegistry.getSkill(eqId);
			String sName = eq != null ? eq.displayName() : eqId;
			if (sName.length() > 6) sName = sName.substring(0, 6);
			this.addRenderableWidget(Button.builder(Component.literal("× " + sName), btn -> {
				ClientPlayNetworking.send(new SkillNet.SelectSkillPayload(eqId));
			}).bounds(slotX, slotY, 58, 18).build());
			slotX += 60;
			idx++;
		}

		if (skillPage > 0) {
			this.addRenderableWidget(Button.builder(Component.literal("< 前へ"), btn -> {
				skillPage--;
				refresh();
			}).bounds(left + 130, top + panelH - 28, 55, 20).build());
		}
		if (skillPage < maxPage) {
			this.addRenderableWidget(Button.builder(Component.literal("次へ >"), btn -> {
				skillPage++;
				refresh();
			}).bounds(left + 190, top + panelH - 28, 55, 20).build());
		}

		this.addRenderableWidget(Button.builder(Component.literal("閉じる"), btn -> this.onClose())
				.bounds(left + panelW - 70, top + panelH - 28, 60, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		int panelW = 380;
		int panelH = 230;
		int left = (this.width - panelW) / 2;
		int top = (this.height - panelH) / 2;

		g.fill(left - 2, top - 2, left + panelW + 2, top + panelH + 2, 0xFF3E2723);
		g.fill(left, top, left + panelW, top + panelH, 0xFFEFEBE9);
		g.fill(left + 124, top + 28, left + 125, top + panelH - 10, 0xFFBDBDBD);

		g.text(this.font, "§l技の書 - キャラクタースキル", left + 12, top + 10, 0xFF3E2723, false);
		g.text(this.font, "§8セット: " + ClientSkillState.EQUIPPED_SKILLS.size() + " / 6", left + panelW - 85, top + 10, 0xFF5D4037, false);

		List<SkillDefinition> skills = SkillRegistry.getSkillsForCharacter(selectedCharId);
		int startIdx = skillPage * SKILLS_PER_PAGE;
		int endIdx = Math.min(skills.size(), startIdx + SKILLS_PER_PAGE);
		int skillY = top + 30;
		boolean isCreative = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative();

		for (int i = startIdx; i < endIdx; i++) {
			SkillDefinition skill = skills.get(i);
			g.fill(left + 126, skillY - 2, left + panelW - 10, skillY + 82, 0xFFD7CCC8);
			g.text(this.font, "§l" + skill.displayName(), left + 132, skillY + 4, 0xFF1A1A1A, false);
			g.textWithWordWrap(this.font, Component.literal(skill.description()), left + 132, skillY + 16, panelW - 148, 0xFF424242);

			if (!ClientSkillState.isUnlocked(skill.id())) {
				if (isCreative) {
					g.text(this.font, "§2クリエイティブ: 無料登録可能", left + 132, skillY + 40, 0xFF2E7D32, false);
				} else {
					g.text(this.font, "必要材料:", left + 132, skillY + 40, 0xFF5D4037, false);
					int itemX = left + 185;
					for (SkillCost cost : skill.costs()) {
						ItemStack stack = cost.toStack();
						g.item(stack, itemX, skillY + 35);
						g.text(this.font, "x" + cost.count(), itemX + 16, skillY + 40, 0xFF1A1A1A, false);
						itemX += 38;
					}
				}
			} else {
				g.text(this.font, "§2登録済み（右クリックで発動可能）", left + 132, skillY + 40, 0xFF2E7D32, false);
			}

			skillY += 90;
		}

		super.extractRenderState(g, mouseX, mouseY, partialTick);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
