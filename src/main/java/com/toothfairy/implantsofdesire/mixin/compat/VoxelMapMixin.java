package com.toothfairy.implantsofdesire.mixin.compat;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

@Pseudo
@Mixin(targets = "com.mamiyaotaru.voxelmap.Map", remap = false)
public class VoxelMapMixin {
	@Inject(method = "drawMinimap", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void implants$inject(CallbackInfo info) {
		info.cancel();
	}
}
