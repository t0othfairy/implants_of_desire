package com.toothfairy.implantsofdesire.client.terminal;

import com.toothfairy.implantsofdesire.NetView;
import com.toothfairy.implantsofdesire.client.ClientState;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class CallsApp implements TerminalApp {
	@Override
	public String id() {
		return "calls";
	}

	private static Component button(String key) {
		return Component.translatable("button.implants_of_desire." + key);
	}

	@Override
	public void build(TerminalScreen screen, int x, int y, int width, int height) {
		int state = ClientState.callState();
		if (state != 0) {
			if (state == 1) {
				screen.button(x + width / 2 - 82, y + height - 20, 80, button("accept"),
						() -> TerminalScreen.send("answer", "", ""));
			}
			screen.button(x + width / 2 + 2, y + height - 20, 80, button("hangup"),
					() -> TerminalScreen.send("hangup", "", ""));
			return;
		}
		int line = y + 18;
		String self = Minecraft.getInstance().player.getUUID().toString();
		for (NetView.Entry entry : ClientState.net().contacts) {
			if (entry.status == 2 && line + 16 <= y + height) {
				screen.button(x + width / 2 - 80, line, 160, Component.literal(entry.name),
						() -> TerminalScreen.send("call", ContactsApp.direct(self, entry.id), ""));
				line += 18;
			}
		}
	}

	@Override
	public void render(GuiGraphics graphics, int x, int y, int width, int height, int mouseX, int mouseY) {
		var font = Minecraft.getInstance().font;
		if (!FabricLoader.getInstance().isModLoaded("voicechat") && !FabricLoader.getInstance().isModLoaded("plasmovoice")) {
			graphics.drawCenteredString(font, Component.translatable("screen.implants_of_desire.voice_no"),
					x + width / 2, y + 4, 0xFFFF9B37);
		}
		if (ClientState.callState() == 0) {
			if (ClientState.net().contacts.stream().noneMatch(entry -> entry.status == 2)) {
				graphics.drawCenteredString(font, Component.translatable("screen.implants_of_desire.nobody_online"),
						x + width / 2, y + height / 2, 0xFF906068);
			}
			return;
		}
		int line = y + 30;
		for (NetView.Entry entry : ClientState.net().call) {
			graphics.drawCenteredString(font, Component.literal((entry.speaking ? "♪ " : "") + entry.name + " ").append(entry.ringing
					? Component.translatable("screen.implants_of_desire.ringing") : Component.empty()),
					x + width / 2, line, entry.speaking ? 0xFF35D1C5 : 0xFFE8E0E0);
			line += 14;
		}
	}
}
