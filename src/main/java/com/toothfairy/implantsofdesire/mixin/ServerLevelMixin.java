package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.Archon;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public class ServerLevelMixin {
	@Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
	private void implants$slow(Entity entity, CallbackInfo info) {
		ServerLevel level = (ServerLevel) (Object) this;
		if (level.getGameTime() % Archon.SLOWDOWN != 0 && Archon.slowed(entity)) {
			// Keep hit protection running in normal time, so slowed creatures can still be fought.
			if (entity instanceof LivingEntity living) {
				if (living.invulnerableTime > 0) {
					living.invulnerableTime--;
				}
				if (living.hurtTime > 0) {
					living.hurtTime--;
				}
			}
			info.cancel();
		}
	}
}
