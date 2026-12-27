package com.toothfairy.implantsofdesire.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.toothfairy.implantsofdesire.client.SurfaceView;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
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
		SurfaceView.View view = SurfaceView.of(player);
		if (!view.flat()) {
			pose.translate(view.feet.x, view.feet.y, view.feet.z);
			pose.mulPose(view.rotation);
		}
	}
}
