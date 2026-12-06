package com.skillmod.client;

import java.util.List;

import com.skillmod.SkillNet;
import com.skillmod.SkillCharacter;
import com.skillmod.SkillCost;
import com.skillmod.SkillDefinition;
import com.skillmod.SkillRegistry;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * 縲梧橿縺ｮ譖ｸ縲阪・GUI逕ｻ髱｢縲ゅく繝｣繝ｩ繧ｯ繧ｿ繝ｼ縺ｨ謚繧帝∈縺ｳ縲∵攝譁吶ｒ謇輔▲縺ｦ逋ｻ骭ｲ繝ｻ驕ｸ謚槭〒縺阪ｋ縲・ */
public class SkillBookScreen extends Screen {

	private String selectedCharId = SkillCharacter.LUFFY.id();

	public SkillBookScreen() {
		super(Component.literal("謚縺ｮ譖ｸ"));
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

		// 蟾ｦ蛛ｴ: 繧ｭ繝｣繝ｩ繧ｯ繧ｿ繝ｼ驕ｸ謚槭・繧ｿ繝ｳ
		int charY = top + 34;
		for (SkillCharacter ch : SkillRegistry.getCharacters()) {
			boolean active = ch.id().equals(selectedCharId);
			String label = (active ? "笆ｶ " : "") + ch.displayName();
			this.addRenderableWidget(Button.builder(Component.literal(label), btn -> {
				selectedCharId = ch.id();
				refresh();
			}).bounds(left + 10, charY, 105, 22).build());
			charY += 26;
		}

		// 蜿ｳ蛛ｴ: 謚縺斐→縺ｮ逋ｻ骭ｲ/驕ｸ謚槭・繧ｿ繝ｳ
		List<SkillDefinition> skills = SkillRegistry.getSkillsForCharacter(selectedCharId);
		int skillY = top + 34;
		boolean isCreative = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative();

		for (SkillDefinition skill : skills) {
			boolean unlocked = ClientSkillState.isUnlocked(skill.id());
			boolean selected = ClientSkillState.isSelected(skill.id());

			if (!unlocked) {
				String btnText = isCreative ? "辟｡譁吶〒逋ｻ骭ｲ (繧ｯ繝ｪ繧ｨ)" : "譚先侭繧呈鴛縺｣縺ｦ逋ｻ骭ｲ";
				this.addRenderableWidget(Button.builder(Component.literal(btnText), btn -> {
					ClientPlayNetworking.send(new SkillNet.UnlockSkillPayload(skill.id()));
				}).bounds(left + 130, skillY + 58, 130, 20).build());
			} else if (selected) {
				Button b = Button.builder(Component.literal("笘・驕ｸ謚樔ｸｭ"), btn -> {})
						.bounds(left + 130, skillY + 58, 100, 20).build();
				b.active = false;
				this.addRenderableWidget(b);
			} else {
				this.addRenderableWidget(Button.builder(Component.literal("縺薙・謚繧帝∈謚・), btn -> {
					ClientPlayNetworking.send(new SkillNet.SelectSkillPayload(skill.id()));
				}).bounds(left + 130, skillY + 58, 100, 20).build());
			}
			skillY += 90;
		}

		// 髢峨§繧九・繧ｿ繝ｳ
		this.addRenderableWidget(Button.builder(Component.literal("髢峨§繧・), btn -> this.onClose())
				.bounds(left + panelW - 70, top + panelH - 28, 60, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		int panelW = 360;
		int panelH = 210;
		int left = (this.width - panelW) / 2;
		int top = (this.height - panelH) / 2;

		// 閭梧勹繝代ロ繝ｫ・域悽鬚ｨ縺ｮ關ｽ縺｡逹縺・◆濶ｲ・・		g.fill(left - 2, top - 2, left + panelW + 2, top + panelH + 2, 0xFF3E2723);
		g.fill(left, top, left + panelW, top + panelH, 0xFFEFEBE9);
		g.fill(left + 120, top + 28, left + 121, top + panelH - 10, 0xFFBDBDBD);

		// 繧ｿ繧､繝医Ν
		g.text(this.font, "ﾂｧl謚縺ｮ譖ｸ - 繧ｭ繝｣繝ｩ繧ｯ繧ｿ繝ｼ繧ｹ繧ｭ繝ｫ", left + 12, top + 10, 0xFF3E2723, false);

		// 謚縺ｮ隧ｳ邏ｰ謠冗判
		List<SkillDefinition> skills = SkillRegistry.getSkillsForCharacter(selectedCharId);
		int skillY = top + 34;
		boolean isCreative = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative();

		for (SkillDefinition skill : skills) {
			g.fill(left + 126, skillY - 2, left + panelW - 10, skillY + 82, 0xFFD7CCC8);
			g.text(this.font, "ﾂｧl" + skill.displayName(), left + 132, skillY + 4, 0xFF1A1A1A, false);
			g.textWithWordWrap(this.font, Component.literal(skill.description()), left + 132, skillY + 16, panelW - 148, 0xFF424242);

			if (!ClientSkillState.isUnlocked(skill.id())) {
				if (isCreative) {
					g.text(this.font, "ﾂｧ2繧ｯ繝ｪ繧ｨ繧､繝・ぅ繝・ 辟｡譁咏匳骭ｲ蜿ｯ閭ｽ", left + 132, skillY + 40, 0xFF2E7D32, false);
				} else {
					g.text(this.font, "蠢・ｦ∵攝譁・", left + 132, skillY + 40, 0xFF5D4037, false);
					int itemX = left + 185;
					for (SkillCost cost : skill.costs()) {
						ItemStack stack = cost.toStack();
						g.item(stack, itemX, skillY + 35);
						g.text(this.font, "x" + cost.count(), itemX + 16, skillY + 40, 0xFF1A1A1A, false);
						itemX += 38;
					}
				}
			} else {
				g.text(this.font, "ﾂｧ2逋ｻ骭ｲ貂医∩・亥承繧ｯ繝ｪ繝・け縺ｧ逋ｺ蜍募庄閭ｽ・・, left + 132, skillY + 40, 0xFF2E7D32, false);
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
