package com.toothfairy.implantsofdesire.client.terminal;

import java.util.function.BiPredicate;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** The Cyber Terminal: a home screen of applications inside one window. */
public class TerminalScreen extends Screen {
	private static final int FRAME = 0xFFFF2A45;
	/** Tells whether a key press is the terminal key. */
	private final BiPredicate<Integer, Integer> isKey;
	private TerminalApp open;
	private int left;
	private int top;
	private int windowWidth;
	private int windowHeight;

	public TerminalScreen(BiPredicate<Integer, Integer> isKey) {
		super(Component.translatable("key.implants_of_desire.terminal"));
		this.isKey = isKey;
	}

	@Override
	protected void init() {
		windowWidth = Math.min(width - 16, 400);
		windowHeight = Math.min(height - 16, 230);
		left = (width - windowWidth) / 2;
		top = (height - windowHeight) / 2;
	}

	/** Position and size of one icon tile on the home screen: five in a row. */
	private int tileSize() {
		return Math.min((windowWidth - 30) / 5 - 6, (windowHeight - 50) / 2 - 14);
	}

	private int tileX(int index) {
		int cell = (windowWidth - 20) / 5;
		return left + 10 + index % 5 * cell + (cell - tileSize()) / 2;
	}

	private int tileY(int index) {
		int cell = (windowHeight - 28) / 2;
		return top + 24 + index / 5 * cell + (cell - tileSize() - 10) / 2;
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, 0xB0000000);
		graphics.fill(left, top, left + windowWidth, top + windowHeight, 0xF5100306);
		graphics.renderOutline(left, top, windowWidth, windowHeight, FRAME);
		graphics.fill(left, top + 20, left + windowWidth, top + 21, FRAME);
		graphics.fill(left + windowWidth - 60, top - 3, left + windowWidth - 12, top, FRAME);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, open == null ? title : open.title(), left + windowWidth / 2, top + 7, 0xFFFF4055);
		if (open != null) {
			graphics.drawString(font, Component.literal("< ").append(Component.translatable("screen.implants_of_desire.back")),
					left + 8, top + 7, mouseY < top + 20 && mouseX < left + 70 ? 0xFFFFFFFF : 0xFFFF8090);
			open.render(graphics, left, top + 22, windowWidth, windowHeight - 24, mouseX, mouseY);
		} else {
			int size = tileSize();
			for (int i = 0; i < TerminalApps.all().size() && i < 10; i++) {
				TerminalApp app = TerminalApps.all().get(i);
				int x = tileX(i);
				int y = tileY(i);
				boolean hover = mouseX >= x && mouseX < x + size && mouseY >= y && mouseY < y + size;
				graphics.blit(app.icon(), x, y, size, size, 0, 0, 64, 64, 64, 64);
				if (hover) {
					graphics.renderOutline(x - 2, y - 2, size + 4, size + 4, 0xFFFF8090);
				}
				graphics.drawCenteredString(font, app.title(), x + size / 2, y + size + 3, hover ? 0xFFFFFFFF : 0xFFC9A0A8);
			}
		}
		// A scan line drifting down the window.
		int scan = top + 21 + (int) (Util.getMillis() / 18 % Math.max(1, windowHeight - 24));
		graphics.fill(left + 1, scan, left + windowWidth - 1, scan + 1, 0x28FF2A45);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (open != null) {
			if (button == 1 || mouseY < top + 20 && mouseX < left + 70) {
				open = null;
			} else {
				open.click(left, top + 22, windowWidth, windowHeight - 24, mouseX, mouseY);
			}
			return true;
		}
		int size = tileSize();
		for (int i = 0; i < TerminalApps.all().size() && i < 10; i++) {
			if (mouseX >= tileX(i) && mouseX < tileX(i) + size && mouseY >= tileY(i) && mouseY < tileY(i) + size) {
				open = TerminalApps.all().get(i);
			}
		}
		return true;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (isKey.test(keyCode, scanCode)) {
			onClose();
			return true;
		}
		if (keyCode == GLFW.GLFW_KEY_ESCAPE && open != null) {
			open = null;
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
