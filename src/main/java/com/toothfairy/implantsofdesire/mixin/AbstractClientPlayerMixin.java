package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.client.SkinComposer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public class AbstractClientPlayerMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void implants$skin(CallbackInfoReturnable<PlayerSkin> info) {
		AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
		info.setReturnValue(SkinComposer.apply(player.getUUID(), info.getReturnValue()));
	}
}
