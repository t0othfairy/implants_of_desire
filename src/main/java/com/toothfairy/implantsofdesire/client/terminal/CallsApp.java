package com.toothfairy.implantsofdesire.client.terminal;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class CallsApp implements TerminalApp {
	@Override
	public String id() {
		return "calls";
	}

	@Override
	public void render(GuiGraphics graphics, int x, int y, int width, int height, int mouseX, int mouseY) {
		boolean voice = FabricLoader.getInstance().isModLoaded("voicechat")
				|| FabricLoader.getInstance().isModLoaded("plasmovoice");
		graphics.drawWordWrap(Minecraft.getInstance().font,
				Component.translatable(voice ? "screen.implants_of_desire.voice_yes" : "screen.implants_of_desire.voice_no"),
				x + 10, y + 20, width - 20, 0xFFFF8090);
	}
}
