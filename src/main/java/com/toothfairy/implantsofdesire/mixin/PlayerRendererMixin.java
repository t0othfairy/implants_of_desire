package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.client.ClientState;
import net.minecraft.client.player.AbstractClientPlayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerRenderer.class)
public class PlayerRendererMixin {
	/** A quick sidestep and back while dodging. */
	@Inject(method = "getRenderOffset(Lnet/minecraft/client/player/AbstractClientPlayer;F)Lnet/minecraft/world/phys/Vec3;",
			at = @At("RETURN"), cancellable = true)
	private void implants$dodge(AbstractClientPlayer player, float partialTick, CallbackInfoReturnable<Vec3> info) {
		float progress = ClientState.dodgeProgress(player.getUUID());
		if (progress >= 0) {
			float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
			double shift = Math.sin(progress * Math.PI * 2) * 0.2;
			info.setReturnValue(info.getReturnValue().add(Mth.cos(yaw) * shift, 0, Mth.sin(yaw) * shift));
		}
	}

	/** No bare arm in first person while camouflaged. */
	@Inject(method = {"renderRightHand", "renderLeftHand"}, at = @At("HEAD"), cancellable = true)
	private void implants$hand(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, CallbackInfo info) {
		if (ClientState.hidden(player.getUUID())) {
			info.cancel();
		}
	}
}
