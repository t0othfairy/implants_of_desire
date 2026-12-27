package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Network;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import com.toothfairy.implantsofdesire.Surface;
import org.joml.Quaternionf;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Moves the local player along walls and ceilings. The camera stays upright; the model turns. */
final class GravityBoots {
	private static int surface;
	private static boolean jumpHeld;
	private static int noAttach;

	private static boolean touches(LocalPlayer player, int side) {
		Direction direction = Surface.direction(side);
		return !player.level().noCollision(player,
				player.getBoundingBox().move(direction.getStepX() * 0.08, direction.getStepY() * 0.08, direction.getStepZ() * 0.08));
	}

	/** Turned over the axis the player faces along, so the view stays pointed the same way. */
	private static int ceiling(LocalPlayer player) {
		Vec3 facing = Vec3.directionFromRotation(0, player.getYRot());
		return Math.abs(facing.z) >= Math.abs(facing.x) ? 1 : 6;
	}

	private static void set(int value) {
		if (surface != value) {
			surface = value;
			ClientPlayNetworking.send(new Network.Move(Network.Move.SURFACE, value));
		}
	}

	static int surface() {
		return surface;
	}

	static void apply(Input input) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		boolean jump = input.jumping && !jumpHeld;
		jumpHeld = input.jumping;
		Network.Look look = ClientState.look(player.getUUID());
		boolean on = look != null && look.boots() && !player.getAbilities().flying && !player.isInWater()
				&& !player.isPassenger() && !player.isFallFlying() && !player.isSpectator();
		if (!on) {
			set(0);
			return;
		}
		noAttach = Math.max(0, noAttach - 1);
		if (surface == 0) {
			if (noAttach > 0 || input.shiftKeyDown) {
				return;
			}
			if (!player.onGround() && touches(player, 1)) {
				set(ceiling(player));
			} else if (input.forwardImpulse > 0 && player.horizontalCollision) {
				for (int side = 2; side <= 5; side++) {
					if (touches(player, side)) {
						set(side);
						break;
					}
				}
			}
			if (surface == 0) {
				return;
			}
		}
		boolean above = surface == 1 || surface == 6;
		if (input.shiftKeyDown || jump && surface != 0) {
			// Push off.
			Direction away = Surface.direction(surface).getOpposite();
			player.setDeltaMovement(away.getStepX() * 0.35, above ? -0.2 : 0.3, away.getStepZ() * 0.35);
			input.jumping = false;
			noAttach = 10;
			set(0);
			return;
		}
		// Speed follows the movement attribute, so slowed or sped up time applies here too.
		double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED) * (player.isSprinting() ? 2.6 : 2.0);
		// Walking directions are the usual ones, turned with the surface.
		Quaternionf rotation = Surface.rotation(surface);
		Vec3 flat = Vec3.directionFromRotation(0, player.getYRot());
		Vec3 forward = Surface.rotate(rotation, flat);
		Vec3 right = Surface.rotate(rotation, new Vec3(-flat.z, 0, flat.x));
		Vec3 wish = forward.scale(input.forwardImpulse).add(right.scale(-input.leftImpulse));
		if (wish.lengthSqr() > 1) {
			wish = wish.normalize();
		}
		Direction into = Surface.direction(surface);
		Vec3 press = new Vec3(into.getStepX(), into.getStepY(), into.getStepZ()).scale(0.08);
		player.setDeltaMovement(wish.scale(speed).add(press));
		// The game's own walking and jumping would fight with this.
		input.forwardImpulse = 0;
		input.leftImpulse = 0;
		input.jumping = false;
		player.resetFallDistance();
		if (!above && touches(player, 1) && player.getDeltaMovement().y > 0) {
			set(ceiling(player));
		} else if (!touches(player, surface)) {
			if (!above) {
				// Step over the top edge of the wall.
				Direction over = Surface.direction(surface);
				player.setDeltaMovement(over.getStepX() * 0.2, 0.35, over.getStepZ() * 0.2);
			}
			noAttach = 5;
			set(0);
		} else if (above && player.horizontalCollision && wish.lengthSqr() > 0) {
			for (int side = 2; side <= 5; side++) {
				if (touches(player, side)) {
					set(side);
					break;
				}
			}
		}
	}
}
