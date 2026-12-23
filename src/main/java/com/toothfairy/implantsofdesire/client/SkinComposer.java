package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

/** Paints implant textures over a player's skin. */
public final class SkinComposer {
	private static final Map<String, ResourceLocation> CACHE = new HashMap<>();
	/** Base layer areas {x, y, width, height} and the offset to their outer layer. */
	private static final int[][] LAYERS = {
			{0, 0, 32, 16, 32, 0}, {16, 16, 24, 16, 0, 16}, {40, 16, 16, 16, 0, 16},
			{0, 16, 16, 16, 0, 16}, {16, 48, 16, 16, -16, 0}, {32, 48, 16, 16, 16, 0}};

	/** True while the implant screen draws the player without clothes. */
	static boolean mannequin;

	public static PlayerSkin apply(UUID player, PlayerSkin skin) {
		List<String> implants = ClientState.slots(player).stream()
				.filter(ImplantsOfDesire.IMPLANTS::containsKey).sorted().toList();
		if (implants.isEmpty() && !mannequin || !RenderSystem.isOnRenderThread()) {
			return skin;
		}
		boolean bare = mannequin;
		String key = skin.texture() + "|" + bare + "|" + String.join(",", implants);
		ResourceLocation texture = CACHE.computeIfAbsent(key, k -> compose(skin.texture(), implants, bare));
		if (bare && !texture.equals(skin.texture())) {
			return new PlayerSkin(texture, null, null, null, skin.model(), skin.secure());
		}
		if (texture.equals(skin.texture())) {
			return skin;
		}
		return new PlayerSkin(texture, skin.textureUrl(), skin.capeTexture(), skin.elytraTexture(), skin.model(), skin.secure());
	}

	/** Returns the original location if the skin cannot be processed. */
	private static ResourceLocation compose(ResourceLocation base, List<String> implants, boolean bare) {
		Minecraft client = Minecraft.getInstance();
		RenderSystem.bindTexture(client.getTextureManager().getTexture(base).getId());
		if (GlStateManager._getTexLevelParameter(3553, 0, 4096) != 64
				|| GlStateManager._getTexLevelParameter(3553, 0, 4097) != 64) {
			return base;
		}
		NativeImage result = new NativeImage(64, 64, false);
		result.downloadTexture(0, false);
		if (bare) {
			undress(result);
		}
		for (String implant : implants) {
			ResourceLocation path = ImplantsOfDesire.id("textures/implant/" + implant + ".png");
			try (InputStream stream = client.getResourceManager().open(path);
					NativeImage overlay = NativeImage.read(stream)) {
				paint(result, overlay);
			} catch (Exception e) {
				ImplantsOfDesire.LOGGER.warn("Cannot apply implant texture {}", path, e);
			}
		}
		return client.getTextureManager().register("implant_skin", new DynamicTexture(result));
	}

	/** Keeps the head, paints the rest in the face's skin colour with dark shorts. */
	private static void undress(NativeImage skin) {
		int tone = skin.getPixelRGBA(9, 13) | 0xFF000000;
		int shorts = 0xFF1C1A1A;
		skin.fillRect(0, 16, 64, 48, 0);
		skin.fillRect(16, 16, 24, 16, tone);
		skin.fillRect(40, 16, 16, 16, tone);
		skin.fillRect(0, 16, 16, 16, tone);
		skin.fillRect(16, 48, 16, 16, tone);
		skin.fillRect(32, 48, 16, 16, tone);
		skin.fillRect(16, 29, 24, 3, shorts);
		skin.fillRect(0, 20, 16, 4, shorts);
		skin.fillRect(16, 52, 16, 4, shorts);
	}

	private static void paint(NativeImage skin, NativeImage overlay) {
		for (int x = 0; x < 64; x++) {
			for (int y = 0; y < 64; y++) {
				int color = overlay.getPixelRGBA(x, y);
				if (color >>> 24 == 0) {
					continue;
				}
				skin.setPixelRGBA(x, y, color);
				// An implant on the base layer must not be hidden by the outer layer above it.
				for (int[] area : LAYERS) {
					if (x >= area[0] && x < area[0] + area[2] && y >= area[1] && y < area[1] + area[3]
							&& overlay.getPixelRGBA(x + area[4], y + area[5]) >>> 24 == 0) {
						skin.setPixelRGBA(x + area[4], y + area[5], 0);
					}
				}
			}
		}
	}
}
