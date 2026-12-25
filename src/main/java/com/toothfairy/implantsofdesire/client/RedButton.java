package com.toothfairy.implantsofdesire.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class RedButton extends Button {
	/** A chosen tab stays lit. */
	public boolean lit;

	public RedButton(int x, int y, int width, int height, Component text, OnPress press) {
		super(x, y, width, height, text, press, DEFAULT_NARRATION);
	}

	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		boolean bright = lit || isHovered();
		Bars.frame(graphics, getX(), getY(), getWidth(), getHeight(), bright ? 0xFFFF8090 : Bars.FRAME);
		if (bright) {
			graphics.fill(getX() + 2, getY() + 2, getX() + getWidth() - 2, getY() + getHeight() - 2, 0x60FF2038);
		}
		graphics.drawCenteredString(Minecraft.getInstance().font, getMessage(), getX() + getWidth() / 2,
				getY() + (getHeight() - 8) / 2, bright ? 0xFFFFFFFF : 0xFFFF4055);
	}
}
