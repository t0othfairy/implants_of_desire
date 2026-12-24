package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.client.Jumps;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public class KeyboardInputMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void implants$jumps(boolean slowDown, float factor, CallbackInfo info) {
		Jumps.apply((Input) (Object) this);
	}
}
