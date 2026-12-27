package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.client.ScriptMode;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The wheel picks scripts instead of hotbar slots while the script mode is on. */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void implants$scripts(long window, double x, double y, CallbackInfo info) {
		if (ScriptMode.active() && ScriptMode.canScroll()) {
			ScriptMode.scroll(y);
			info.cancel();
		}
	}
}
