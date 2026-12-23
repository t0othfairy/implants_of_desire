package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.Archon;
import com.toothfairy.implantsofdesire.client.ClientState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {
	@Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
	private void implants$slow(Entity entity, CallbackInfo info) {
		ClientLevel level = (ClientLevel) (Object) this;
		if (!(entity instanceof Player) && level.getGameTime() % Archon.SLOWDOWN != 0 && ClientState.slowed(entity)) {
			info.cancel();
		}
	}
}
