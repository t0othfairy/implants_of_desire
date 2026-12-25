package com.toothfairy.implantsofdesire.mixin.compat;

import com.toothfairy.implantsofdesire.Hacking;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

@Pseudo
@Mixin(targets = "net.geforcemods.securitycraft.entity.sentry.Sentry", remap = false)
public class SentryMixin {
	@Inject(method = "isTargetingAllowedPlayer", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void implants$inject(LivingEntity target, CallbackInfoReturnable<Boolean> info) {
		if (target != null && Hacking.isFriendly(target)) {
			info.setReturnValue(true);
		}
	}
}
