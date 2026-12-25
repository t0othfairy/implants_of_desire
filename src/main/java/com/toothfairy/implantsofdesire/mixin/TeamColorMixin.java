package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.client.ScriptMode;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class TeamColorMixin {
	@Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
	private void implants$red(CallbackInfoReturnable<Integer> info) {
		Entity entity = (Entity) (Object) this;
		if (entity.level().isClientSide && ScriptMode.isHighlighted(entity)) {
			info.setReturnValue(0xFF1028);
		}
	}
}
