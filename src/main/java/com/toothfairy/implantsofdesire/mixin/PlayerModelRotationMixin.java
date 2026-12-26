package com.toothfairy.implantsofdesire.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.toothfairy.implantsofdesire.Network;
import com.toothfairy.implantsofdesire.client.ClientState;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.Direction;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Turns the model so its feet are on the wall or ceiling; copies and camouflage follow along. */
@Mixin(PlayerRenderer.class)
public class PlayerModelRotationMixin {
	@Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
			at = @At("HEAD"))
	private void implants$surface(AbstractClientPlayer player, PoseStack pose, float bob, float yaw, float partialTick,
			float scale, CallbackInfo info) {
		Network.Look look = ClientState.look(player.getUUID());
		if (look == null || look.surface() == 0) {
			return;
		}
		float height = player.getBbHeight();
		if (look.surface() == 1) {
			pose.translate(0.0F, height, 0.0F);
			pose.mulPose(new Quaternionf().rotationZ((float) Math.PI));
		} else {
			Direction wall = Direction.from2DDataValue(look.surface() - 2);
			// Feet at the wall, head pointing away from it.
			pose.translate(wall.getStepX() * 0.3F, height / 2, wall.getStepZ() * 0.3F);
			pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0),
					new Vector3f(-wall.getStepX(), 0, -wall.getStepZ())));
		}
	}
}
