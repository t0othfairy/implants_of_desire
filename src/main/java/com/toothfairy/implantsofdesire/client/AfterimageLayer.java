package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Translucent red and black copies on both sides of a dodging player. */
public class AfterimageLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	public AfterimageLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
			float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
		float progress = ClientState.dodgeProgress(player.getUUID());
		if (progress < 0) {
			return;
		}
		int alpha = (int) (170 * (1.0F - progress));
		float distance = 0.45F + 0.45F * progress;
		for (int side : new int[] {-1, 1}) {
			pose.pushPose();
			pose.translate(side * distance, 0.0F, 0.0F);
			getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(player))),
					light, OverlayTexture.NO_OVERLAY, alpha << 24 | (side < 0 ? 0xB01018 : 0x380408));
			pose.popPose();
		}
	}
}
