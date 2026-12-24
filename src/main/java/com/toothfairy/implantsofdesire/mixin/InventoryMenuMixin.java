package com.toothfairy.implantsofdesire.mixin;

import com.toothfairy.implantsofdesire.Chips;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the chip slots after all vanilla ones. */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends AbstractContainerMenu {
	protected InventoryMenuMixin() {
		super(null, 0);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void implants$chips(Inventory inventory, boolean active, Player owner, CallbackInfo info) {
		for (int i = 0; i < Chips.COUNT; i++) {
			addSlot(Chips.slot(owner, i));
		}
	}
}
