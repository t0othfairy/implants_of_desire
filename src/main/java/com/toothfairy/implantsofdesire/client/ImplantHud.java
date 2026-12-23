package com.toothfairy.implantsofdesire.client;

import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

final class ImplantHud {
	private static int shownHeat;
	private static long changedAt;

	static void render(GuiGraphics graphics, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.options.hideGui) {
			return;
		}
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();

		// Red flash at the screen sides, visible in first person.
		float dodge = ClientState.dodgeProgress(client.player.getUUID());
		if (dodge >= 0) {
			int color = (int) (110 * (1.0F - dodge)) << 24 | 0x90000C;
			graphics.fill(0, 0, width / 12, height, color);
			graphics.fill(width - width / 12, 0, width, height, color);
		}

		int heat = Mth.ceil(ClientState.heat(client.player.getUUID()));
		if (heat != shownHeat) {
			shownHeat = heat;
			changedAt = Util.getMillis();
		}
		if (changedAt == 0 || Util.getMillis() - changedAt > 5000) {
			return;
		}
		float fill = Mth.clamp(heat / 100.0F, 0.0F, 1.0F);
		int x = width - 100;
		int y = height - 14;
		graphics.fill(x - 1, y - 1, x + 91, y + 7, 0xC0000000);
		graphics.fill(x, y, x + Math.round(90 * fill), y + 6, 0xFF000000 | Mth.hsvToRgb((1.0F - fill) / 3.0F, 1.0F, 1.0F));
		graphics.drawString(client.font, Component.translatable("hud.implants_of_desire.heat").append(" " + heat + "/100"),
				x, y - 11, 0xFFFFFFFF);
	}
}
