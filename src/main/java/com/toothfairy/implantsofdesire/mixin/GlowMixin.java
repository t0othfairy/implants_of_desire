package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.client.ScriptMode;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class GlowMixin {
	@Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
	private void implants$outline(Entity entity, CallbackInfoReturnable<Boolean> info) {
		if (ScriptMode.isHighlighted(entity)) {
			info.setReturnValue(true);
		}
	}
}
