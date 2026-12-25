package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Stats;
import com.mojang.blaze3d.systems.RenderSystem;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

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

		Jumps.renderCharge(graphics);
		ScriptMode.renderHud(graphics);
		int call = ClientState.callState();
		if (call != 0) {
			int color = call == 1 ? 0xFFFF9B37 : call == 2 ? 0xFFF2FF00 : 0xFF35D1C5;
			String names = ClientState.net().call.stream().map(entry -> (entry.speaking ? "♪ " : "") + entry.name)
					.collect(java.util.stream.Collectors.joining(", "));
			graphics.drawCenteredString(client.font, Component.translatable("app.implants_of_desire.calls")
					.append(": " + names), width / 2, 12, color);
			if (call == 1 && net.minecraft.Util.getMillis() - ringAt > 2000) {
				ringAt = net.minecraft.Util.getMillis();
				client.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), 0.7F, 1.4F);
			}
		}
		float upload = ClientState.upload();
		if (upload >= 0) {
			int left = width / 2 - 40;
			Bars.draw(graphics, left, height / 2 + 22, 80, 8, 16, upload, i -> 0xFF35D1C5);
			graphics.drawCenteredString(client.font, Component.translatable("hud.implants_of_desire.upload"),
					width / 2, height / 2 + 33, 0xFF35D1C5);
		}
		if (ClientState.forcedPsychosis()) {
			// Third stage: the screen never settles and stays tinted.
			graphics.fill(0, 0, width, height, 0x30900010);
			if (net.minecraft.Util.getMillis() % 1500 < 40) {
				PsychosisGlitch.trigger();
			}
		}
		PsychosisGlitch.render(graphics, ClientState.forcedPsychosis() ? -100 : ClientState.humanity(client.player.getUUID()));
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
		renderIcons(graphics, client, height);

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

	/** Small icons at the bottom left: working implants are bright, recharging ones fill up from below. */
	private static void renderIcons(GuiGraphics graphics, Minecraft client, int height) {
		List<String> slots = ClientState.slots(client.player.getUUID());
		int x = 4;
		int y = height - 20;
		if (ClientState.camo(client.player.getUUID())) {
			icon(graphics, "optical_camo", x, y, 0, 0.8F);
			x += 19;
		}
		if (ClientState.silent(client.player.getUUID())) {
			icon(graphics, "silent_panel", x, y, 0, 0.8F);
			x += 19;
		}
		for (Map.Entry<String, long[]> entry : ClientState.recharging().entrySet()) {
			long left = entry.getValue()[0] - client.level.getGameTime();
			if (left <= 0 || !slots.contains(entry.getKey())) {
				continue;
			}
			float done = 1.0F - Math.min(1.0F, left / (float) entry.getValue()[1]);
			icon(graphics, entry.getKey(), x, y, 0, 0.25F);
			icon(graphics, entry.getKey(), x, y, 16 - Math.round(16 * done), 0.7F);
			x += 19;
		}
	}

	/** Draws the item's picture from the given row down. */
	private static void icon(GuiGraphics graphics, String implant, int x, int y, int from, float alpha) {
		if (from >= 16) {
			return;
		}
		RenderSystem.enableBlend();
		graphics.setColor(1.0F, 1.0F, 1.0F, alpha);
		graphics.blit(ImplantsOfDesire.id("textures/item/" + implant + ".png"), x, y + from, 0, from, 16, 16 - from, 16, 16);
		graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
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
