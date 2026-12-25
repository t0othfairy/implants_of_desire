package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.ImplantData;
import com.toothfairy.implantsofdesire.ImplantItem;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import com.toothfairy.implantsofdesire.Network;
import com.toothfairy.implantsofdesire.PartType;
import com.toothfairy.implantsofdesire.Stats;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class ImplantScreen extends Screen {
	private static final ResourceLocation BACKGROUND = ImplantsOfDesire.id("textures/gui/implants.png");
	private static final int IMAGE_WIDTH = 1672;
	private static final int IMAGE_HEIGHT = 941;

	private BodyPart selected;
	private float spin;
	private boolean rotating;
	private RedButton eyesButton;
	private float scale;
	private float left;
	private float top;
	private float zoom = 1.0F;
	private float focusX = 0.0F;
	private float focusY = 0.95F;
	private long lastFrame = Util.getMillis();

	private final BlockPos chair;
	/** Slot whose implant list is open, or -1. */
	private int picking = -1;
	private int pickerX;
	private int pickerY;

	private static final int ROW_HEIGHT = 20;
	private static final int PICKER_WIDTH = 190;

	/** Set when the screen only shows the implants, opened from the terminal. */
	private Screen parent;

	public ImplantScreen(Screen parent) {
		this((BlockPos) null);
		this.parent = parent;
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	public ImplantScreen(BlockPos chair) {
		super(Component.translatable("screen.implants_of_desire.title"));
		this.chair = chair;
	}

	@Override
	protected void init() {
		scale = Math.min(width / (float) IMAGE_WIDTH, height / (float) IMAGE_HEIGHT);
		left = (width - IMAGE_WIDTH * scale) / 2.0F;
		top = (height - IMAGE_HEIGHT * scale) / 2.0F;
		minecraft.getTextureManager().getTexture(BACKGROUND).setFilter(true, false);
		// Drawn by hand in render(), otherwise the background image would cover it.
		eyesButton = parent != null ? null : addWidget(new RedButton(screenX(215), screenY(856), Math.max(48, Math.round(230 * scale)),
				Math.max(14, Math.round(48 * scale)), Component.translatable("screen.implants_of_desire.eyes_button"),
				button -> minecraft.setScreen(new EyeScreen(this))));
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, 0xF0000000);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		double px = (mouseX - left) / scale;
		double py = (mouseY - top) / scale;
		Component tooltip = null;

		graphics.pose().pushPose();
		graphics.pose().translate(left, top, 0);
		graphics.pose().scale(scale, scale, 1);
		graphics.blit(BACKGROUND, 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT, 0, 0,
				IMAGE_WIDTH, IMAGE_HEIGHT, IMAGE_WIDTH, IMAGE_HEIGHT);

		for (BodyPart part : BodyPart.values()) {
			boolean open = part == selected;
			boolean hovered = part.contains(px, py);
			if (open || hovered) {
				outline(graphics, part.x, part.y, BodyPart.PANEL_WIDTH, BodyPart.PANEL_HEIGHT, open ? 0xFFFFFFFF : 0x80FF8090);
			}
			if (hovered) {
				tooltip = Component.translatable(part.key());
			}
			for (int i = 0; i < part.slots.length; i += 2) {
				int x = part.slots[i];
				int y = part.slots[i + 1];
				boolean over = px >= x && px < x + BodyPart.SLOT_SIZE && py >= y && py < y + BodyPart.SLOT_SIZE;
				if (!open) {
					graphics.fill(x, y, x + BodyPart.SLOT_SIZE, y + BodyPart.SLOT_SIZE, 0xB0000000);
					continue;
				}
				outline(graphics, x, y, BodyPart.SLOT_SIZE, BodyPart.SLOT_SIZE, 0xFFFF8090);
				if (over) {
					graphics.fill(x, y, x + BodyPart.SLOT_SIZE, y + BodyPart.SLOT_SIZE, 0x50FF4060);
					ImplantItem installed = installed(part, i / 2);
					tooltip = installed == null
							? Component.translatable("screen.implants_of_desire.empty_slot")
							: installed.getName(new ItemStack(installed)).copy().append(" · ")
									.append(parent != null ? Component.empty()
									: Component.translatable("screen.implants_of_desire.remove"));
					if (installed != null && ImplantData.isProsthetic(installed.implantId)) {
						String value = ClientState.slots(minecraft.player.getUUID())
								.get(PartType.valueOf(part.name()).offset() + i / 2);
						tooltip = tooltip.copy().append(" · ").append(Component.translatable("screen.implants_of_desire."
								+ (value.endsWith("@R") ? "side_right" : value.endsWith("@L") ? "side_left" : "side_both")));
					}
				}
			}
		}
		for (BodyPart part : BodyPart.values()) {
			for (int i = 0; i < part.slots.length; i += 2) {
				ImplantItem installed = installed(part, i / 2);
				if (installed != null) {
					graphics.pose().pushPose();
					graphics.pose().translate(part.slots[i] + 6, part.slots[i + 1] + 6, 0);
					graphics.pose().scale(49 / 16.0F, 49 / 16.0F, 1);
					graphics.renderItem(new ItemStack(installed), 0, 0);
					graphics.pose().popPose();
				}
			}
		}
		graphics.pose().popPose();

		renderPlayer(graphics);
		renderHumanity(graphics);
		if (eyesButton != null) {
			eyesButton.render(graphics, mouseX, mouseY, partialTick);
		}
		graphics.drawCenteredString(font, Component.translatable("screen.implants_of_desire.deck_ram",
				ClientState.deck().maxRam()), screenX(836), screenY(165), 0xFF35D1C5);

		Component caption = selected == null
				? Component.translatable("screen.implants_of_desire.open")
				: Component.translatable(selected.key());
		graphics.drawCenteredString(font, caption, screenX(836), screenY(830) - font.lineHeight, 0xFFFF4055);
		if (picking >= 0) {
			renderPicker(graphics, mouseX, mouseY);
		} else if (tooltip != null) {
			graphics.renderTooltip(font, tooltip, mouseX, mouseY);
		}
	}

	private ImplantItem installed(BodyPart part, int index) {
		if (minecraft.player == null) {
			return null;
		}
		List<String> slots = ClientState.slots(minecraft.player.getUUID());
		int slot = PartType.valueOf(part.name()).offset() + index;
		return slot < slots.size() ? ImplantsOfDesire.IMPLANTS.get(ImplantData.idOf(slots.get(slot))) : null;
	}

	/** Inventory slots holding implants that fit the slot being filled. */
	private List<Integer> candidates() {
		List<Integer> found = new ArrayList<>();
		Inventory inventory = minecraft.player.getInventory();
		List<String> installed = ClientState.slots(minecraft.player.getUUID()).stream().map(ImplantData::idOf).toList();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			if (inventory.getItem(i).getItem() instanceof ImplantItem implant && implant.part == PartType.ofSlot(picking)
					&& !installed.contains(implant.implantId)) {
				found.add(i);
			}
		}
		return found;
	}

	private void renderPicker(GuiGraphics graphics, int mouseX, int mouseY) {
		List<Integer> found = candidates();
		int rows = Math.max(1, found.size());
		graphics.pose().pushPose();
		graphics.pose().translate(0, 0, 400);
		graphics.fill(pickerX - 2, pickerY - 2, pickerX + PICKER_WIDTH + 2, pickerY + rows * ROW_HEIGHT + 2, 0xFFFF2038);
		graphics.fill(pickerX, pickerY, pickerX + PICKER_WIDTH, pickerY + rows * ROW_HEIGHT, 0xFF12050A);
		if (found.isEmpty()) {
			graphics.drawString(font, font.plainSubstrByWidth(
					Component.translatable("screen.implants_of_desire.no_implants").getString(), PICKER_WIDTH - 6),
					pickerX + 3, pickerY + 6, 0xFFAAAAAA);
		}
		for (int row = 0; row < found.size(); row++) {
			ItemStack stack = minecraft.player.getInventory().getItem(found.get(row));
			int y = pickerY + row * ROW_HEIGHT;
			if (mouseX >= pickerX && mouseX < pickerX + PICKER_WIDTH && mouseY >= y && mouseY < y + ROW_HEIGHT) {
				graphics.fill(pickerX, y, pickerX + PICKER_WIDTH, y + ROW_HEIGHT, 0x50FF4060);
			}
			graphics.renderItem(stack, pickerX + 2, y + 2);
			graphics.drawString(font, font.plainSubstrByWidth(stack.getHoverName().getString(), PICKER_WIDTH - 24),
					pickerX + 22, y + 6, stack.getHoverName().getStyle().getColor() == null
							? 0xFFFFFFFF : 0xFF000000 | stack.getHoverName().getStyle().getColor().getValue());
		}
		graphics.pose().popPose();
	}

	private void renderHumanity(GuiGraphics graphics) {
		if (minecraft.player == null) {
			return;
		}
		int humanity = ClientState.humanity(minecraft.player.getUUID());
		int x = screenX(636);
		int y = screenY(864);
		int barWidth = screenX(1036) - x;
		int barHeight = Math.max(12, screenY(904) - y);
		int color = humanity <= Stats.PSYCHOSIS_HUMANITY ? 0xFF8B0000 : 0xFFD01C38;
		Bars.draw(graphics, x, y, barWidth, barHeight, 25, humanity / 100.0F, i -> color);
		graphics.drawCenteredString(font, Component.translatable("hud.implants_of_desire.humanity")
				.append(" " + humanity + "/100"), x + barWidth / 2, y + (barHeight - 8) / 2, 0xFFFFFFFF);
	}

	private void renderPlayer(GuiGraphics graphics) {
		LocalPlayer player = minecraft.player;
		if (player == null) {
			return;
		}
		// Smooth camera movement, independent of the frame rate.
		long now = Util.getMillis();
		float step = 1.0F - (float) Math.exp(-(now - lastFrame) / 120.0);
		lastFrame = now;
		zoom = Mth.lerp(step, zoom, selected == null ? 1.0F : selected.zoom);
		focusX = Mth.lerp(step, focusX, selected == null ? 0.0F : selected.focusX);
		focusY = Mth.lerp(step, focusY, selected == null ? 0.95F : selected.focusY);

		float bodyYaw = player.yBodyRot;
		float yaw = player.getYRot();
		float pitch = player.getXRot();
		float headYaw = player.yHeadRot;
		float headYawOld = player.yHeadRotO;
		player.yBodyRot = 180.0F + spin;
		player.setYRot(180.0F + spin);
		player.setXRot(0.0F);
		player.yHeadRot = 180.0F + spin;
		player.yHeadRotO = 180.0F + spin;

		// Hide armour and held items for this picture only.
		Inventory inventory = player.getInventory();
		List<ItemStack> armor = new ArrayList<>(inventory.armor);
		ItemStack held = inventory.items.get(inventory.selected);
		ItemStack offhand = inventory.offhand.get(0);
		for (int i = 0; i < armor.size(); i++) {
			inventory.armor.set(i, ItemStack.EMPTY);
		}
		inventory.items.set(inventory.selected, ItemStack.EMPTY);
		inventory.offhand.set(0, ItemStack.EMPTY);

		float size = 708 * scale / 2.3F * zoom;
		graphics.enableScissor(screenX(560), screenY(121), screenX(1115), screenY(829));
		InventoryScreen.renderEntityInInventory(graphics, screenX(836), screenY(475), size,
				new Vector3f(focusX * Mth.cos(spin * Mth.DEG_TO_RAD), focusY, 0.0F), new Quaternionf().rotateZ((float) Math.PI), null, player);
		graphics.disableScissor();

		for (int i = 0; i < armor.size(); i++) {
			inventory.armor.set(i, armor.get(i));
		}
		inventory.items.set(inventory.selected, held);
		inventory.offhand.set(0, offhand);

		player.yBodyRot = bodyYaw;
		player.setYRot(yaw);
		player.setXRot(pitch);
		player.yHeadRot = headYaw;
		player.yHeadRotO = headYawOld;
	}

	private int screenX(int imageX) {
		return Math.round(left + imageX * scale);
	}

	private int screenY(int imageY) {
		return Math.round(top + imageY * scale);
	}

	private static void outline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
		graphics.fill(x, y, x + w, y + 3, color);
		graphics.fill(x, y + h - 3, x + w, y + h, color);
		graphics.fill(x, y, x + 3, y + h, color);
		graphics.fill(x + w - 3, y, x + w, y + h, color);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		double px = (mouseX - left) / scale;
		double py = (mouseY - top) / scale;
		if (parent != null) {
			if (button == 1) {
				selected = null;
				return true;
			}
			for (BodyPart part : BodyPart.values()) {
				if (part.contains(px, py)) {
					selected = part;
					return true;
				}
			}
			if (px >= 560 && px <= 1115 && py >= 121 && py <= 829) {
				rotating = true;
			}
			return true;
		}
		if (picking >= 0) {
			List<Integer> found = candidates();
			int row = Mth.floor((mouseY - pickerY) / ROW_HEIGHT);
			if (button == 0 && mouseX >= pickerX && mouseX < pickerX + PICKER_WIDTH && row >= 0 && row < found.size()) {
				ClientPlayNetworking.send(new Network.Install(chair, picking, found.get(row)));
			}
			picking = -1;
			return true;
		}
		if (button == 1 && selected != null) {
			for (int i = 0; i < selected.slots.length; i += 2) {
				ImplantItem installed = installed(selected, i / 2);
				if (installed != null && ImplantData.isProsthetic(installed.implantId)
						&& px >= selected.slots[i] && px < selected.slots[i] + BodyPart.SLOT_SIZE
						&& py >= selected.slots[i + 1] && py < selected.slots[i + 1] + BodyPart.SLOT_SIZE) {
					ClientPlayNetworking.send(new Network.Install(chair,
							PartType.valueOf(selected.name()).offset() + i / 2, -2));
					return true;
				}
			}
		}
		if (button == 1) {
			selected = null;
			return true;
		}
		if (eyesButton != null && eyesButton.mouseClicked(mouseX, mouseY, button)) {
			return true;
		}
		if (selected != null) {
			for (int i = 0; i < selected.slots.length; i += 2) {
				int x = selected.slots[i];
				int y = selected.slots[i + 1];
				if (px >= x && px < x + BodyPart.SLOT_SIZE && py >= y && py < y + BodyPart.SLOT_SIZE) {
					int slot = PartType.valueOf(selected.name()).offset() + i / 2;
					if (installed(selected, i / 2) != null) {
						ClientPlayNetworking.send(new Network.Install(chair, slot, -1));
					} else {
						picking = slot;
						pickerX = Mth.clamp((int) mouseX, 4, Math.max(4, width - PICKER_WIDTH - 4));
						pickerY = Mth.clamp((int) mouseY, 4, Math.max(4, height - 100));
					}
					return true;
				}
			}
		}
		for (BodyPart part : BodyPart.values()) {
			if (part.contains(px, py)) {
				selected = part;
				return true;
			}
		}
		if (button == 0 && px >= 560 && px <= 1115 && py >= 121 && py <= 829) {
			rotating = true;
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		if (rotating) {
			spin = (spin + (float) dragX * 1.5F) % 360.0F;
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		rotating = false;
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
