package com.toothfairy.implantsofdesire.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.toothfairy.implantsofdesire.client.CamoRenderer;
import com.toothfairy.implantsofdesire.client.ClientState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A camouflaged player has no normal model, armour, shadow or name tag. */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private <E extends Entity> void implants$camo(E entity, double x, double y, double z, float yaw, float partialTick,
			PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
		if (CamoRenderer.renderingWorld && entity instanceof Player player && ClientState.hidden(player.getUUID())) {
			info.cancel();
		}
	}
}
