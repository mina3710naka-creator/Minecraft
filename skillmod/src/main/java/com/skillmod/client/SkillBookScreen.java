package com.skillmod.client;

import java.util.List;

import com.skillmod.network.SkillNet;
import com.skillmod.skill.SkillCharacter;
import com.skillmod.skill.SkillCost;
import com.skillmod.skill.SkillDefinition;
import com.skillmod.skill.SkillRegistry;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * 「技の書」のGUI画面。キャラクターと技を選び、材料を払って登録・選択できる。
 */
public class SkillBookScreen extends Screen {

	private String selectedCharId = SkillCharacter.LUFFY.id();

	public SkillBookScreen() {
		super(Component.literal("技の書"));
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
		int panelW = 360;
		int panelH = 210;
		int left = (this.width - panelW) / 2;
		int top = (this.height - panelH) / 2;

		// 左側: キャラクター選択ボタン
		int charY = top + 34;
		for (SkillCharacter ch : SkillRegistry.getCharacters()) {
			boolean active = ch.id().equals(selectedCharId);
			String label = (active ? "▶ " : "") + ch.displayName();
			this.addRenderableWidget(Button.builder(Component.literal(label), btn -> {
				selectedCharId = ch.id();
				refresh();
			}).bounds(left + 10, charY, 105, 22).build());
			charY += 26;
		}

		// 右側: 技ごとの登録/選択ボタン
		List<SkillDefinition> skills = SkillRegistry.getSkillsForCharacter(selectedCharId);
		int skillY = top + 34;
		boolean isCreative = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative();

		for (SkillDefinition skill : skills) {
			boolean unlocked = ClientSkillState.isUnlocked(skill.id());
			boolean selected = ClientSkillState.isSelected(skill.id());

			if (!unlocked) {
				String btnText = isCreative ? "無料で登録 (クリエ)" : "材料を払って登録";
				this.addRenderableWidget(Button.builder(Component.literal(btnText), btn -> {
					ClientPlayNetworking.send(new SkillNet.UnlockSkillPayload(skill.id()));
				}).bounds(left + 130, skillY + 58, 130, 20).build());
			} else if (selected) {
				Button b = Button.builder(Component.literal("★ 選択中"), btn -> {})
						.bounds(left + 130, skillY + 58, 100, 20).build();
				b.active = false;
				this.addRenderableWidget(b);
			} else {
				this.addRenderableWidget(Button.builder(Component.literal("この技を選択"), btn -> {
					ClientPlayNetworking.send(new SkillNet.SelectSkillPayload(skill.id()));
				}).bounds(left + 130, skillY + 58, 100, 20).build());
			}
			skillY += 90;
		}

		// 閉じるボタン
		this.addRenderableWidget(Button.builder(Component.literal("閉じる"), btn -> this.onClose())
				.bounds(left + panelW - 70, top + panelH - 28, 60, 20).build());
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		int panelW = 360;
		int panelH = 210;
		int left = (this.width - panelW) / 2;
		int top = (this.height - panelH) / 2;

		// 背景パネル（本風の落ち着いた色）
		g.fill(left - 2, top - 2, left + panelW + 2, top + panelH + 2, 0xFF3E2723);
		g.fill(left, top, left + panelW, top + panelH, 0xFFEFEBE9);
		g.fill(left + 120, top + 28, left + 121, top + panelH - 10, 0xFFBDBDBD);

		// タイトル
		g.drawString(this.font, "§l技の書 - キャラクタースキル", left + 12, top + 10, 0xFF3E2723, false);

		// 技の詳細描画
		List<SkillDefinition> skills = SkillRegistry.getSkillsForCharacter(selectedCharId);
		int skillY = top + 34;
		boolean isCreative = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative();

		for (SkillDefinition skill : skills) {
			g.fill(left + 126, skillY - 2, left + panelW - 10, skillY + 82, 0xFFD7CCC8);
			g.drawString(this.font, "§l" + skill.displayName(), left + 132, skillY + 4, 0xFF1A1A1A, false);
			g.drawWordWrap(this.font, Component.literal(skill.description()), left + 132, skillY + 16, panelW - 148, 0xFF424242, false);

			if (!ClientSkillState.isUnlocked(skill.id())) {
				if (isCreative) {
					g.drawString(this.font, "§2クリエイティブ: 無料登録可能", left + 132, skillY + 40, 0xFF2E7D32, false);
				} else {
					g.drawString(this.font, "必要材料:", left + 132, skillY + 40, 0xFF5D4037, false);
					int itemX = left + 185;
					for (SkillCost cost : skill.costs()) {
						ItemStack stack = cost.toStack();
						g.renderItem(stack, itemX, skillY + 35);
						g.drawString(this.font, "x" + cost.count(), itemX + 16, skillY + 40, 0xFF1A1A1A, false);
						itemX += 38;
					}
				}
			} else {
				g.drawString(this.font, "§2登録済み（右クリックで発動可能）", left + 132, skillY + 40, 0xFF2E7D32, false);
			}

			skillY += 90;
		}

		super.render(g, mouseX, mouseY, partialTick);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
