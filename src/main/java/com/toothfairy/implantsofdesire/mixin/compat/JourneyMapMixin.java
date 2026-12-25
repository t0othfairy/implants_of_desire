package com.toothfairy.implantsofdesire.mixin.compat;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

@Pseudo
@Mixin(targets = "journeymap.client.ui.UIManager", remap = false)
public class JourneyMapMixin {
	@Inject(method = "drawMiniMap", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void implants$inject(CallbackInfo info) {
		info.cancel();
	}
}
