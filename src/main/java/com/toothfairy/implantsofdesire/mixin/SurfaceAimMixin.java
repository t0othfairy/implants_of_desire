package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.Surface;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Looking and aiming turn together with the surface the player stands on. */
@Mixin(Entity.class)
public class SurfaceAimMixin {
	@Inject(method = "calculateViewVector", at = @At("RETURN"), cancellable = true)
	private void implants$look(float pitch, float yaw, CallbackInfoReturnable<Vec3> info) {
		if ((Object) this instanceof Player player) {
			int surface = Surface.of(player);
			if (surface != 0) {
				info.setReturnValue(Surface.rotate(Surface.rotation(surface), info.getReturnValue()));
			}
		}
	}

	@Inject(method = "getEyePosition()Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true)
	private void implants$eyes(CallbackInfoReturnable<Vec3> info) {
		implants$move(info, 1.0F);
	}

	@Inject(method = "getEyePosition(F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true)
	private void implants$eyesBetween(float partialTick, CallbackInfoReturnable<Vec3> info) {
		implants$move(info, partialTick);
	}

	private void implants$move(CallbackInfoReturnable<Vec3> info, float partialTick) {
		if ((Object) this instanceof Player player) {
			int surface = Surface.of(player);
			if (surface != 0) {
				Vec3 up = new Vec3(0, player.getEyeHeight(), 0);
				info.setReturnValue(player.getPosition(partialTick).add(Surface.feet(player, surface))
						.add(Surface.rotate(Surface.rotation(surface), up)));
			}
		}
	}
}
