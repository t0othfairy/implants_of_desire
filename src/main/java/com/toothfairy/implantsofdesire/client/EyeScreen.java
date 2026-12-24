package com.toothfairy.implantsofdesire.client;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Lets the player mark the eye pixels on their face and preview the call colors. */
public class EyeScreen extends Screen {
	private static final int[] COLORS = {0xFF9B37, 0xF2FF00, 0x35D1C5};
	private static final String[] NAMES = {"incoming", "outgoing", "active"};

	private final Screen parent;
	private long mask = EyeConfig.load();
	private int preview = -1;
	private int cell;
	private int gridX;
	private int gridY;

	public EyeScreen(Screen parent) {
		super(Component.translatable("screen.implants_of_desire.eyes_title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		cell = Math.max(8, Math.min(20, (height - 100) / 8));
		gridX = width / 2 - cell * 4;
		gridY = 38;
		int y = gridY + cell * 8 + 8;
		for (int i = 0; i < NAMES.length; i++) {
			int index = i;
			addRenderableWidget(Button.builder(Component.translatable("screen.implants_of_desire." + NAMES[i]),
					button -> preview = preview == index ? -1 : index).bounds(width / 2 - 124 + i * 84, y, 80, 20).build());
		}
		addRenderableWidget(Button.builder(Component.translatable("screen.implants_of_desire.clear"), button -> mask = 0L)
				.bounds(width / 2 - 82, y + 24, 80, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("screen.implants_of_desire.done"), button -> onClose())
				.bounds(width / 2 + 2, y + 24, 80, 20).build());
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, 0xE0100408);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, title, width / 2, 10, 0xFFFF4055);
		graphics.drawCenteredString(font, Component.translatable("screen.implants_of_desire.eyes_hint"),
				width / 2, 23, 0xFFAAAAAA);
		if (minecraft.player == null) {
			return;
		}
		ResourceLocation skin = minecraft.player.getSkin().texture();
		graphics.blit(skin, gridX, gridY, cell * 8, cell * 8, 8, 8, 8, 8, 64, 64);
		graphics.blit(skin, gridX, gridY, cell * 8, cell * 8, 40, 8, 8, 8, 64, 64);
		boolean lit = Util.getMillis() / 400 % 2 == 0;
		for (int i = 0; i < 64; i++) {
			if ((mask >>> i & 1) == 0) {
				continue;
			}
			int x = gridX + i % 8 * cell;
			int y = gridY + i / 8 * cell;
			if (preview < 0) {
				graphics.renderOutline(x, y, cell, cell, 0xFFFFFFFF);
			} else if (lit) {
				graphics.fill(x - 2, y - 2, x + cell + 2, y + cell + 2, 0x40000000 | COLORS[preview]);
				graphics.fill(x, y, x + cell, y + cell, 0xA0000000 | COLORS[preview]);
			}
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		double column = (mouseX - gridX) / cell;
		double row = (mouseY - gridY) / cell;
		if (column >= 0 && column < 8 && row >= 0 && row < 8) {
			mask ^= 1L << ((int) row * 8 + (int) column);
			preview = -1;
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public void onClose() {
		EyeConfig.save(mask);
		if (minecraft.getConnection() != null) {
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
					new com.toothfairy.implantsofdesire.Network.Eyes(mask));
		}
		minecraft.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
