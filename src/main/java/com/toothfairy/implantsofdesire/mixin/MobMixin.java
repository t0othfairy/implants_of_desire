package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.Social;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public class MobMixin {
	@Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
	private void implants$camo(LivingEntity target, CallbackInfo info) {
		if (target != null && Social.unnoticed((Mob) (Object) this, target)) {
			info.cancel();
		}
	}
}
