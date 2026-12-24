package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

/**
 * Lets the game pose and draw the player model, and keeps only that model. This way swimming, crawling,
 * sleeping and elytra flight look the same as usual.
 */
final class ModelCapture extends SinkConsumer {
	/** x, y, z, u, v, normal x, y, z for every vertex. */
	private final FloatArrayList data = new FloatArrayList(2048);

	static ModelCapture of(PlayerRenderer renderer, AbstractClientPlayer player, float partialTick, PoseStack pose,
			double x, double y, double z) {
		ModelCapture capture = new ModelCapture();
		boolean[] first = {true};
		// The body model is always the first thing the renderer asks a buffer for.
		MultiBufferSource source = type -> {
			VertexConsumer target = first[0] ? capture : SinkConsumer.NOTHING;
			first[0] = false;
			return target;
		};
		Vec3 offset = renderer.getRenderOffset(player, partialTick);
		pose.pushPose();
		pose.translate(x + offset.x, y + offset.y, z + offset.z);
		renderer.render(player, player.getViewYRot(partialTick), partialTick, pose, source, 15728880);
		pose.popPose();
		return capture;
	}

	@Override
	public VertexConsumer addVertex(float x, float y, float z) {
		data.add(x);
		data.add(y);
		data.add(z);
		return this;
	}

	@Override
	public VertexConsumer setUv(float u, float v) {
		data.add(u);
		data.add(v);
		return this;
	}

	@Override
	public VertexConsumer setNormal(float x, float y, float z) {
		data.add(x);
		data.add(y);
		data.add(z);
		return this;
	}

	boolean isEmpty() {
		return data.size() < 8;
	}

	/** Like draw, but only the horizontal slice between the two heights. */
	void drawSlice(VertexConsumer out, double dx, double dz, int color, float from, float to) {
		for (int i = 0; i + 31 < data.size(); i += 32) {
			float height = data.getFloat(i + 1);
			if (height < from || height > to) {
				continue;
			}
			for (int v = i; v < i + 32; v += 8) {
				out.addVertex((float) (data.getFloat(v) + dx), data.getFloat(v + 1), (float) (data.getFloat(v + 2) + dz))
						.setColor(color)
						.setUv(data.getFloat(v + 3), data.getFloat(v + 4))
						.setOverlay(OverlayTexture.NO_OVERLAY)
						.setLight(15728880)
						.setNormal(data.getFloat(v + 5), data.getFloat(v + 6), data.getFloat(v + 7));
			}
		}
	}

	/** Writes the model again, moved by (dx, dy, dz) and with its surface rippling by the given amount. */
	void draw(VertexConsumer out, double dx, double dy, double dz, int color, float ripple, float time) {
		for (int i = 0; i + 7 < data.size(); i += 8) {
			float x = data.getFloat(i);
			float y = data.getFloat(i + 1);
			float z = data.getFloat(i + 2);
			float wave = ripple == 0 ? 0 : (float) Math.sin(y * 17.0F + time) * ripple;
			out.addVertex((float) (x + dx) + wave, (float) (y + dy), (float) (z + dz) + wave)
					.setColor(color)
					.setUv(data.getFloat(i + 3), data.getFloat(i + 4))
					.setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(15728880)
					.setNormal(data.getFloat(i + 5), data.getFloat(i + 6), data.getFloat(i + 7));
		}
	}
}
