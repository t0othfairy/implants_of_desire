package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Network;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Charged leap (ankles) and double jump (tendons). */
public final class Jumps {
	/** Shorter presses are ordinary jumps; a full charge takes another 14 ticks. */
	private static final int TAP = 6;
	private static final int FULL = 20;
	private static int charge;
	private static int airTicks;
	private static boolean held;
	private static boolean doubled;

	public static void apply(Input input) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		GrappleRope.apply(input);
		GravityBoots.apply(input);
		boolean pressed = input.jumping;
		boolean first = pressed && !held;
		held = pressed;
		List<String> slots = ClientState.slots(player.getUUID());
		boolean free = !player.getAbilities().flying && !player.isInWater() && !player.isInLava()
				&& !player.onClimbable() && !player.isPassenger() && !player.isFallFlying();
		if (player.onGround()) {
			doubled = false;
			airTicks = 0;
		} else {
			airTicks++;
		}

		// Once started on the ground, the charge stays while the key is held, also down stairs and while falling.
		if (slots.contains("reinforced_ankles") && free && (player.onGround() || charge > 0)) {
			if (pressed) {
				charge++;
				input.jumping = false;
			} else if (charge > 0 && airTicks >= 5) {
				// Released in mid air: nothing to push off from.
				charge = 0;
			} else if (charge > 0) {
				if (charge < TAP) {
					input.jumping = true;
				} else {
					float strength = Math.min(1.0F, (charge - TAP) / (float) (FULL - TAP));
					Vec3 speed = player.getDeltaMovement();
					player.setDeltaMovement(speed.x, 0.42 + 0.30 * strength, speed.z);
					ClientPlayNetworking.send(new Network.Jump(Network.Jump.LEAP));
				}
				charge = 0;
			}
		} else {
			charge = 0;
		}

		// An elytra keeps its own use of the second press.
		if (slots.contains("reinforced_tendons") && free && !player.onGround() && first && !doubled
				&& !player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
			doubled = true;
			float yaw = player.getYRot() * Mth.DEG_TO_RAD;
			double forward = input.forwardImpulse;
			double side = input.leftImpulse;
			if (forward == 0 && side == 0) {
				forward = 1;
			}
			Vec3 direction = new Vec3(side * Mth.cos(yaw) - forward * Mth.sin(yaw), 0,
					forward * Mth.cos(yaw) + side * Mth.sin(yaw)).normalize();
			// Twice as fast as before the second jump, so it carries twice as far.
			double push = Math.max(0.6, player.getDeltaMovement().horizontalDistance() * 2.0);
			player.setDeltaMovement(direction.x * push, 0.5, direction.z * push);
			player.resetFallDistance();
			ClientPlayNetworking.send(new Network.Jump(Network.Jump.DOUBLE));
		}
	}

	static void renderCharge(GuiGraphics graphics) {
		if (charge >= TAP) {
			int x = graphics.guiWidth() / 2 - 20;
			int y = graphics.guiHeight() / 2 + 12;
			Bars.draw(graphics, x, y, 40, 6, 8, (charge - TAP + 1) / (float) (FULL - TAP), i -> 0xFFFF4055);
		}
	}
}
