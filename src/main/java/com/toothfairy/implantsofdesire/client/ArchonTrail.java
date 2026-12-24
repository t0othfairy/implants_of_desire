package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Translucent copies left behind while time is slowed. They vanish from the oldest to the newest. */
final class ArchonTrail {
	private record Copy(Vec3 position, ModelCapture model, ResourceLocation skin, int tint) {
	}

	private static final class Trail {
		final Deque<Copy> copies = new ArrayDeque<>();
		long added;
		long removed;
		int count;
	}

	private static final Map<UUID, Trail> TRAILS = new HashMap<>();

	static void clear() {
		TRAILS.clear();
	}

	/** While deflecting, copies flicker inside the body, as if it moved faster than time. */
	private static void blur(WorldRenderContext context, Minecraft client, Vec3 camera, float partial) {
		for (AbstractClientPlayer player : client.level.players()) {
			float progress = ClientState.deflectProgress(player.getUUID());
			if (progress < 0 || player == client.player && !context.camera().isDetached()) {
				continue;
			}
			PlayerRenderer renderer = (PlayerRenderer) client.getEntityRenderDispatcher().getRenderer(player);
			Vec3 at = player.getPosition(partial).subtract(camera);
			ModelCapture model = ModelCapture.of(renderer, player, partial, new PoseStack(), 0, 0, 0);
			Vec3 forward = Vec3.directionFromRotation(0, player.getViewYRot(partial));
			Vec3 side = new Vec3(-forward.z, 0, forward.x);
			int alpha = (int) (150 * (1.0F - progress));
			for (int i = 1; i <= 3; i++) {
				Vec3 shift = forward.scale(0.07 * i).add(side.scale(Math.sin(progress * 25 + i * 2) * 0.13));
				model.draw(context.consumers().getBuffer(RenderType.entityTranslucent(player.getSkin().texture())),
						at.x + shift.x, at.y, at.z + shift.z, alpha << 24 | (i == 2 ? 0x300306 : 0xB01018), 0, 0);
			}
		}
	}

	static void render(WorldRenderContext context) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || context.consumers() == null) {
			return;
		}
		long now = Util.getMillis();
		float partial = context.tickCounter().getGameTimeDeltaPartialTick(false);
		for (AbstractClientPlayer player : client.level.players()) {
			boolean active = ClientState.accelerating(player.getUUID());
			Trail trail = active ? TRAILS.computeIfAbsent(player.getUUID(), id -> new Trail()) : TRAILS.get(player.getUUID());
			if (trail == null) {
				continue;
			}
			Vec3 position = player.getPosition(partial);
			Copy last = trail.copies.peekLast();
			if (active && now - trail.added > 150 && (last == null || last.position().distanceToSqr(position) > 0.36)) {
				PlayerRenderer renderer = (PlayerRenderer) client.getEntityRenderDispatcher().getRenderer(player);
				ModelCapture model = ModelCapture.of(renderer, player, partial, new PoseStack(), 0, 0, 0);
				trail.copies.add(new Copy(position, model, player.getSkin().texture(),
						trail.count++ % 2 == 0 ? 0xB01018 : 0x300306));
				trail.added = now;
				if (trail.copies.size() > 30) {
					trail.copies.poll();
				}
			}
			if (!active && now - trail.removed > 45) {
				trail.copies.poll();
				trail.removed = now;
			}
		}
		Vec3 camera = context.camera().getPosition();
		blur(context, client, camera, partial);
		for (Trail trail : TRAILS.values()) {
			for (Copy copy : trail.copies) {
				Vec3 at = copy.position().subtract(camera);
				// Do not block the view from inside a copy.
				if (at.add(0, 1.2, 0).lengthSqr() > 1.4) {
					copy.model().draw(context.consumers().getBuffer(RenderType.entityTranslucent(copy.skin())),
							at.x, at.y, at.z, 110 << 24 | copy.tint(), 0, 0);
				}
			}
		}
		TRAILS.values().removeIf(trail -> trail.copies.isEmpty() && now - trail.added > 500);
	}
}
