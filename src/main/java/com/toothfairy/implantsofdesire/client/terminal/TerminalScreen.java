package com.toothfairy.implantsofdesire.client.terminal;

import com.toothfairy.implantsofdesire.Network;
import com.toothfairy.implantsofdesire.client.Bars;
import com.toothfairy.implantsofdesire.client.ClientState;
import com.toothfairy.implantsofdesire.client.RedButton;
import java.util.function.BiPredicate;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** The Cyber Terminal: a grid of applications like on the concept art, each opening in the same window. */
public class TerminalScreen extends Screen {
	private static final int FRAME = 0xFFFF2A45;
	private final BiPredicate<Integer, Integer> isKey;
	private TerminalApp open;
	private int seen;
	private boolean looked;
	private int left;
	private int top;
	private int windowWidth;
	private int windowHeight;

	public TerminalScreen(BiPredicate<Integer, Integer> isKey) {
		super(Component.translatable("key.implants_of_desire.terminal"));
		this.isKey = isKey;
	}

	static void send(String action, String first, String second) {
		ClientPlayNetworking.send(new Network.NetAction(action, first, second));
	}

	/** A button of the current application. */
	void button(int x, int y, int width, Component text, Runnable action) {
		addRenderableWidget(new RedButton(x, y, width, 16, text, pressed -> action.run()));
	}

	/** A text field; Enter sends what is typed. */
	EditBox field(EditBox old, int x, int y, int width, String hint, String value) {
		// Keeping the same box keeps the cursor while the data around it changes.
		if (old != null) {
			old.setPosition(x, y);
			old.setWidth(width);
			return addRenderableWidget(old);
		}
		EditBox box = new EditBox(font, x, y, width, 16, Component.translatable("screen.implants_of_desire." + hint));
		box.setMaxLength(120);
		box.setHint(Component.translatable("screen.implants_of_desire." + hint));
		box.setValue(value);
		return addRenderableWidget(box);
	}

	@Override
	protected void init() {
		windowWidth = Math.min(width - 12, 420);
		windowHeight = Math.min(height - 12, 240);
		left = (width - windowWidth) / 2;
		top = (height - windowHeight) / 2;
		seen = ClientState.netVersion();
		if (!looked) {
			looked = true;
			send("look", "", "");
		}
		if (open != null) {
			open.build(this, left + 6, top + 24, windowWidth - 12, windowHeight - 30);
		}
	}

	/** Rebuild the current page after it changed something of its own. */
	void refresh() {
		rebuildWidgets();
	}

	private void show(TerminalApp app) {
		open = app;
		rebuildWidgets();
	}

	@Override
	public void tick() {
		if (seen != ClientState.netVersion()) {
			rebuildWidgets();
		}
	}

	private int tile() {
		return Math.min(52, (windowHeight - 40) / 3 - 12);
	}

	private int tileX(int index) {
		return left + windowWidth / 2 - tile() * 3 / 2 - 24 + index % 3 * (tile() + 24);
	}

	private int tileY(int index) {
		return top + 26 + index / 3 * (tile() + 12);
	}

	private boolean overTile(int index, double mouseX, double mouseY) {
		return mouseX >= tileX(index) && mouseX < tileX(index) + tile() && mouseY >= tileY(index)
				&& mouseY < tileY(index) + tile();
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, 0xB0000000);
		Bars.frame(graphics, left, top, windowWidth, windowHeight, FRAME);
		graphics.fill(left + 3, top + 20, left + windowWidth - 3, top + 21, FRAME);
		graphics.fill(left + 24, top - 3, left + 90, top, FRAME);
		graphics.fill(left + windowWidth - 50, top + 8, left + windowWidth - 10, top + 12, FRAME);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, open == null ? title : open.title(), left + windowWidth / 2, top + 7, 0xFFFF4055);
		if (open != null) {
			graphics.blit(open.icon(), left + 5, top + 3, 16, 16, 0, 0, 64, 64, 64, 64);
			graphics.drawString(font, Component.literal("< ").append(Component.translatable("screen.implants_of_desire.back")),
					left + 24, top + 7, mouseY < top + 20 && mouseX < left + 80 ? 0xFFFFFFFF : 0xFFFF8090);
			open.render(graphics, left + 6, top + 24, windowWidth - 12, windowHeight - 30, mouseX, mouseY);
		} else {
			Component hovered = null;
			for (int i = 0; i < TerminalApps.all().size() && i < 9; i++) {
				graphics.blit(TerminalApps.all().get(i).icon(), tileX(i), tileY(i), tile(), tile(), 0, 0, 64, 64, 64, 64);
				if (overTile(i, mouseX, mouseY)) {
					graphics.renderOutline(tileX(i) - 2, tileY(i) - 2, tile() + 4, tile() + 4, 0xFFFF8090);
					hovered = TerminalApps.all().get(i).title();
				}
			}
			if (hovered != null) {
				graphics.renderTooltip(font, hovered, mouseX, mouseY);
			}
		}
		int scan = top + 21 + (int) (Util.getMillis() / 18 % Math.max(1, windowHeight - 24));
		graphics.fill(left + 1, scan, left + windowWidth - 1, scan + 1, 0x20FF2A45);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (open == null) {
			for (int i = 0; i < TerminalApps.all().size() && i < 9; i++) {
				if (overTile(i, mouseX, mouseY)) {
					TerminalApp app = TerminalApps.all().get(i);
					if (!app.launch(this)) {
						show(app);
					}
					return true;
				}
			}
			return true;
		}
		if (mouseY < top + 20 && mouseX < left + 80) {
			show(null);
			return true;
		}
		if (!super.mouseClicked(mouseX, mouseY, button)) {
			open.click(left + 6, top + 24, windowWidth - 12, windowHeight - 30, mouseX, mouseY);
		}
		return true;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (getFocused() instanceof EditBox box) {
			if (keyCode == GLFW.GLFW_KEY_ENTER && open instanceof ContactsApp contacts) {
				contacts.enter(box);
				return true;
			}
		} else if (isKey.test(keyCode, scanCode)) {
			onClose();
			return true;
		}
		if (keyCode == GLFW.GLFW_KEY_ESCAPE && open != null) {
			show(null);
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public void onClose() {
		send("stop", "", "");
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
