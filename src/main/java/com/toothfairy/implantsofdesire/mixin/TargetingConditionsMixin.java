package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.Social;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TargetingConditions.class)
public class TargetingConditionsMixin {
	@Inject(method = "test", at = @At("HEAD"), cancellable = true)
	private void implants$camo(LivingEntity attacker, LivingEntity target, CallbackInfoReturnable<Boolean> info) {
		if (attacker != null && Social.unnoticed(attacker, target)) {
			info.setReturnValue(false);
		}
	}
}
