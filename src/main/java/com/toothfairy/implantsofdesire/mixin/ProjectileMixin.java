package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.ImplantLogic;
import com.toothfairy.implantsofdesire.ImplantsOfDesire;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
public class ProjectileMixin {
	@Inject(method = "canHitEntity", at = @At("RETURN"), cancellable = true)
	private void implants$ignoreDodger(Entity target, CallbackInfoReturnable<Boolean> info) {
		if (info.getReturnValueZ() && target instanceof Player player
				&& (player.level().isClientSide
						? ImplantsOfDesire.clientPassThrough.test(player)
						: ImplantLogic.hasDodged(player, (Projectile) (Object) this))) {
			info.setReturnValue(false);
		}
	}

	@Inject(method = "hitTargetOrDeflectSelf", at = @At("HEAD"), cancellable = true)
	private void implants$dodge(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> info) {
		if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof ServerPlayer player
				&& ImplantLogic.dodgeProjectile(player, (Projectile) (Object) this)) {
			info.setReturnValue(ProjectileDeflection.NONE);
		}
	}

	/** Arrows and thrown things leave along the turned aim. */
	@Inject(method = "shootFromRotation", at = @At("HEAD"), cancellable = true)
	private void implants$surface(Entity shooter, float pitch, float yaw, float roll, float velocity, float inaccuracy,
			org.spongepowered.asm.mixin.injection.callback.CallbackInfo info) {
		if (shooter instanceof Player player && com.toothfairy.implantsofdesire.Surface.of(player) != 0) {
			net.minecraft.world.phys.Vec3 look = player.getLookAngle();
			((Projectile) (Object) this).shoot(look.x, look.y, look.z, velocity, inaccuracy);
			info.cancel();
		}
	}
}
