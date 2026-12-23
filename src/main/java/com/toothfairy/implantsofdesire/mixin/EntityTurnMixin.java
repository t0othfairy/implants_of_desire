package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.client.ClientState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A player caught in slowed time also turns the camera slowly. */
@Mixin(Entity.class)
public class EntityTurnMixin {
	@ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private double implants$yaw(double amount) {
		return slow(amount);
	}

	@ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private double implants$pitch(double amount) {
		return slow(amount);
	}

	private double slow(double amount) {
		return (Object) this instanceof LocalPlayer player && ClientState.slowed(player) ? amount * 0.05 : amount;
	}
}
