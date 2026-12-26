package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/** A completely black figure with black glitches, as cyber eyes and cameras see the face panel. */
public final class SilentRenderer {
	/** Is the viewer of the current picture one who sees the effect? */
	public static boolean visibleToViewer() {
		Minecraft client = Minecraft.getInstance();
		return client.player != null && (cameraView(client)
				|| com.toothfairy.implantsofdesire.ImplantData.hasEyes(ClientState.slots(client.player.getUUID())));
	}

	private static boolean cameraView(Minecraft client) {
		// Looking through a camera, or a camera mod drawing its own picture.
		return client.getCameraEntity() != client.player && !client.player.isSpectator()
				|| client.getEntityRenderDispatcher().camera != client.gameRenderer.getMainCamera()
				|| !Shaderpacks.inUse() && GL11.glGetInteger(0x8CA6) != client.getMainRenderTarget().frameBufferId;
	}

	public static void draw(AbstractClientPlayer player, double x, double y, double z, float partial,
			PoseStack pose, MultiBufferSource buffers) {
		if (player.isInvisible() || player.isSpectator()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		PlayerRenderer renderer = (PlayerRenderer) client.getEntityRenderDispatcher().getRenderer(player);
		ModelCapture model = ModelCapture.of(renderer, player, partial, pose, x, y, z);
		if (model.isEmpty()) {
			return;
		}
		// Black times any texture is black; the texture only gives the shape.
		model.draw(buffers.getBuffer(RenderType.entityCutoutNoCull(player.getSkin().texture())), 0, 0, 0, 0xFF000000, 0, 0);
		if (Shaderpacks.shadowPass()) {
			return;
		}

		VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
		RandomSource random = RandomSource.create(Util.getMillis() / 90 * 31 + player.getId());
		Matrix4f matrix = pose.last().pose();
		Vector3f foot = matrix.transformPosition(new Vector3f((float) x, (float) y, (float) z));
		// Slices of the body jumping sideways.
		for (int i = 0; i < 3; i++) {
			float from = foot.y + random.nextFloat() * 1.8F;
			model.drawSlice(out, random.nextFloat() * 0.5F - 0.25F, random.nextFloat() * 0.5F - 0.25F,
					0xB0000000, from, from + 0.25F);
		}
		// Black fragments around.
		Vector3f right = client.getEntityRenderDispatcher().cameraOrientation().transform(new Vector3f(1, 0, 0));
		Vector3f up = client.getEntityRenderDispatcher().cameraOrientation().transform(new Vector3f(0, 1, 0));
		for (int i = 0; i < 14; i++) {
			Vector3f centre = new Vector3f((float) x + random.nextFloat() * 1.4F - 0.7F,
					(float) y + random.nextFloat() * 2.1F, (float) z + random.nextFloat() * 1.4F - 0.7F);
			float width = 0.03F + random.nextFloat() * 0.14F;
			float height = 0.008F + random.nextFloat() * 0.03F;
			for (int[] corner : new int[][] {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) {
				Vector3f point = new Vector3f(centre).add(new Vector3f(right).mul(width * corner[0]))
						.add(new Vector3f(up).mul(height * corner[1]));
				out.addVertex(matrix, point.x, point.y, point.z)
						.setColor(0xD0000000)
						.setUv(9.5F / 64.0F, 13.5F / 64.0F)
						.setOverlay(OverlayTexture.NO_OVERLAY)
						.setLight(15728880)
						.setNormal(0.0F, 1.0F, 0.0F);
			}
		}
	}
}
