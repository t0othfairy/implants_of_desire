package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Network;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Marks face pixels: the eyes themselves (psychosis) and, separately, the pixels that light up in calls. */
public class EyeScreen extends Screen {
	private static final int[] COLORS = {0xFF9B37, 0xF2FF00, 0x35D1C5};
	private static final String[] NAMES = {"incoming", "outgoing", "active"};

	private final Screen parent;
	private long eyes = EyeConfig.load();
	private long calls = EyeConfig.loadCalls();
	private boolean callTab;
	private boolean visorTab;
	private int visorX;
	private int visorY;
	private int preview = -1;
	private int cell;
	private int gridX;
	private int gridY;

	public EyeScreen(Screen parent) {
		super(Component.translatable("screen.implants_of_desire.eyes_title"));
		this.parent = parent;
		int saved = EyeConfig.loadVisor();
		visorX = Math.floorMod(saved + 50, 100) - 50;
		visorY = (saved - visorX) / 100;
	}

	private RedButton button(int x, int y, int width, String key, Runnable action) {
		return addRenderableWidget(new RedButton(x, y, width, 18,
				Component.translatable("screen.implants_of_desire." + key), pressed -> action.run()));
	}

	@Override
	protected void init() {
		cell = Math.max(8, Math.min(20, (height - 128) / 8));
		gridX = width / 2 - cell * 4;
		gridY = 58;
		button(width / 2 - 124, 20, 80, "tab_eyes", () -> switchTab(false)).lit = !callTab && !visorTab;
		button(width / 2 - 40, 20, 80, "tab_calls", () -> switchTab(true)).lit = callTab;
		button(width / 2 + 44, 20, 80, "tab_visor", () -> {
			visorTab = true;
			callTab = false;
			rebuildWidgets();
		}).lit = visorTab;
		int y = gridY + cell * 8 + 10;
		if (visorTab) {
			String[] arrows = {"←", "→", "↑", "↓"};
			int[][] steps = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
			for (int i = 0; i < 4; i++) {
				int[] step = steps[i];
				addRenderableWidget(new RedButton(width / 2 - 82 + i * 42, y, 38, 18, Component.literal(arrows[i]), pressed -> {
					visorX = Math.max(-8, Math.min(8, visorX + step[0]));
					visorY = Math.max(-5, Math.min(3, visorY + step[1]));
					sendVisor();
				}));
			}
			button(width / 2 - 40, y + 22, 80, "done", this::onClose);
			return;
		}
		if (callTab) {
			for (int i = 0; i < NAMES.length; i++) {
				int index = i;
				button(width / 2 - 124 + i * 84, y, 80, NAMES[i], () -> preview = preview == index ? -1 : index);
			}
		}
		button(width / 2 - 82, y + 22, 80, "clear", () -> {
			if (callTab) {
				calls = 0L;
			} else {
				eyes = 0L;
			}
		});
		button(width / 2 + 2, y + 22, 80, "done", this::onClose);
	}

	/** Sent at once, so the change shows on the model. */
	private void sendVisor() {
		EyeConfig.saveVisor(visorX + 100 * visorY);
		if (minecraft.getConnection() != null) {
			ClientPlayNetworking.send(new Network.Move(Network.Move.VISOR, visorX + 100 * visorY));
		}
	}

	private void switchTab(boolean toCalls) {
		visorTab = false;
		callTab = toCalls;
		preview = -1;
		rebuildWidgets();
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, 0xF0080103);
		Bars.frame(graphics, width / 2 - 134, 4, 268, height - 8, Bars.FRAME);
		Bars.frame(graphics, gridX - 5, gridY - 5, cell * 8 + 10, cell * 8 + 10, Bars.FRAME);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, title, width / 2, 9, 0xFFFF4055);
		graphics.drawCenteredString(font, Component.translatable(visorTab ? "screen.implants_of_desire.visor_hint" : callTab
				? "screen.implants_of_desire.calls_hint" : "screen.implants_of_desire.eyes_hint"),
				width / 2, 43, 0xFFFF8090);
		if (minecraft.player == null) {
			return;
		}
		ResourceLocation skin = minecraft.player.getSkin().texture();
		graphics.blit(skin, gridX, gridY, cell * 8, cell * 8, 8, 8, 8, 8, 64, 64);
		graphics.blit(skin, gridX, gridY, cell * 8, cell * 8, 40, 8, 8, 8, 64, 64);
		boolean lit = Util.getMillis() / 400 % 2 == 0;
		long mask = visorTab ? 0L : callTab ? calls : eyes;
		for (int i = 0; i < 64; i++) {
			if ((mask >>> i & 1) == 0) {
				continue;
			}
			int x = gridX + i % 8 * cell;
			int y = gridY + i / 8 * cell;
			if (preview < 0) {
				graphics.renderOutline(x, y, cell, cell, 0xFFFF2A45);
			} else if (lit) {
				graphics.fill(x - 2, y - 2, x + cell + 2, y + cell + 2, 0x40000000 | COLORS[preview]);
				graphics.fill(x, y, x + cell, y + cell, 0xA0000000 | COLORS[preview]);
			}
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (visorTab) {
			return super.mouseClicked(mouseX, mouseY, button);
		}
		double column = (mouseX - gridX) / cell;
		double row = (mouseY - gridY) / cell;
		if (column >= 0 && column < 8 && row >= 0 && row < 8) {
			long bit = 1L << ((int) row * 8 + (int) column);
			if (callTab) {
				calls ^= bit;
			} else {
				eyes ^= bit;
			}
			preview = -1;
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public void onClose() {
		EyeConfig.save(eyes);
		EyeConfig.saveCalls(calls);
		if (minecraft.getConnection() != null) {
			ClientPlayNetworking.send(new Network.Eyes(eyes));
			ClientPlayNetworking.send(new Network.CallEyes(calls));
		}
		minecraft.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
