package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import com.toothfairy.implantsofdesire.Network;
import net.minecraft.Util;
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
	private static final List<String> TEXTURED = List.of("sixth_sense_stimulator", "radiator_plate");
	/** Incoming, outgoing, active; in the image's ABGR order. */
	private static final int[] EYE_COLORS = {0xFF379BFF, 0xFF00FFF2, 0xFFC5D135};
	private static final Map<String, ResourceLocation> CACHE = new HashMap<>();
	/** Base layer areas {x, y, width, height} and the offset to their outer layer. */
	private static final int[][] LAYERS = {
			{0, 0, 32, 16, 32, 0}, {16, 16, 24, 16, 0, 16}, {40, 16, 16, 16, 0, 16},
			{0, 16, 16, 16, 0, 16}, {16, 48, 16, 16, -16, 0}, {32, 48, 16, 16, 16, 0}};

	public static PlayerSkin apply(UUID player, PlayerSkin skin) {
		List<String> implants = ClientState.slots(player).stream()
				.filter(TEXTURED::contains).sorted().toList();
		// Marked eye pixels blink while there is a call.
		Network.Social social = ClientState.social(player);
		boolean lit = social != null && social.call() != 0 && social.eyes() != 0
				&& ClientState.slots(player).contains(ImplantsOfDesire.EYES.implantId) && Util.getMillis() % 700 < 450;
		long eyes = lit ? social.eyes() : 0L;
		int color = lit ? EYE_COLORS[Math.floorMod(social.call() - 1, 3)] : 0;
		if (implants.isEmpty() && eyes == 0 || !RenderSystem.isOnRenderThread()) {
			return skin;
		}
		String key = skin.texture() + "|" + String.join(",", implants) + "|" + eyes + "|" + color;
		ResourceLocation texture = CACHE.computeIfAbsent(key, k -> compose(skin.texture(), implants, eyes, color));
		if (texture.equals(skin.texture())) {
			return skin;
		}
		return new PlayerSkin(texture, skin.textureUrl(), skin.capeTexture(), skin.elytraTexture(), skin.model(), skin.secure());
	}

	/** Returns the original location if the skin cannot be processed. */
	private static ResourceLocation compose(ResourceLocation base, List<String> implants, long eyes, int color) {
		Minecraft client = Minecraft.getInstance();
		RenderSystem.bindTexture(client.getTextureManager().getTexture(base).getId());
		if (GlStateManager._getTexLevelParameter(3553, 0, 4096) != 64
				|| GlStateManager._getTexLevelParameter(3553, 0, 4097) != 64) {
			return base;
		}
		NativeImage result = new NativeImage(64, 64, false);
		result.downloadTexture(0, false);
		for (String implant : implants) {
			ResourceLocation path = ImplantsOfDesire.id("textures/implant/" + implant + ".png");
			try (InputStream stream = client.getResourceManager().open(path);
					NativeImage overlay = NativeImage.read(stream)) {
				paint(result, overlay);
			} catch (Exception e) {
				ImplantsOfDesire.LOGGER.warn("Cannot apply implant texture {}", path, e);
			}
		}
		for (int i = 0; i < 64; i++) {
			if ((eyes >>> i & 1L) != 0) {
				result.setPixelRGBA(8 + i % 8, 8 + i / 8, color);
				result.setPixelRGBA(40 + i % 8, 8 + i / 8, 0);
			}
		}
		return client.getTextureManager().register("implant_skin", new DynamicTexture(result));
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
