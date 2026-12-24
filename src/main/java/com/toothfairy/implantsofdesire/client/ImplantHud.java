package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Stats;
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

		Jumps.renderCharge(graphics);
		PsychosisGlitch.render(graphics, ClientState.humanity(client.player.getUUID()));
		float dodge = ClientState.dodgeProgress(client.player.getUUID());
		if (dodge >= 0) {
			renderDodge(graphics, width, height, dodge);
		}

		// A thin frame while time is slowed: red for the user, cold for those caught in it.
		boolean fast = ClientState.accelerating(client.player.getUUID());
		if (fast || ClientState.slowed(client.player)) {
			for (int i = 0; i < 10; i++) {
				int color = (90 - i * 9) << 24 | (fast ? 0xC00820 : 0x3050A0);
				graphics.fill(i * 3, i * 3, width - i * 3, i * 3 + 3, color);
				graphics.fill(i * 3, height - i * 3 - 3, width - i * 3, height - i * 3, color);
				graphics.fill(i * 3, i * 3 + 3, i * 3 + 3, height - i * 3 - 3, color);
				graphics.fill(width - i * 3 - 3, i * 3 + 3, width - i * 3, height - i * 3 - 3, color);
			}
		}
		int wait = ClientState.cooldownSeconds(client.player.getUUID());
		if (wait > 0 && ClientState.slots(client.player.getUUID()).contains("archon_accelerator")) {
			graphics.drawString(client.font, Component.translatable("message.implants_of_desire.archon_cooldown", wait),
					6, height - 24, 0xFFC06068);
		}
		if (ClientState.silent(client.player.getUUID())) {
			graphics.drawString(client.font, Component.translatable("hud.implants_of_desire.silent"), 6, height - 36, 0xFF909090);
		}
		if (ClientState.camo(client.player.getUUID())) {
			graphics.drawString(client.font, Component.translatable("hud.implants_of_desire.camo"), 6, height - 12, 0xFF8FE8E0);
		}

		int heat = Mth.ceil(ClientState.heat(client.player.getUUID()));
		if (heat != shownHeat) {
			shownHeat = heat;
			changedAt = Util.getMillis();
		}
		if (changedAt == 0 || Util.getMillis() - changedAt > 5000) {
			return;
		}
		float max = Stats.maxHeat(ClientState.slots(client.player.getUUID()));
		int x = width - 106;
		int y = height - 14;
		// Each bar has its own colour, from green on the left to red on the right.
		Bars.draw(graphics, x, y, 100, 10, 20, heat / max,
				i -> 0xFF000000 | Mth.hsvToRgb((1.0F - i / 19.0F) / 3.0F, 1.0F, 1.0F));
		graphics.drawString(client.font, Component.translatable("hud.implants_of_desire.heat").append(" " + heat + "/" + (int) max),
				x, y - 11, 0xFFFF8090);
	}

	/** Soft red edges and thin speed lines, visible in first person. */
	private static void renderDodge(GuiGraphics graphics, int width, int height, float progress) {
		float strength = (float) Math.sin(Math.PI * Math.min(1.0F, progress * 0.8F + 0.2F));
		int edge = Math.max(16, width / 7);
		for (int x = 0; x < edge; x += 2) {
			float near = 1.0F - x / (float) edge;
			int color = (int) (150 * strength * near * near) << 24 | 0x8A0010;
			graphics.fill(x, 0, x + 2, height, color);
			graphics.fill(width - x - 2, 0, width - x, height, color);
		}
		for (int i = 0; i < 14; i++) {
			int y = (i * 97 + 31) % Math.max(1, height);
			int length = edge / 2 + (i * 53) % edge;
			int move = (int) (progress * edge);
			int alpha = (int) (170 * strength) << 24;
			if (i % 2 == 0) {
				graphics.fill(move, y, move + length, y + 1, alpha | 0xFF2038);
			} else {
				graphics.fill(width - move - length, y, width - move, y + 1, alpha | 0x200004);
			}
		}
	}
}
