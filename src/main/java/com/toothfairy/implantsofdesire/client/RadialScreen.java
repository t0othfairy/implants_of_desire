package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.ImplantItem;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import com.toothfairy.implantsofdesire.Network;
import com.toothfairy.implantsofdesire.Social;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Radial menu with the installed active implants. */
public class RadialScreen extends Screen {
	private static final int INNER = 28;
	private static final int OUTER = 84;

	public RadialScreen() {
		super(Component.translatable("screen.implants_of_desire.radial"));
	}

	static List<ImplantItem> installed(UUID player) {
		List<String> slots = ClientState.slots(player);
		return Stream.of(ImplantsOfDesire.CAMO, ImplantsOfDesire.ARCHON, ImplantsOfDesire.SILENT)
				.filter(implant -> slots.contains(implant.implantId)).toList();
	}

	private int hovered(double mouseX, double mouseY, int count) {
		double x = mouseX - width / 2.0;
		double y = mouseY - height / 2.0;
		if (count == 0 || Math.sqrt(x * x + y * y) < INNER) {
			return -1;
		}
		return sector(x, y, count);
	}

	/** Sector 0 is at the top, the rest follow clockwise. */
	private static int sector(double x, double y, int count) {
		double angle = Math.atan2(x, -y) + Math.PI / count;
		return Mth.floor((angle + Math.PI * 2) % (Math.PI * 2) / (Math.PI * 2 / count)) % count;
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, 0x60000000);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		if (minecraft.player == null) {
			return;
		}
		List<ImplantItem> items = installed(minecraft.player.getUUID());
		int cx = width / 2;
		int cy = height / 2;
		int hover = hovered(mouseX, mouseY, items.size());
		for (int x = -OUTER; x < OUTER; x += 2) {
			for (int y = -OUTER; y < OUTER; y += 2) {
				int distance = (x + 1) * (x + 1) + (y + 1) * (y + 1);
				if (distance < INNER * INNER || distance > OUTER * OUTER) {
					continue;
				}
				boolean on = hover >= 0 && sector(x + 1, y + 1, items.size()) == hover;
				boolean edge = distance > (OUTER - 3) * (OUTER - 3);
				graphics.fill(cx + x, cy + y, cx + x + 2, cy + y + 2, edge ? 0xFFFF2038 : on ? 0xC0701020 : 0xC012050A);
			}
		}
		for (int i = 0; i < items.size(); i++) {
			double angle = Math.PI * 2 * i / items.size();
			int x = cx + (int) (Math.sin(angle) * (INNER + OUTER) / 2);
			int y = cy - (int) (Math.cos(angle) * (INNER + OUTER) / 2);
			graphics.renderItem(new ItemStack(items.get(i)), x - 8, y - 8);
		}
		if (hover >= 0) {
			graphics.drawCenteredString(font, items.get(hover).getName(new ItemStack(items.get(hover))), cx, cy + OUTER + 8, 0xFFFFFFFF);
		}
	}

	private void choose(double mouseX, double mouseY) {
		if (minecraft.player == null) {
			return;
		}
		List<ImplantItem> items = installed(minecraft.player.getUUID());
		int index = hovered(mouseX, mouseY, items.size());
		if (index < 0) {
			return;
		}
		ImplantItem chosen = items.get(index);
		int action = chosen == ImplantsOfDesire.CAMO ? Social.TOGGLE_CAMO
				: chosen == ImplantsOfDesire.SILENT ? Social.SILENT : Social.ARCHON;
		ClientPlayNetworking.send(new Network.Use(action));
		onClose();
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		choose(mouseX, mouseY);
		return true;
	}

	@Override
	public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
		if (ImplantsOfDesireClient.radialKey.matches(keyCode, scanCode)) {
			choose(minecraft.mouseHandler.xpos() * width / minecraft.getWindow().getScreenWidth(),
					minecraft.mouseHandler.ypos() * height / minecraft.getWindow().getScreenHeight());
			return true;
		}
		return super.keyReleased(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
