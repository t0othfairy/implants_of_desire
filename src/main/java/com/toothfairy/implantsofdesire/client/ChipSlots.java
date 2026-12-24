package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Chips;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Draws the frames of the chip slots; the slots themselves belong to the inventory menu. */
public final class ChipSlots {
	private static final ResourceLocation HINT = ImplantsOfDesire.id("textures/gui/chip_slot.png");

	public static void render(GuiGraphics graphics, int left, int top) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || !ClientState.slots(client.player.getUUID()).contains("chip_slot")) {
			return;
		}
		for (int i = 0; i < Chips.COUNT; i++) {
			int x = left + Chips.X + i * 18;
			int y = top + Chips.Y;
			// The same look as a vanilla slot.
			graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFFFFFFFF);
			graphics.fill(x - 1, y - 1, x + 16, y + 16, 0xFF373737);
			graphics.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
			if (client.player.inventoryMenu.slots.stream().noneMatch(slot -> slot.x == x - left && slot.y == y - top && slot.hasItem())) {
				graphics.blit(HINT, x, y, 0, 0, 16, 16, 16, 16);
			}
		}
	}
}
