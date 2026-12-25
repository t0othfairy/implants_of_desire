package com.toothfairy.implantsofdesire.client.terminal;

import com.toothfairy.implantsofdesire.NetView;
import com.toothfairy.implantsofdesire.client.ClientState;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Contacts on the left, the chat on the right. */
final class ContactsApp implements TerminalApp {
	private static final int LIST = 120;
	private static final int ROW = 15;
	private String nick = "";
	private String group = "";
	private String message = "";
	private int scroll;
	private EditBox nickBox;
	private EditBox groupBox;
	private EditBox messageBox;

	@Override
	public String id() {
		return "contacts";
	}

	private static Component text(String key, Object... args) {
		return Component.translatable("screen.implants_of_desire." + key, args);
	}

	/** The id of the chat two players share, the same as on the server. */
	static String direct(String a, String b) {
		return a.compareTo(b) < 0 ? "d:" + a + ":" + b : "d:" + b + ":" + a;
	}

	private static String self() {
		return Minecraft.getInstance().player.getUUID().toString();
	}

	@Override
	public void build(TerminalScreen screen, int x, int y, int width, int height) {
		NetView net = ClientState.net();
		boolean typingMessage = messageBox != null && messageBox.isFocused();
		boolean typingNick = nickBox != null && nickBox.isFocused();
		boolean typingGroup = groupBox != null && groupBox.isFocused();
		nickBox = screen.field(nickBox, x, y, LIST, "nick", nick);
		nickBox.setResponder(value -> nick = value);
		groupBox = screen.field(groupBox, x, y + height - 16, LIST, "group_name", group);
		groupBox.setResponder(value -> group = value);
		int line = y + 20;
		for (NetView.Entry request : net.requests) {
			screen.button(x + LIST - 32, line, 15, Component.literal("+"), () -> TerminalScreen.send("accept", request.id, ""));
			screen.button(x + LIST - 16, line, 15, Component.literal("x"), () -> TerminalScreen.send("decline", request.id, ""));
			line += 18;
		}
		List<NetView.Entry> rows = rows();
		for (int i = scroll; i < rows.size() && line + ROW <= y + height - 20; i++, line += ROW + 2) {
			NetView.Entry entry = rows.get(i);
			String chat = entry.id.startsWith("g:") ? entry.id : direct(self(), entry.id);
			screen.button(x, line, LIST, Component.literal(entry.name + (entry.unread > 0 ? " (" + entry.unread + ")" : "")),
					() -> TerminalScreen.send("open", chat, ""));
		}
		if (rows.size() > 6) {
			screen.button(x + LIST + 2, y + height - 16, 12, Component.literal("▼"),
					() -> scroll = (scroll + 1) % rows.size());
		}
		int right = x + LIST + 18;
		int rightWidth = width - LIST - 18;
		if (net.chat.isEmpty()) {
			int blocked = y + 20;
			for (NetView.Entry entry : net.blocked) {
				screen.button(right + rightWidth - 60, blocked, 60, text("unblock"),
						() -> TerminalScreen.send("unblock", entry.id, ""));
				blocked += 18;
			}
		} else {
			screen.button(right + rightWidth - 54, y, 54, text("call"), () -> TerminalScreen.send("call", net.chat, ""));
			if (net.chat.startsWith("g:")) {
				screen.button(right + rightWidth - 110, y, 54, text("leave"),
						() -> TerminalScreen.send("group_leave", net.chat, ""));
				int column = right;
				for (NetView.Entry friend : net.contacts) {
					if (column + 60 > right + rightWidth) {
						break;
					}
					screen.button(column, y + 18, 58, text("add_member", friend.name),
							() -> TerminalScreen.send("group_add", net.chat, friend.id));
					column += 60;
				}
			} else {
				net.contacts.stream().filter(entry -> direct(self(), entry.id).equals(net.chat)).findFirst().ifPresent(entry -> {
					screen.button(right + rightWidth - 100, y, 44, text("block"),
							() -> TerminalScreen.send("block", entry.id, ""));
					screen.button(right + rightWidth - 152, y, 50, text("remove_contact"),
							() -> TerminalScreen.send("remove", entry.id, ""));
				});
			}
			messageBox = screen.field(messageBox, right, y + height - 16, rightWidth - 20, "message", message);
			messageBox.setResponder(value -> message = value);
			screen.button(right + rightWidth - 18, y + height - 16, 18, Component.literal(">"), this::sendMessage);
		}
		EditBox focus = typingMessage && !net.chat.isEmpty() ? messageBox : typingNick ? nickBox : typingGroup ? groupBox : null;
		if (focus != null) {
			screen.setFocused(focus);
		}
	}

	private static List<NetView.Entry> rows() {
		NetView net = ClientState.net();
		List<NetView.Entry> rows = new java.util.ArrayList<>(net.contacts);
		rows.addAll(net.groups);
		return rows;
	}

	private void sendMessage() {
		if (!message.isBlank()) {
			TerminalScreen.send("say", ClientState.net().chat, message);
			message = "";
			if (messageBox != null) {
				messageBox.setValue("");
			}
		}
	}

	void enter(EditBox box) {
		if (box == messageBox) {
			sendMessage();
		} else if (box == nickBox && !nick.isBlank()) {
			TerminalScreen.send("add", nick, "");
			box.setValue("");
		} else if (box == groupBox && !group.isBlank()) {
			TerminalScreen.send("group_new", group, "");
			box.setValue("");
		}
	}

	@Override
	public void render(GuiGraphics graphics, int x, int y, int width, int height, int mouseX, int mouseY) {
		var font = Minecraft.getInstance().font;
		NetView net = ClientState.net();
		int line = y + 24;
		for (NetView.Entry request : net.requests) {
			graphics.drawString(font, font.plainSubstrByWidth(request.name, LIST - 36), x + 2, line, 0xFFF2FF00);
			line += 18;
		}
		// Status dots over the buttons: green reachable, orange without cyber eyes, red offline.
		List<NetView.Entry> rows = rows();
		for (int i = scroll; i < rows.size() && line - 4 + ROW <= y + height - 20; i++, line += ROW + 2) {
			NetView.Entry entry = rows.get(i);
			if (!entry.id.startsWith("g:")) {
				int color = entry.status == 2 ? 0xFF30D040 : entry.status == 1 ? 0xFFE89020 : 0xFFE02030;
				graphics.pose().pushPose();
				graphics.pose().translate(0, 0, 200);
				graphics.fill(x + 4, line + 2, x + 8, line + 6, color);
				graphics.pose().popPose();
			}
		}
		int right = x + LIST + 18;
		graphics.renderOutline(right - 3, y - 2, width - LIST - 12, height + 4, 0x90FF2A45);
		if (net.chat.isEmpty()) {
			graphics.drawString(font, text("pick_chat"), right, y + 4, 0xFF906068);
			int blocked = y + 24;
			for (NetView.Entry entry : net.blocked) {
				graphics.drawString(font, entry.name, right, blocked, 0xFF906068);
				blocked += 18;
			}
			return;
		}
		graphics.drawString(font, font.plainSubstrByWidth(net.chatTitle, width - LIST - 180), right, y + 4, 0xFFFF4055);
		List<FormattedCharSequence> lines = new java.util.ArrayList<>();
		for (String message : net.messages) {
			lines.addAll(font.split(Component.literal(message), width - LIST - 20));
		}
		int room = Math.max(0, (height - 58) / 10);
		int text = y + 38;
		for (int i = Math.max(0, lines.size() - room); i < lines.size(); i++, text += 10) {
			graphics.drawString(font, lines.get(i), right, text, 0xFFE8E0E0);
		}
	}
}
