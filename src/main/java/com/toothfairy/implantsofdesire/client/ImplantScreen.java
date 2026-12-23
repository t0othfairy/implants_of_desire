package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.ImplantsOfDesire;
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
	private float scale;
	private float left;
	private float top;
	private float zoom = 1.0F;
	private float focusX = 0.0F;
	private float focusY = 0.95F;
	private long lastFrame = Util.getMillis();

	public ImplantScreen() {
		super(Component.translatable("screen.implants_of_desire.title"));
	}

	@Override
	protected void init() {
		scale = Math.min(width / (float) IMAGE_WIDTH, height / (float) IMAGE_HEIGHT);
		left = (width - IMAGE_WIDTH * scale) / 2.0F;
		top = (height - IMAGE_HEIGHT * scale) / 2.0F;
		minecraft.getTextureManager().getTexture(BACKGROUND).setFilter(true, false);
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
					tooltip = Component.translatable("screen.implants_of_desire.empty_slot");
				}
			}
		}
		graphics.pose().popPose();

		renderPlayer(graphics);

		Component caption = selected == null
				? Component.translatable("screen.implants_of_desire.open")
				: Component.translatable(selected.key());
		graphics.drawCenteredString(font, caption, screenX(836), screenY(830) - font.lineHeight, 0xFFFF4055);
		if (tooltip != null) {
			graphics.renderTooltip(font, tooltip, mouseX, mouseY);
		}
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
		player.yBodyRot = 180.0F;
		player.setYRot(180.0F);
		player.setXRot(0.0F);
		player.yHeadRot = 180.0F;
		player.yHeadRotO = 180.0F;

		float size = 708 * scale / 2.3F * zoom;
		graphics.enableScissor(screenX(560), screenY(121), screenX(1115), screenY(829));
		InventoryScreen.renderEntityInInventory(graphics, screenX(836), screenY(475), size,
				new Vector3f(focusX, focusY, 0.0F), new Quaternionf().rotateZ((float) Math.PI), null, player);
		graphics.disableScissor();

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
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
