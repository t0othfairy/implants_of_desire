package com.toothfairy.implantsofdesire;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Numbers that follow from the installed implants. Shared by server and client. */
public final class Stats {
	public static final int PSYCHOSIS_HUMANITY = 10;

	public static final int SEVERE_PSYCHOSIS_HUMANITY = -15;

	/** How many times more often than the original rhythm the screen glitches. */
	public static float glitchRate(int humanity) {
		if (humanity > PSYCHOSIS_HUMANITY) {
			return 0.0F;
		}
		return humanity <= SEVERE_PSYCHOSIS_HUMANITY ? 1.5F * 2.5F : 1.5F;
	}

	/** A weapon is whatever hits for more than 3 while held. */
	public static boolean holdsWeapon(Player player) {
		double damage = 1.0;
		for (ItemAttributeModifiers.Entry entry : player.getMainHandItem()
				.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
			if (entry.attribute().is(Attributes.ATTACK_DAMAGE)
					&& entry.modifier().operation() == AttributeModifier.Operation.ADD_VALUE) {
				damage += entry.modifier().amount();
			}
		}
		return damage > 3.0;
	}

	public static int humanity(List<String> slots) {
		int cost = 0;
		for (String name : slots) {
			ImplantItem implant = ImplantsOfDesire.IMPLANTS.get(ImplantData.idOf(name));
			if (implant != null) {
				cost += implant.cost;
			}
		}
		return 100 - cost;
	}

	public static float maxHeat(List<String> slots) {
		return 100.0F + (slots.contains(ImplantLogic.RADIATOR) ? 10.0F : 0.0F)
				+ (slots.contains("jotun_blood") ? 40.0F : 0.0F);
	}

	public static float coolingPerSecond(List<String> slots) {
		return (slots.contains(ImplantLogic.RADIATOR) ? 4.0F : 2.0F) + (slots.contains("jotun_blood") ? 5.0F : 0.0F);
	}
}
