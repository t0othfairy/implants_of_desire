package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.toothfairy.implantsofdesire.ImplantData;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import java.util.Comparator;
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
	private static final List<String> TEXTURED = List.of("sixth_sense_stimulator", "radiator_plate", "archon_accelerator", "chip_slot");
	private static final Map<String, ResourceLocation> CACHE = new HashMap<>();
	/** Base layer areas {x, y, width, height} and the offset to their outer layer. */
	private static final int[][] LAYERS = {
			{0, 0, 32, 16, 32, 0}, {16, 16, 24, 16, 0, 16}, {40, 16, 16, 16, 0, 16},
			{0, 16, 16, 16, 0, 16}, {16, 48, 16, 16, -16, 0}, {32, 48, 16, 16, 16, 0}};

	public static PlayerSkin apply(UUID player, PlayerSkin skin) {
		// Prosthetics go first, so that other implants are painted on top of them.
		List<String> implants = ClientState.slots(player).stream()
				.filter(value -> TEXTURED.contains(value) || ImplantData.isProsthetic(ImplantData.idOf(value)))
				.sorted(Comparator.comparing((String value) -> !ImplantData.isProsthetic(ImplantData.idOf(value)))
						.thenComparing(value -> value))
				.toList();
		Network.Social social = ClientState.social(player);
		int call = social == null ? 0 : social.call();
		long blink = call != 0 && Util.getMillis() % 700 < 450 ? social.callEyes() : 0L;
		int color = blink == 0 ? 0 : EYE_COLORS[call - 1];
		if (implants.isEmpty() && blink == 0 || !RenderSystem.isOnRenderThread()) {
			return skin;
		}
		boolean slim = skin.model() == PlayerSkin.Model.SLIM;
		String key = skin.texture() + "|" + slim + "|" + String.join(",", implants) + "|" + blink + "|" + color;
		ResourceLocation texture = CACHE.computeIfAbsent(key, k -> compose(skin.texture(), implants, slim, blink, color));
		if (texture.equals(skin.texture())) {
			return skin;
		}
		return new PlayerSkin(texture, skin.textureUrl(), skin.capeTexture(), skin.elytraTexture(), skin.model(), skin.secure());
	}

	/** Returns the original location if the skin cannot be processed. */
	private static ResourceLocation compose(ResourceLocation base, List<String> implants, boolean slim, long blink, int color) {
		Minecraft client = Minecraft.getInstance();
		RenderSystem.bindTexture(client.getTextureManager().getTexture(base).getId());
		if (GlStateManager._getTexLevelParameter(3553, 0, 4096) != 64
				|| GlStateManager._getTexLevelParameter(3553, 0, 4097) != 64) {
			return base;
		}
		NativeImage result = new NativeImage(64, 64, false);
		result.downloadTexture(0, false);
		for (String value : implants) {
			String implant = ImplantData.idOf(value);
			boolean prosthetic = ImplantData.isProsthetic(implant);
			ResourceLocation path = ImplantsOfDesire.id("textures/implant/" + implant
					+ (prosthetic ? slim ? "_slim" : "_wide" : "") + ".png");
			try (InputStream stream = client.getResourceManager().open(path);
					NativeImage overlay = NativeImage.read(stream)) {
				if (prosthetic) {
					replace(result, overlay, implant.endsWith("_arms") ? ARM_AREAS : LEG_AREAS, value);
				} else {
					paint(result, overlay);
				}
			} catch (Exception e) {
				ImplantsOfDesire.LOGGER.warn("Cannot apply implant texture {}", path, e);
			}
		}
		for (int i = 0; i < 64; i++) {
			if ((blink >>> i & 1L) != 0) {
				result.setPixelRGBA(8 + i % 8, 8 + i / 8, color);
				result.setPixelRGBA(40 + i % 8, 8 + i / 8, 0);
			}
		}
		return client.getTextureManager().register("implant_skin", new DynamicTexture(result));
	}

	/** Incoming, outgoing, talking; ABGR. */
	private static final int[] EYE_COLORS = {0xFF379BFF, 0xFF00FFF2, 0xFFC5D135};
	/** Corners of the 16x16 areas {base, outer} of the right and the left limb. */
	private static final int[][][] ARM_AREAS = {{{40, 16}, {40, 32}}, {{32, 48}, {48, 48}}};
	private static final int[][][] LEG_AREAS = {{{0, 16}, {0, 32}}, {{16, 48}, {0, 48}}};

	/** A prosthetic takes the place of the whole limb, both skin layers. */
	private static void replace(NativeImage skin, NativeImage limb, int[][][] areas, String value) {
		for (int side = 0; side < 2; side++) {
			if (side == 0 && value.endsWith("@L") || side == 1 && value.endsWith("@R")) {
				continue;
			}
			for (int[] corner : areas[side]) {
				for (int x = corner[0]; x < corner[0] + 16; x++) {
					for (int y = corner[1]; y < corner[1] + 16; y++) {
						skin.setPixelRGBA(x, y, limb.getPixelRGBA(x, y));
					}
				}
			}
		}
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
