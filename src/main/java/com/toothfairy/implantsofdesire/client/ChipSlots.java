package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public final class ChipSlots {
	private static final ResourceLocation SPRITE = ImplantsOfDesire.id("textures/gui/chip_slot.png");

	public static void render(GuiGraphics graphics, int left, int top) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || !ClientState.slots(client.player.getUUID()).contains("chip_slot")) {
			return;
		}
		for (int i = 0; i < 2; i++) {
			graphics.blit(SPRITE, left + 130 + i * 10, top + 62, 0, 0, 16, 16, 16, 16);
		}
	}
}
