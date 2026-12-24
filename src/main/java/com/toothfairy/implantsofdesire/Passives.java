package com.toothfairy.implantsofdesire;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Implants that only change the body's numbers. */
final class Passives {
	/** The speed rolled when the accelerator kicked in. */
	private static final Map<ServerPlayer, Double> ROLLS = new WeakHashMap<>();

	static void tick(ServerPlayer player) {
		List<String> slots = ImplantLogic.get(player).slots();
		double speed = 0.0;
		float low = player.getMaxHealth() * 0.25F;
		if (slots.contains("emergency_accelerator") && player.isAlive() && player.getHealth() < low) {
			// 5-29% when it starts, growing by up to 10% more as health runs out.
			double roll = ROLLS.computeIfAbsent(player, p -> 0.05 + p.getRandom().nextInt(25) / 100.0);
			speed = roll + 0.10 * (1.0 - player.getHealth() / low);
		} else {
			ROLLS.remove(player);
		}
		modify(player, Attributes.MOVEMENT_SPEED, "accelerator", speed,
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		modify(player, Attributes.FALL_DAMAGE_MULTIPLIER, "joints", slots.contains("bionic_joints") ? -0.2 : 0.0,
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		modify(player, Attributes.ARMOR, "bones", slots.contains("titanium_bones") ? 2.0 : 0.0,
				AttributeModifier.Operation.ADD_VALUE);
	}

	private static void modify(ServerPlayer player, Holder<Attribute> attribute, String name, double amount,
			AttributeModifier.Operation operation) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		ResourceLocation id = ImplantsOfDesire.id(name);
		AttributeModifier current = instance.getModifier(id);
		if (amount == 0.0) {
			if (current != null) {
				instance.removeModifier(id);
			}
		} else if (current == null || Math.abs(current.amount() - amount) > 0.001) {
			instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
		}
	}
}
