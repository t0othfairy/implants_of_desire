package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.toothfairy.implantsofdesire.Stats;
import net.minecraft.Util;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * In psychosis the player's own eyes dart around, with translucent copies in the colours of the skin.
 * In the second stage the whole head does the same.
 */
public class EyeGlitchLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	public EyeGlitchLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
			float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
		int humanity = ClientState.humanity(player.getUUID());
		float rate = Stats.glitchRate(humanity);
		if (rate == 0 || player.isInvisible()) {
			return;
		}
		// Bursts of 0.7 s; they come more often when the psychosis is worse.
		long period = (long) (6000 / rate);
		if ((Util.getMillis() + player.getId() * 977L) % period > 700) {
			return;
		}
		RandomSource random = RandomSource.create(Util.getMillis() / 70 + player.getId());
		ResourceLocation skin = getTextureLocation(player);

		if (humanity <= Stats.SEVERE_PSYCHOSIS_HUMANITY) {
			VertexConsumer ghost = buffers.getBuffer(RenderType.entityTranslucent(skin));
			for (int copy = 1; copy <= 3; copy++) {
				pose.pushPose();
				pose.translate((random.nextFloat() - 0.5F) * 0.14F * copy, (random.nextFloat() - 0.5F) * 0.03F, 0.0F);
				int color = (120 - copy * 25) << 24 | 0xFFFFFF;
				getParentModel().head.render(pose, ghost, light, OverlayTexture.NO_OVERLAY, color);
				getParentModel().hat.render(pose, ghost, light, OverlayTexture.NO_OVERLAY, color);
				pose.popPose();
			}
		}

		long eyes = ClientState.eyes(player.getUUID());
		if (eyes == 0) {
			return;
		}
		pose.pushPose();
		getParentModel().head.translateAndRotate(pose);
		Matrix4f matrix = pose.last().pose();
		VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(skin));
		// Both halves of the face dart on their own, keeping the shape of each eye.
		float[] jumpX = {random.nextFloat() * 2 - 1, random.nextFloat() * 2 - 1};
		float[] jumpY = {random.nextFloat() - 0.5F, random.nextFloat() - 0.5F};
		for (int i = 0; i < 64; i++) {
			if ((eyes >>> i & 1L) == 0) {
				continue;
			}
			int column = i % 8;
			int row = i / 8;
			int side = column < 4 ? 0 : 1;
			float x = column - 4;
			float y = row - 8;
			for (int copy = 0; copy <= 3; copy++) {
				float spread = copy == 0 ? 1.0F : 1.0F + copy * 0.9F;
				float shiftX = jumpX[side] * spread;
				float shiftY = jumpY[side] * (copy == 0 ? 1.0F : 0.5F);
				int alpha = copy == 0 ? 225 : 130 - copy * 30;
				float z = -4.62F - copy * 0.02F;
				// Skin layer first, then whatever the outer layer has on the same pixel.
				quad(out, matrix, x + shiftX, y + shiftY, z, 8 + column, 8 + row, alpha);
				quad(out, matrix, x + shiftX, y + shiftY, z - 0.005F, 40 + column, 8 + row, alpha);
			}
		}
		pose.popPose();
	}

	/** One skin pixel, placed in front of the face; positions are in skin pixels. */
	private static void quad(VertexConsumer out, Matrix4f matrix, float x, float y, float z, int u, int v, int alpha) {
		float[][] corners = {{x, y}, {x, y + 1}, {x + 1, y + 1}, {x + 1, y}};
		for (float[] corner : corners) {
			out.addVertex(matrix, corner[0] / 16.0F, corner[1] / 16.0F, z / 16.0F)
					.setColor(alpha << 24 | 0xFFFFFF)
					.setUv((u + 0.5F) / 64.0F, (v + 0.5F) / 64.0F)
					.setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(15728880)
					.setNormal(0.0F, 0.0F, -1.0F);
		}
	}
}
