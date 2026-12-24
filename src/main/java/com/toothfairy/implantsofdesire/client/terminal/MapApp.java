package com.toothfairy.implantsofdesire.client.terminal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** For now only where you are; the map itself comes later. */
final class MapApp implements TerminalApp {
	@Override
	public String id() {
		return "map";
	}

	@Override
	public void render(GuiGraphics graphics, int x, int y, int width, int height, int mouseX, int mouseY) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}
		graphics.drawCenteredString(client.font, Component.translatable("screen.implants_of_desire.position",
				client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ()),
				x + width / 2, y + height / 2 - 12, 0xFFFF8090);
		graphics.drawCenteredString(client.font, Component.translatable("screen.implants_of_desire.dimension",
				client.player.level().dimension().location().toString()), x + width / 2, y + height / 2 + 4, 0xFFC9A0A8);
	}
}
