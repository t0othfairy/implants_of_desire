package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import com.toothfairy.implantsofdesire.Stats;
import net.minecraft.Util;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;

/** Glowing, translucent eyes that glitch off to the sides, for players in psychosis. */
public class EyeGlitchLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private static final ResourceLocation WHITE = ImplantsOfDesire.id("textures/misc/white.png");

	public EyeGlitchLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
			float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
		float rate = Stats.glitchRate(ClientState.humanity(player.getUUID()));
		long eyes = ClientState.eyes(player.getUUID());
		if (rate == 0 || eyes == 0 || player.isInvisible()) {
			return;
		}
		// Bursts of 0.7 s; they come more often when the psychosis is worse.
		long period = (long) (6000 / rate);
		if ((Util.getMillis() + player.getId() * 977L) % period > 700) {
			return;
		}
		RandomSource random = RandomSource.create(Util.getMillis() / 70 + player.getId());
		pose.pushPose();
		getParentModel().head.translateAndRotate(pose);
		Matrix4f matrix = pose.last().pose();
		VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
		for (int i = 0; i < 64; i++) {
			if ((eyes >>> i & 1L) == 0) {
				continue;
			}
			float x = i % 8 - 4;
			float y = i / 8 - 8;
			float outward = x < 0 ? -1 : 1;
			quad(out, matrix, x - 0.25F, y - 0.25F, 1.5F, 1.5F, -4.58F, 0x38FF2050);
			quad(out, matrix, x, y, 1, 1, -4.6F, 0x90FF2050);
			// Torn copies flying off to the side.
			for (int copy = 1; copy <= 3; copy++) {
				float shift = outward * copy * (0.5F + random.nextFloat() * 1.2F);
				int color = (100 - copy * 25) << 24 | (copy % 2 == 0 ? 0xFF2050 : 0x30E8FF);
				quad(out, matrix, x + shift, y + random.nextFloat() * 0.6F - 0.3F, 1.2F, 0.45F, -4.6F - copy * 0.02F, color);
			}
		}
		pose.popPose();
	}

	/** Sizes are in skin pixels. */
	private static void quad(VertexConsumer out, Matrix4f matrix, float x, float y, float width, float height, float z,
			int color) {
		float[][] corners = {{x, y}, {x, y + height}, {x + width, y + height}, {x + width, y}};
		for (float[] corner : corners) {
			out.addVertex(matrix, corner[0] / 16.0F, corner[1] / 16.0F, z / 16.0F)
					.setColor(color)
					.setUv(0.5F, 0.5F)
					.setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(15728880)
					.setNormal(0.0F, 0.0F, -1.0F);
		}
	}
}
