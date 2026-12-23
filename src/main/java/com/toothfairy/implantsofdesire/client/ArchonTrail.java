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
			if (!active && now - trail.removed > 90) {
				trail.copies.poll();
				trail.removed = now;
			}
		}
		Vec3 camera = context.camera().getPosition();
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
