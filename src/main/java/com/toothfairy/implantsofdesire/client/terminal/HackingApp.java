package com.toothfairy.implantsofdesire.client.terminal;

import com.toothfairy.implantsofdesire.Deck;
import com.toothfairy.implantsofdesire.Network;
import com.toothfairy.implantsofdesire.ScriptItem;
import com.toothfairy.implantsofdesire.Program;
import com.toothfairy.implantsofdesire.Virus;
import com.toothfairy.implantsofdesire.VirusItem;
import java.util.Locale;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.world.item.ItemStack;
import com.toothfairy.implantsofdesire.client.ClientState;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The script library of the installed deck. */
final class HackingApp implements TerminalApp {
	private static final int ROW = 16;

	@Override
	public String id() {
		return "hacking";
	}

	private static List<Integer> inInventory() {
		List<Integer> found = new ArrayList<>();
		Inventory inventory = Minecraft.getInstance().player.getInventory();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			if (inventory.getItem(i).getItem() instanceof ScriptItem
					|| inventory.getItem(i).getItem() instanceof VirusItem) {
				found.add(i);
			}
		}
		return found;
	}

	private static void row(GuiGraphics graphics, int x, int y, int width, Component text, int mouseX, int mouseY) {
		boolean hover = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + ROW - 2;
		graphics.fill(x, y, x + width, y + ROW - 2, hover ? 0x80FF2038 : 0x60301018);
		graphics.drawString(Minecraft.getInstance().font,
				Minecraft.getInstance().font.plainSubstrByWidth(text.getString(), width - 6), x + 3, y + 3, 0xFFE8E0E0);
	}

	@Override
	public void render(GuiGraphics graphics, int x, int y, int width, int height, int mouseX, int mouseY) {
		var font = Minecraft.getInstance().font;
		if (building) {
			renderBuilder(graphics, x, y, width, height);
			return;
		}
		Network.DeckState deck = ClientState.deck();
		if (deck.maxRam() == 0) {
			graphics.drawCenteredString(font, Component.translatable("screen.implants_of_desire.no_deck"),
					x + width / 2, y + height / 2 - 4, 0xFFFF4055);
			return;
		}
		int column = width / 2 - 9;
		graphics.drawString(font, Component.translatable("screen.implants_of_desire.ram", deck.ram(), deck.maxRam()),
				x + 6, y + 4, 0xFF35D1C5);
		graphics.drawString(font, Component.translatable("screen.implants_of_desire.installed"), x + 6, y + 18, 0xFFFF4055);
		graphics.drawString(font, Component.translatable("screen.implants_of_desire.inventory"), x + column + 12, y + 18, 0xFFFF4055);
		for (int i = 0; i < deck.scripts().size(); i++) {
			row(graphics, x + 6, y + 30 + i * ROW, column, name(deck.scripts().get(i)), mouseX, mouseY);
		}
		List<Integer> found = inInventory();
		for (int i = 0; i < found.size() && 30 + (i + 1) * ROW <= height; i++) {
			ItemStack stack = Minecraft.getInstance().player.getInventory().getItem(found.get(i));
			row(graphics, x + column + 12, y + 30 + i * ROW, column, stack.getHoverName(), mouseX, mouseY);
		}
	}

	private static Component name(String id) {
		Program program = Program.of(id);
		return program == null || program.script() != null
				? Component.translatable("script.implants_of_desire." + id) : Component.literal(program.name());
	}

	private boolean building;
	private int mask;
	private String virusName = "";
	private EditBox nameBox;

	@Override
	public void build(TerminalScreen screen, int x, int y, int width, int height) {
		screen.button(x + width - 92, y, 90, Component.translatable(building
				? "screen.implants_of_desire.library" : "screen.implants_of_desire.builder"), () -> {
					building = !building;
					screen.refresh();
				});
		if (!building) {
			return;
		}
		nameBox = screen.field(nameBox, x + 6, y + 18, 150, "virus_name", virusName);
		nameBox.setMaxLength(20);
		nameBox.setResponder(value -> virusName = value);
		Virus.Module[] modules = Virus.Module.values();
		for (int i = 0; i < modules.length; i++) {
			Virus.Module module = modules[i];
			Component label = Component.literal((mask & module.bit()) != 0 ? "● " : "○ ")
					.append(Component.translatable("virus.implants_of_desire." + module.name().toLowerCase(Locale.ROOT)))
					.append(" " + module.ram());
			screen.button(x + 6 + i % 2 * (width / 2 - 4), y + 40 + i / 2 * 18, width / 2 - 12, label, () -> {
				mask ^= module.bit();
				screen.refresh();
			});
		}
		screen.button(x + width / 2 - 50, y + height - 18, 100, Component.translatable("screen.implants_of_desire.create"),
				() -> ClientPlayNetworking.send(new Network.VirusCreate(virusName, mask)));
	}

	private void renderBuilder(GuiGraphics graphics, int x, int y, int width, int height) {
		var font = Minecraft.getInstance().font;
		graphics.drawString(font, Component.translatable("screen.implants_of_desire.builder_hint"), x + 6, y + 4, 0xFFFF8090);
		if (Virus.valid(mask)) {
			Program program = Program.of(Program.virusId(mask, "x"));
			graphics.drawCenteredString(font, Component.translatable("tooltip.implants_of_desire.script_stats", program.ram(),
					program.uploadTicks() / 20.0F, program.cooldownTicks() / 20), x + width / 2, y + height - 32, 0xFF35D1C5);
		}
	}

	@Override
	public void click(int x, int y, int width, int height, double mouseX, double mouseY) {
		int column = width / 2 - 9;
		int row = (int) Math.floor((mouseY - y - 30) / ROW);
		if (building || row < 0 || ClientState.deck().maxRam() == 0) {
			return;
		}
		if (mouseX >= x + 6 && mouseX < x + 6 + column && row < ClientState.deck().scripts().size()) {
			ClientPlayNetworking.send(new Network.DeckEdit(false, row));
		} else if (mouseX >= x + column + 12 && mouseX < x + column * 2 + 12) {
			List<Integer> found = inInventory();
			if (row < found.size()) {
				ClientPlayNetworking.send(new Network.DeckEdit(true, found.get(row)));
			}
		}
	}
}
