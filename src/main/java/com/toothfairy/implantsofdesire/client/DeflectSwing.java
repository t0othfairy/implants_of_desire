package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.mixin.MinecraftAccessor;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.HitResult;

/** The strike animation when a projectile is knocked away without a click. */
final class DeflectSwing {
	static long clickedAt;

	static void play() {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;
		if (player == null || Util.getMillis() - clickedAt < 300) {
			return;
		}
		boolean melee = player.getMainHandItem()
				.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers().stream()
				.anyMatch(entry -> entry.attribute().is(Attributes.ATTACK_DAMAGE));
		// A real attack into the air lets combat mods play the weapon's own animation.
		// Never at a block or a creature, and never with a gun.
		if (melee && client.screen == null && client.hitResult != null && client.hitResult.getType() == HitResult.Type.MISS) {
			MinecraftAccessor attack = (MinecraftAccessor) client;
			attack.implants$setMissTime(0);
			attack.implants$startAttack();
			attack.implants$setMissTime(0);
		} else {
			player.swing(InteractionHand.MAIN_HAND);
		}
	}
}
