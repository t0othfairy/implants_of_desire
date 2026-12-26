package com.toothfairy.implantsofdesire.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Holding on to a ceiling must not count as illegal flying on servers. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface FlightCheckAccessor {
	@Accessor("aboveGroundTickCount")
	void implants$setAboveGroundTicks(int ticks);
}
