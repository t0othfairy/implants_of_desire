package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.toothfairy.implantsofdesire.Network;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** The local player's rope: swinging, reeling in and holding on to the wall. */
final class GrappleRope {
	private static Vec3 anchor;
	private static Direction face;
	private static double length;
	private static boolean stuck;
	private static boolean jumpHeld;

	static void attach(Network.Rope rope) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		anchor = new Vec3(rope.x(), rope.y(), rope.z());
		face = Direction.from3DDataValue(rope.face());
		length = centre(player).distanceTo(anchor);
		stuck = false;
		jumpHeld = true;
	}

	static boolean active() {
		return anchor != null;
	}

	private static Vec3 centre(LocalPlayer player) {
		return player.position().add(0, player.getBbHeight() / 2, 0);
	}

	/** Let go; off a wall that means a push away from it. */
	static void release(boolean leap) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null && leap && stuck && face != null) {
			Vec3 away = Vec3.atLowerCornerOf(face.getNormal());
			player.setDeltaMovement(away.x * 0.55, face == Direction.DOWN ? -0.2 : 0.52, away.z * 0.55);
		}
		if (anchor != null) {
			ClientPlayNetworking.send(new Network.Move(Network.Move.HOOK_END, 0));
		}
		anchor = null;
		stuck = false;
	}

	static void apply(Input input) {
		LocalPlayer player = Minecraft.getInstance().player;
		boolean jump = input.jumping && !jumpHeld;
		jumpHeld = input.jumping;
		if (anchor == null || player == null) {
			return;
		}
		if (player.isSpectator() || player.isPassenger() || centre(player).distanceTo(anchor) > 40) {
			release(false);
			return;
		}
		if (jump) {
			release(true);
			input.jumping = false;
			return;
		}
		Vec3 to = anchor.subtract(centre(player));
		double distance = to.length();
		if (stuck) {
			player.setDeltaMovement(Vec3.ZERO);
			input.forwardImpulse = 0;
			input.leftImpulse = 0;
			input.jumping = false;
			return;
		}
		// Arrived, or blocked by the surface itself.
		if (distance < 1.3 || distance < 2.2 && (player.horizontalCollision || player.verticalCollision)) {
			if (face == Direction.UP) {
				release(false);
			} else {
				stuck = true;
				player.setDeltaMovement(Vec3.ZERO);
			}
			return;
		}
		// The winch shortens the rope; gravity and the walking keys make the player swing.
		length = Math.max(0.9, Math.min(length, distance) - 0.45);
		Vec3 direction = to.scale(1.0 / distance);
		Vec3 velocity = player.getDeltaMovement().add(direction.scale(0.07));
		double outward = -velocity.dot(direction);
		if (distance > length) {
			if (outward > 0) {
				velocity = velocity.add(direction.scale(outward));
			}
			velocity = velocity.add(direction.scale(Math.min(0.35, (distance - length) * 0.2)));
		}
		player.setDeltaMovement(velocity.length() > 1.6 ? velocity.normalize().scale(1.6) : velocity);
		player.resetFallDistance();
	}

	static void render(WorldRenderContext context) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (anchor == null || player == null || context.consumers() == null) {
			return;
		}
		float partial = context.tickCounter().getGameTimeDeltaPartialTick(false);
		Vec3 camera = context.camera().getPosition();
		Vec3 hand = player.getPosition(partial).add(0, player.getBbHeight() * 0.6, 0)
				.add(Vec3.directionFromRotation(0, player.getYRot() + 90).scale(0.35));
		Vec3 start = hand.subtract(camera);
		Vec3 line = anchor.subtract(hand);
		Vec3 normal = line.normalize();
		VertexConsumer out = context.consumers().getBuffer(RenderType.lineStrip());
		PoseStack.Pose pose = new PoseStack().last();
		for (int i = 0; i <= 16; i++) {
			Vec3 point = start.add(line.scale(i / 16.0));
			out.addVertex(pose, (float) point.x, (float) point.y, (float) point.z).setColor(0xFFB8BCC8)
					.setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
		}
	}
}
