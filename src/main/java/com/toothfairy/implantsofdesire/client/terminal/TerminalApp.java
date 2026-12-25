package com.toothfairy.implantsofdesire.client.terminal;

import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** One application of the Cyber Terminal. Add new ones with TerminalApps.register. */
public interface TerminalApp {
	String id();

	default Component title() {
		return Component.translatable("app.implants_of_desire." + id());
	}

	default ResourceLocation icon() {
		return ImplantsOfDesire.id("textures/gui/apps/" + id() + ".png");
	}

	/** Adds buttons and text fields for the area; called again whenever the server's data changes. */
	default void build(TerminalScreen screen, int x, int y, int width, int height) {
	}

	default void render(GuiGraphics graphics, int x, int y, int width, int height, int mouseX, int mouseY) {
		graphics.drawCenteredString(Minecraft.getInstance().font,
				Component.translatable("screen.implants_of_desire.soon"), x + width / 2, y + height / 2 - 4, 0xFF906068);
	}

	default void click(int x, int y, int width, int height, double mouseX, double mouseY) {
	}

	/** Some tiles act at once instead of opening a page. */
	default boolean launch(TerminalScreen screen) {
		return false;
	}
}
