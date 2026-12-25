package com.toothfairy.implantsofdesire.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.toothfairy.implantsofdesire.Network;
import com.toothfairy.implantsofdesire.Stats;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Figures that only the player in severe psychosis sees. They exist on this client alone. */
final class Mirages {
	private static final Random RANDOM = new Random();
	private static RemotePlayer figure;
	private static boolean black;
	/** Null when the figure just stands and stares. */
	private static Vec3 walking;
	private static int age;
	private static int watched;
	private static int countdown = -1;

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(Mirages::tick);
		WorldRenderEvents.AFTER_ENTITIES.register(Mirages::render);
		ClientPlayNetworking.registerGlobalReceiver(Network.Mirage.TYPE, (payload, context) -> spawn(context.client()));
	}

	static void burst(Minecraft client) {
		spawn(client);
	}

	private static void tick(Minecraft client) {
		if (client.player == null || client.level == null) {
			figure = null;
			return;
		}
		if (client.isPaused()) {
			return;
		}
		if (ClientState.humanity(client.player.getUUID()) > Stats.SEVERE_PSYCHOSIS_HUMANITY) {
			countdown = -1;
		} else if (countdown < 0) {
			countdown = 2000 + RANDOM.nextInt(4001);
		} else if (--countdown == 0) {
			// Every 100 to 300 seconds, with a one in four chance.
			if (RANDOM.nextInt(4) == 0) {
				spawn(client);
			}
			countdown = 2000 + RANDOM.nextInt(4001);
		}
		if (figure != null) {
			move(client, client.player);
		}
	}

	private static boolean visible(Minecraft client, Vec3 point) {
		return client.level.clip(new ClipContext(client.player.getEyePosition(), point, ClipContext.Block.VISUAL,
				ClipContext.Fluid.NONE, client.player)).getType() == HitResult.Type.MISS;
	}

	private static void spawn(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.level == null) {
			return;
		}
		for (int attempt = 0; attempt < 40; attempt++) {
			float yaw = player.getYRot() + RANDOM.nextInt(91) - 45;
			Vec3 spot = player.position().add(Vec3.directionFromRotation(0, yaw).scale(6 + RANDOM.nextInt(16)));
			for (int dy = 3; dy >= -5; dy--) {
				BlockPos floor = BlockPos.containing(spot.x, player.getY() + dy - 1, spot.z);
				if (client.level.getBlockState(floor).getCollisionShape(client.level, floor).isEmpty()
						|| !client.level.getBlockState(floor.above()).getCollisionShape(client.level, floor.above()).isEmpty()
						|| !client.level.getBlockState(floor.above(2)).getCollisionShape(client.level, floor.above(2)).isEmpty()
						|| !visible(client, new Vec3(spot.x, floor.getY() + 2.6, spot.z))) {
					continue;
				}
				List<PlayerInfo> online = new ArrayList<>(player.connection.getOnlinePlayers());
				black = online.isEmpty() || RANDOM.nextBoolean();
				GameProfile profile = black ? player.getGameProfile()
						: online.get(RANDOM.nextInt(online.size())).getProfile();
				figure = new RemotePlayer(client.level, profile);
				figure.setPos(spot.x, floor.getY() + 1, spot.z);
				figure.setOldPosAndRot();
				walking = RANDOM.nextBoolean() ? null : Vec3.directionFromRotation(0, RANDOM.nextInt(360)).scale(0.1);
				age = 0;
				watched = 0;
				face(walking == null ? player.position().subtract(figure.position()) : walking);
				face(walking == null ? player.position().subtract(figure.position()) : walking);
				return;
			}
		}
	}

	private static void face(Vec3 direction) {
		float yaw = (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90.0F;
		figure.yBodyRotO = figure.yBodyRot;
		figure.yHeadRotO = figure.yHeadRot;
		figure.yRotO = figure.getYRot();
		figure.setYRot(yaw);
		figure.yBodyRot = yaw;
		figure.yHeadRot = yaw;
	}

	private static void move(Minecraft client, LocalPlayer player) {
		figure.setOldPosAndRot();
		figure.tickCount++;
		age++;
		if (walking != null) {
			Vec3 next = figure.position().add(walking);
			BlockPos below = BlockPos.containing(next.x, next.y - 0.5, next.z);
			if (!client.level.noCollision(figure, figure.getBoundingBox().move(walking))
					|| client.level.getBlockState(below).getCollisionShape(client.level, below).isEmpty()) {
				walking = null;
			} else {
				figure.setPos(next.x, next.y, next.z);
				face(walking);
			}
		} else {
			face(player.position().subtract(figure.position()));
		}
		figure.walkAnimation.update(walking == null ? 0.0F : 0.4F, 0.4F);

		Vec3 centre = figure.position().add(0, 1.2, 0);
		Vec3 to = centre.subtract(player.getEyePosition());
		double limit = Math.cos(Math.atan2(0.7, to.length()));
		watched = player.getViewVector(1.0F).dot(to.normalize()) > limit && visible(client, centre) ? watched + 1 : 0;
		if (watched > 20) {
			figure = null;
			PsychosisGlitch.trigger();
		} else if (age > 400 || to.length() > 48 || to.length() < 2) {
			figure = null;
		}
	}

	private static void render(WorldRenderContext context) {
		Minecraft client = Minecraft.getInstance();
		if (figure == null || figure.level() != client.level || context.consumers() == null) {
			return;
		}
		float partial = context.tickCounter().getGameTimeDeltaPartialTick(false);
		Vec3 at = figure.getPosition(partial).subtract(context.camera().getPosition());
		PoseStack pose = new PoseStack();
		if (black) {
			SilentRenderer.draw(figure, at.x, at.y, at.z, partial, pose, context.consumers());
		} else {
			PlayerRenderer renderer = (PlayerRenderer) client.getEntityRenderDispatcher().getRenderer(figure);
			pose.translate(at.x, at.y, at.z);
			renderer.render(figure, figure.getViewYRot(partial), partial, pose, context.consumers(),
					LevelRenderer.getLightColor(client.level, figure.blockPosition().above()));
		}
	}
}
