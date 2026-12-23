package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.Archon;
import com.toothfairy.implantsofdesire.client.ClientState;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Stretches the movement of one tick over all the frames until the next, so slow motion is smooth. */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
	@ModifyVariable(method = "renderEntity", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float implants$slow(float partialTick, Entity entity) {
		if (!(entity instanceof Player) && ClientState.slowed(entity)) {
			return (entity.level().getGameTime() % Archon.SLOWDOWN + partialTick) / Archon.SLOWDOWN;
		}
		return partialTick;
	}
}
