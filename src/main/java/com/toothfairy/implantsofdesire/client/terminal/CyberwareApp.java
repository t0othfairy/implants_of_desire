package com.toothfairy.implantsofdesire.client.terminal;

import com.toothfairy.implantsofdesire.ImplantData;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import com.toothfairy.implantsofdesire.PartType;
import com.toothfairy.implantsofdesire.Stats;
import com.toothfairy.implantsofdesire.client.ClientState;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

final class CyberwareApp implements TerminalApp {
	@Override
	public String id() {
		return "cyberware";
	}

	@Override
	public void render(GuiGraphics graphics, int x, int y, int width, int height, int mouseX, int mouseY) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}
		List<String> slots = ClientState.slots(client.player.getUUID());
		int line = y + 4;
		int step = Math.max(9, (height - 22) / PartType.values().length);
		for (PartType part : PartType.values()) {
			MutableComponent text = Component.translatable("part.implants_of_desire." + part.name().toLowerCase(Locale.ROOT))
					.withColor(0xFF4055).append(": ");
			int free = 0;
			for (int i = part.offset(); i < part.offset() + part.slots; i++) {
				var implant = i < slots.size() ? ImplantsOfDesire.IMPLANTS.get(ImplantData.idOf(slots.get(i))) : null;
				if (implant == null) {
					free++;
				} else {
					text.append(Component.translatable(implant.getDescriptionId()).withColor(0xE8E0E0)).append("  ");
				}
			}
			text.append(Component.translatable("screen.implants_of_desire.free", free).withColor(0x806068));
			graphics.drawString(client.font, client.font.substrByWidth(text, width - 12).getString(), x + 6, line, 0xFFC9A0A8);
			line += step;
		}
		graphics.drawString(client.font, Component.translatable("hud.implants_of_desire.humanity")
				.append(" " + ClientState.humanity(client.player.getUUID()) + "/100    ")
				.append(Component.translatable("screen.implants_of_desire.heat",
						(int) ClientState.heat(client.player.getUUID()), (int) Stats.maxHeat(slots))),
				x + 6, y + height - 12, 0xFF35D1C5);
	}
}
