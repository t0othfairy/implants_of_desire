package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Network;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Moves the local player along walls and ceilings. The camera stays upright; the model turns. */
final class GravityBoots {
	private static int surface;
	private static boolean jumpHeld;
	private static int noAttach;

	/** 1 is the ceiling, 2-5 are the horizontal directions in which a wall lies. */
	static Direction direction(int surface) {
		return surface == 1 ? Direction.UP : Direction.from2DDataValue(surface - 2);
	}

	private static boolean touches(LocalPlayer player, int side) {
		Direction direction = direction(side);
		return !player.level().noCollision(player,
				player.getBoundingBox().move(direction.getStepX() * 0.08, direction.getStepY() * 0.08, direction.getStepZ() * 0.08));
	}

	private static void set(int value) {
		if (surface != value) {
			surface = value;
			ClientPlayNetworking.send(new Network.Move(Network.Move.SURFACE, value));
		}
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
				set(1);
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
		if (input.shiftKeyDown || jump && surface != 0) {
			// Push off.
			Direction away = direction(surface).getOpposite();
			player.setDeltaMovement(away.getStepX() * 0.35, surface == 1 ? -0.2 : 0.3, away.getStepZ() * 0.35);
			input.jumping = false;
			noAttach = 10;
			set(0);
			return;
		}
		// Speed follows the movement attribute, so slowed or sped up time applies here too.
		double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED) * (player.isSprinting() ? 2.6 : 2.0);
		Vec3 wish = Vec3.ZERO;
		Vec3 view = player.getViewVector(1.0F);
		Vec3 flat = Vec3.directionFromRotation(0, player.getYRot());
		Vec3 right = new Vec3(-flat.z, 0, flat.x);
		if (surface == 1) {
			wish = flat.scale(input.forwardImpulse).add(right.scale(-input.leftImpulse));
		} else {
			Vec3 normal = Vec3.atLowerCornerOf(direction(surface).getNormal());
			// W goes where you look along the wall; looking straight at it, upwards.
			Vec3 forward = view.subtract(normal.scale(view.dot(normal)));
			forward = forward.lengthSqr() < 0.12 ? new Vec3(0, 1, 0) : forward.normalize();
			Vec3 side = forward.cross(normal).normalize();
			if (side.dot(right) < 0) {
				side = side.scale(-1);
			}
			wish = forward.scale(input.forwardImpulse).add(side.scale(-input.leftImpulse));
		}
		if (wish.lengthSqr() > 1) {
			wish = wish.normalize();
		}
		Direction into = direction(surface);
		Vec3 press = new Vec3(into.getStepX(), into.getStepY(), into.getStepZ()).scale(0.08);
		player.setDeltaMovement(wish.scale(speed).add(press));
		// The game's own walking and jumping would fight with this.
		input.forwardImpulse = 0;
		input.leftImpulse = 0;
		input.jumping = false;
		player.resetFallDistance();
		if (surface != 1 && touches(player, 1) && player.getDeltaMovement().y > 0) {
			set(1);
		} else if (!touches(player, surface)) {
			if (surface != 1) {
				// Step over the top edge of the wall.
				Direction over = direction(surface);
				player.setDeltaMovement(over.getStepX() * 0.2, 0.35, over.getStepZ() * 0.2);
			}
			noAttach = 5;
			set(0);
		} else if (surface == 1 && player.horizontalCollision && wish.lengthSqr() > 0) {
			for (int side = 2; side <= 5; side++) {
				if (touches(player, side)) {
					set(side);
					break;
				}
			}
		}
	}
}
