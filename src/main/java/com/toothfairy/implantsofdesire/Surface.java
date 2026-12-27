package com.toothfairy.implantsofdesire;

import java.util.function.ToIntFunction;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Which surface a player stands on: 0 floor, 1 and 6 ceiling (turned over the Z or X axis), 2-5 walls.
 * The same rotation turns the camera, the model, the aim and the walking directions.
 */
public final class Surface {
	/** Set by the client for the players it draws. */
	public static ToIntFunction<Player> client = player -> 0;

	public static int of(Player player) {
		if (player.level().isClientSide) {
			return client.applyAsInt(player);
		}
		return player instanceof ServerPlayer server ? Movement.surface(server) : 0;
	}

	/** Where the surface lies, seen from the player. */
	public static Direction direction(int surface) {
		return surface == 1 || surface == 6 ? Direction.UP : Direction.from2DDataValue(surface - 2);
	}

	public static Quaternionf rotation(int surface) {
		if (surface == 0) {
			return new Quaternionf();
		}
		if (surface == 1) {
			return new Quaternionf().rotationZ((float) Math.PI);
		}
		if (surface == 6) {
			return new Quaternionf().rotationX((float) Math.PI);
		}
		Direction wall = direction(surface);
		return new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f(-wall.getStepX(), 0, -wall.getStepZ()));
	}

	/** Where the feet are, relative to the player's position. */
	public static Vec3 feet(Player player, int surface) {
		if (surface == 0) {
			return Vec3.ZERO;
		}
		if (surface == 1 || surface == 6) {
			return new Vec3(0, player.getBbHeight(), 0);
		}
		Direction wall = direction(surface);
		double half = player.getBbWidth() / 2;
		return new Vec3(wall.getStepX() * half, player.getBbHeight() / 2, wall.getStepZ() * half);
	}

	public static Vec3 rotate(Quaternionf rotation, Vec3 vector) {
		Vector3f turned = rotation.transform(new Vector3f((float) vector.x, (float) vector.y, (float) vector.z));
		return new Vec3(turned.x, turned.y, turned.z);
	}
}
