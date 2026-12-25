package com.toothfairy.implantsofdesire.client.terminal;

import com.mojang.blaze3d.platform.NativeImage;
import com.toothfairy.implantsofdesire.mixin.KeyMappingAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** A top-down map of the loaded world, and a shortcut into Xaero's or VoxelMap. */
final class MapApp implements TerminalApp {
	private static final int SIZE = 96;
	private int blocks = 2;
	private DynamicTexture texture;
	private ResourceLocation location;
	private long drawn;

	@Override
	public String id() {
		return "map";
	}

	/** The key with which a map mod opens its own full screen map. */
	private static KeyMapping modMap() {
		if (!FabricLoader.getInstance().isModLoaded("xaeroworldmap") && !FabricLoader.getInstance().isModLoaded("voxelmap")
				&& !FabricLoader.getInstance().isModLoaded("journeymap")) {
			return null;
		}
		for (KeyMapping key : Minecraft.getInstance().options.keyMappings) {
			String name = key.getName().toLowerCase(java.util.Locale.ROOT);
			if (name.contains("xaero_open_map") || name.contains("journeymap") && name.contains("map_toggle") || name.contains("voxelmap") && name.contains("menu")) {
				return key;
			}
		}
		return null;
	}

	@Override
	public void build(TerminalScreen screen, int x, int y, int width, int height) {
		drawn = 0;
		screen.button(x + width - 20, y + height - 38, 18, Component.literal("+"), () -> {
			blocks = Math.max(1, blocks / 2);
			drawn = 0;
		});
		screen.button(x + width - 20, y + height - 18, 18, Component.literal("-"), () -> {
			blocks = Math.min(4, blocks * 2);
			drawn = 0;
		});
		KeyMapping key = modMap();
		boolean journey = FabricLoader.getInstance().isModLoaded("journeymap");
		if (key != null || journey) {
			screen.button(x, y + height - 18, 76, Component.translatable("screen.implants_of_desire.mod_map"), () -> {
				screen.onClose();
				if (journey && openJourneyMap()) {
					return;
				}
				if (key != null) {
					((KeyMappingAccessor) key).implants$setClickCount(1);
				}
			});
		}
	}

	/** JourneyMap's full screen map is an ordinary screen. */
	private static boolean openJourneyMap() {
		try {
			Object map = Class.forName("journeymap.client.ui.fullscreen.Fullscreen").getConstructor().newInstance();
			Minecraft.getInstance().setScreen((net.minecraft.client.gui.screens.Screen) map);
			return true;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return false;
		}
	}

	private void redraw(Player player) {
		if (texture == null) {
			texture = new DynamicTexture(SIZE, SIZE, false);
			location = Minecraft.getInstance().getTextureManager().register("implant_map", texture);
		}
		NativeImage image = texture.getPixels();
		var level = player.level();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int px = 0; px < SIZE; px++) {
			int previous = 0;
			for (int pz = -1; pz < SIZE; pz++) {
				int x = player.getBlockX() + (px - SIZE / 2) * blocks;
				int z = player.getBlockZ() + (pz - SIZE / 2) * blocks;
				int rgb = 0x100306;
				int height = 0;
				if (level.hasChunk(x >> 4, z >> 4)) {
					// Under a ceiling, as in the Nether, look down from the player instead of from the sky.
					height = level.dimensionType().hasCeiling() ? player.getBlockY() + 1
							: level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
					pos.set(x, height, z);
					BlockState state = level.getBlockState(pos);
					for (int i = 0; i < 24 && state.getMapColor(level, pos).col == 0; i++) {
						pos.setY(--height);
						state = level.getBlockState(pos);
					}
					int color = state.getMapColor(level, pos).col;
					if (color != 0) {
						double shade = height > previous ? 0.85 : height < previous ? 0.55 : 0.7;
						rgb = (int) ((color >> 16 & 255) * shade) << 16 | (int) ((color >> 8 & 255) * shade) << 8
								| (int) ((color & 255) * shade);
					}
				}
				previous = height;
				if (pz >= 0) {
					image.setPixelRGBA(px, pz, 0xFF000000 | (rgb & 255) << 16 | rgb & 0xFF00 | rgb >> 16);
				}
			}
		}
		texture.upload();
	}

	@Override
	public void render(GuiGraphics graphics, int x, int y, int width, int height, int mouseX, int mouseY) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}
		if (Util.getMillis() - drawn > 1000) {
			redraw(client.player);
			drawn = Util.getMillis();
		}
		int size = Math.min(height - 12, width - 170);
		int left = x + width / 2 - size / 2;
		graphics.blit(location, left, y, size, size, 0, 0, SIZE, SIZE, SIZE, SIZE);
		graphics.renderOutline(left - 1, y - 1, size + 2, size + 2, 0xFFFF2A45);
		for (Player other : client.level.players()) {
			double px = left + size / 2.0 + (other.getX() - client.player.getX()) / blocks / SIZE * size;
			double pz = y + size / 2.0 + (other.getZ() - client.player.getZ()) / blocks / SIZE * size;
			if (other != client.player && !other.isInvisible() && px > left && px < left + size && pz > y && pz < y + size) {
				graphics.fill((int) px - 2, (int) pz - 2, (int) px + 2, (int) pz + 2, 0xFF35D1C5);
			}
		}
		// The player's arrow, turned the way they look.
		graphics.pose().pushPose();
		graphics.pose().translate(left + size / 2.0F, y + size / 2.0F, 0);
		graphics.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(client.player.getYRot() + 180));
		for (int i = 0; i < 8; i++) {
			graphics.fill(-i / 2 - 1, -5 + i, i / 2 + 1, -4 + i, 0xFFFF2A45);
		}
		graphics.pose().popPose();
		graphics.drawString(client.font, "N", left + size - 9, y + 3, 0xFFFF4055);
		graphics.drawString(client.font, client.player.getBlockX() + " " + client.player.getBlockY() + " "
				+ client.player.getBlockZ(), left, y + size + 3, 0xFFFF8090);
	}
}
