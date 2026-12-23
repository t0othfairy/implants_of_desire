package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Calls;
import com.toothfairy.implantsofdesire.Network;
import com.toothfairy.implantsofdesire.Social;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

public class ContactsScreen extends Screen {
	private static final int PER_PAGE = 6;
	private int page;

	public ContactsScreen() {
		super(Component.translatable("screen.implants_of_desire.contacts"));
	}

	private void send(int action, UUID target) {
		ClientPlayNetworking.send(new Network.Use(action, target));
		onClose();
	}

	@Override
	protected void init() {
		if (minecraft.player == null) {
			return;
		}
		UUID self = minecraft.player.getUUID();
		Network.Social social = ClientState.social(self);
		int state = social == null ? Calls.NONE : social.call();
		int x = width / 2 - 75;
		int y = 50;
		if (state != Calls.NONE) {
			if (state == Calls.INCOMING) {
				addRenderableWidget(Button.builder(Component.translatable("button.implants_of_desire.accept"),
						button -> send(Social.ACCEPT, self)).bounds(x, y, 150, 20).build());
				y += 24;
			}
			addRenderableWidget(Button.builder(Component.translatable("button.implants_of_desire.hangup"),
					button -> send(Social.HANG_UP, self)).bounds(x, y, 150, 20).build());
			return;
		}
		List<PlayerInfo> others = minecraft.player.connection.getOnlinePlayers().stream()
				.filter(info -> !info.getProfile().getId().equals(self)).toList();
		for (int i = page * PER_PAGE; i < Math.min(others.size(), (page + 1) * PER_PAGE); i++) {
			PlayerInfo info = others.get(i);
			addRenderableWidget(Button.builder(Component.literal(info.getProfile().getName()),
					button -> send(Social.CALL, info.getProfile().getId())).bounds(x, y, 150, 20).build());
			y += 22;
		}
		if (others.size() > PER_PAGE) {
			addRenderableWidget(Button.builder(Component.literal(">"), button -> {
				page = (page + 1) % ((others.size() + PER_PAGE - 1) / PER_PAGE);
				rebuildWidgets();
			}).bounds(x, y, 150, 20).build());
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, title, width / 2, 30, 0xFFFF4055);
		if (minecraft.player != null && children().isEmpty()) {
			graphics.drawCenteredString(font, Component.translatable("screen.implants_of_desire.nobody"), width / 2, 56, 0xFFAAAAAA);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
