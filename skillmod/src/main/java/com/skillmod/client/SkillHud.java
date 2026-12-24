package com.skillmod.client;

import java.util.List;

import com.skillmod.SkillBookData;
import com.skillmod.SkillDefinition;
import com.skillmod.SkillRegistry;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * 技の書や刀を持っているときに画面左下に表示するスタイリッシュなスキルHUD。
 */
public final class SkillHud {

	private static String cutinName = "";
	private static int cutinColor = 0xFFFFFFFF;
	private static int cutinTicks = 0;

	public static void triggerCutin(String skillId) {
		SkillDefinition def = SkillRegistry.getSkill(skillId);
		if (def != null) {
			cutinName = def.displayName();
			cutinColor = def.character().themeColor();
			cutinTicks = 28;
		}
	}

	public static void tickCutin() {
		if (cutinTicks > 0) cutinTicks--;
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.screen() != null) {
			return;
		}
		var book = SkillBookData.findHeldBook(mc.player);
		if (book.isEmpty()) {
			return;
		}

		List<String> equipped = SkillBookData.getUnlocked(book);
		String selected = SkillBookData.getSelected(book);

		int screenW = mc.getWindow().getGuiScaledWidth();
		int screenH = mc.getWindow().getGuiScaledHeight();

		// 技名カットイン演出（画面中央上部）
		if (cutinTicks > 0 && !cutinName.isEmpty()) {
			int alpha = cutinTicks < 8 ? (int) (255 * (cutinTicks / 8.0F)) : 255;
			int bgCol = (Math.min(180, alpha) << 24) | 0x0D0D12;
			int barCol = (alpha << 24) | (cutinColor & 0x00FFFFFF);
			int textCol = (alpha << 24) | 0xFFFFFF;
			int cy = screenH / 4;
			g.fill(screenW / 2 - 110, cy - 14, screenW / 2 + 110, cy + 14, bgCol);
			g.fill(screenW / 2 - 110, cy - 14, screenW / 2 - 106, cy + 14, barCol);
			g.fill(screenW / 2 + 106, cy - 14, screenW / 2 + 110, cy + 14, barCol);
			g.centeredText(mc.font, "§l" + cutinName, screenW / 2, cy - 4, textCol);
		}
		int x = 10;
		int y = screenH - 58;
		int boxW = 190;
		int boxH = 48;

		SkillDefinition selSkill = SkillRegistry.getSkill(selected);
		int accent = selSkill != null ? selSkill.character().themeColor() : 0xFF90A4AE;

		// 背景とアクセントライン
		g.fill(x - 2, y - 2, x + boxW + 2, y + boxH + 2, 0xCC111116);
		g.fill(x - 2, y - 2, x + 2, y + boxH + 2, accent);

		if (selSkill != null) {
			long now = mc.level != null ? mc.level.getGameTime() : 0;
			long cdRemain = Math.max(0, ClientSkillState.COOLDOWN_END_TICK - now);
			String cdText = cdRemain > 0 ? " §c[CD " + String.format("%.1f", cdRemain / 20.0) + "s]" : " §a[READY]";
			g.text(mc.font, "§l" + selSkill.displayName() + cdText, x + 8, y + 4, 0xFFFFFFFF, true);

			long g2 = Math.max(0, ClientSkillState.GEAR2_END_TICK - now);
			long dj = Math.max(0, ClientSkillState.DIABLE_END_TICK - now);
			String buff = g2 > 0 ? " §cギア2:" + (g2 / 20) + "s" : (dj > 0 ? " §6悪魔風脚:" + (dj / 20) + "s" : "");
			g.text(mc.font, "§7" + selSkill.character().displayName() + buff, x + 8, y + 16, 0xFFCCCCCC, false);
		} else {
			g.text(mc.font, "§7技がセットされていません", x + 8, y + 6, 0xFFAAAAAA, false);
			g.text(mc.font, "§8右クリックでメニューを開く", x + 8, y + 18, 0xFF888888, false);
		}

		// 下段: セット中の6スロットインジケータ
		int slotX = x + 8;
		int slotY = y + 30;
		for (int i = 0; i < SkillBookData.MAX_SKILLS; i++) {
			boolean has = i < equipped.size();
			boolean isSel = has && equipped.get(i).equals(selected);
			int bg = isSel ? accent : (has ? 0xFF37474F : 0xFF1C1C22);
			g.fill(slotX, slotY, slotX + 24, slotY + 12, bg);
			String num = String.valueOf(i + 1);
			g.text(mc.font, (isSel ? "§f§l" : "§7") + num, slotX + 9, slotY + 2, 0xFFFFFFFF, false);
			slotX += 28;
		}
	}
}
