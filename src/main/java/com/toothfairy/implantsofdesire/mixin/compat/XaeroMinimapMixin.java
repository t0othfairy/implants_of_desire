package com.toothfairy.implantsofdesire.mixin.compat;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

@Pseudo
@Mixin(targets = "xaero.common.minimap.render.MinimapRenderer", remap = false)
public class XaeroMinimapMixin {
	@Inject(method = "renderMinimap", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void implants$inject(CallbackInfo info) {
		info.cancel();
	}
}
