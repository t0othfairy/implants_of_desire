package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.client.CamoRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Menus show a camouflaged player as usual. */
@Mixin(InventoryScreen.class)
public class InventoryScreenMixin {
	@Inject(method = "renderEntityInInventory", at = @At("HEAD"))
	private static void implants$enter(GuiGraphics graphics, float x, float y, float scale, Vector3f translate,
			Quaternionf pose, Quaternionf camera, LivingEntity entity, CallbackInfo info) {
		CamoRenderer.inMenu = true;
	}

	@Inject(method = "renderEntityInInventory", at = @At("RETURN"))
	private static void implants$leave(GuiGraphics graphics, float x, float y, float scale, Vector3f translate,
			Quaternionf pose, Quaternionf camera, LivingEntity entity, CallbackInfo info) {
		CamoRenderer.inMenu = false;
	}
}
