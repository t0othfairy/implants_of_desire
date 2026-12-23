package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Stats;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.sounds.SoundEvents;
import com.toothfairy.implantsofdesire.Network;

final class ImplantHud {
	private static int shownHeat;
	private static long changedAt;
	private static long ringAt;

	static void render(GuiGraphics graphics, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.options.hideGui) {
			return;
		}
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();

		PsychosisGlitch.render(graphics, ClientState.humanity(client.player.getUUID()));
		float dodge = ClientState.dodgeProgress(client.player.getUUID());
		if (dodge >= 0) {
			renderDodge(graphics, width, height, dodge);
		}

		Network.Social social = ClientState.social(client.player.getUUID());
		if (social != null && social.call() != 0) {
			String[] names = {"incoming", "outgoing", "active"};
			int[] colors = {0xFFFF9B37, 0xFFF2FF00, 0xFF35D1C5};
			int call = Math.floorMod(social.call() - 1, 3);
			Component text = Component.translatable("hud.implants_of_desire." + names[call], social.other());
			if (call == 0) {
				text = text.copy().append(" [").append(ImplantsOfDesireClient.radialKey.getTranslatedKeyMessage()).append("]");
				if (Util.getMillis() - ringAt > 2000) {
					ringAt = Util.getMillis();
					client.player.playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 0.7F, 1.4F);
				}
			}
			graphics.drawCenteredString(client.font, text, width / 2, 12, colors[call]);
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
		float fill = Mth.clamp(heat / max, 0.0F, 1.0F);
		int x = width - 100;
		int y = height - 14;
		graphics.fill(x - 1, y - 1, x + 91, y + 7, 0xC0000000);
		graphics.fill(x, y, x + Math.round(90 * fill), y + 6, 0xFF000000 | Mth.hsvToRgb((1.0F - fill) / 3.0F, 1.0F, 1.0F));
		graphics.drawString(client.font, Component.translatable("hud.implants_of_desire.heat").append(" " + heat + "/" + (int) max),
				x, y - 11, 0xFFFFFFFF);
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
