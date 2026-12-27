package com.toothfairy.implantsofdesire;

import com.toothfairy.implantsofdesire.mixin.FlightCheckAccessor;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Server side of the grappling hook, the gravity feet and the monovisor's position. */
public final class Movement {
	private static final double HOOK_RANGE = 20.0;

	private static final class State {
		int visorX;
		int visorY;
		boolean boots;
		/** 0 free, 1 ceiling, 2-5 a wall. */
		int surface;
		long hookReady;
		int pullTicks;
		Entity pulled;
		Vec3 anchor;
		/** Ticks the player may still hang on the rope. */
		int roped;
	}

	private static final Map<UUID, State> STATES = new HashMap<>();

	private static State state(ServerPlayer player) {
		return STATES.computeIfAbsent(player.getUUID(), id -> new State());
	}

	static int surface(ServerPlayer player) {
		State state = STATES.get(player.getUUID());
		return state != null && state.boots ? state.surface : 0;
	}

	static boolean clinging(ServerPlayer player) {
		State state = STATES.get(player.getUUID());
		return state != null && state.boots && state.surface != 0;
	}

	private static Network.Look look(ServerPlayer player) {
		State state = state(player);
		return new Network.Look(player.getUUID(), state.visorX, state.visorY, state.boots, state.boots ? state.surface : 0);
	}

	static void boots(ServerPlayer player, boolean on) {
		State state = state(player);
		if (state.boots == on) {
			return;
		}
		state.boots = on;
		state.surface = 0;
		player.displayClientMessage(Component.translatable("message.implants_of_desire.boots_" + (on ? "on" : "off")), true);
		ImplantLogic.broadcast(player, look(player));
	}

	static void register() {
		PayloadTypeRegistry.playS2C().register(Network.Look.TYPE, Network.Look.CODEC);
		PayloadTypeRegistry.playS2C().register(Network.Rope.TYPE, Network.Rope.CODEC);
		PayloadTypeRegistry.playC2S().register(Network.Move.TYPE, Network.Move.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Network.Move.TYPE, (payload, context) -> move(context.player(), payload));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATES.remove(handler.player.getUUID()));
		EntityTrackingEvents.START_TRACKING.register((entity, watcher) -> {
			if (entity instanceof ServerPlayer target) {
				ServerPlayNetworking.send(watcher, look(target));
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				boots(player, false);
				state(player).pullTicks = 0;
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Movement::tick));
	}

	private static void move(ServerPlayer player, Network.Move request) {
		State state = state(player);
		var slots = ImplantLogic.get(player).slots();
		switch (request.kind()) {
			case Network.Move.VISOR -> {
				int x = Math.floorMod(request.value() + 50, 100) - 50;
				state.visorX = x;
				state.visorY = (request.value() - x) / 100;
				ImplantLogic.broadcast(player, look(player));
			}
			case Network.Move.BOOTS -> {
				if (slots.contains("gravity_feet") && !player.isSpectator()) {
					boots(player, !state.boots);
				}
			}
			case Network.Move.SURFACE -> {
				if (state.boots && request.value() >= 0 && request.value() <= 6 && state.surface != request.value()) {
					state.surface = request.value();
					ImplantLogic.broadcast(player, look(player));
				}
			}
			case Network.Move.HOOK -> {
				if (slots.contains("palm_hook") && !player.isSpectator()) {
					fire(player, state);
				}
			}
			case Network.Move.HOOK_END -> state.roped = 0;
			default -> {
			}
		}
	}

	private static void fire(ServerPlayer player, State state) {
		long now = player.server.overworld().getGameTime();
		if (now < state.hookReady) {
			return;
		}
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(HOOK_RANGE));
		BlockHitResult block = player.serverLevel().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, player));
		Vec3 limit = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
		EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, eye, limit,
				player.getBoundingBox().expandTowards(limit.subtract(eye)).inflate(1.0),
				other -> other instanceof LivingEntity && other.isAlive() && !other.isSpectator(), HOOK_RANGE * HOOK_RANGE);
		if (entity != null) {
			state.pulled = entity.getEntity();
			state.anchor = null;
			state.pullTicks = 30;
		} else if (block.getType() != HitResult.Type.MISS) {
			state.pulled = null;
			state.anchor = block.getLocation();
			state.pullTicks = 0;
			// The player's own client swings on the rope; here we only allow it.
			state.roped = 1200;
			ServerPlayNetworking.send(player, new Network.Rope(state.anchor.x, state.anchor.y, state.anchor.z,
					block.getDirection().get3DDataValue()));
		} else {
			return;
		}
		state.hookReady = now + 60;
		ServerPlayNetworking.send(player, new Network.Cooldown("palm_hook", 60, 60));
		player.level().playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 1.4F);
	}

	private static void tick(ServerPlayer player) {
		State state = state(player);
		if (player.tickCount % 20 == 0) {
			ServerPlayNetworking.send(player, look(player));
		}
		if (state.boots) {
			var slots = ImplantLogic.get(player).slots();
			if (!slots.contains("gravity_feet") || slots.stream().map(ImplantData::idOf).noneMatch(id -> id.endsWith("_legs"))) {
				boots(player, false);
			} else if (state.surface != 0) {
				player.resetFallDistance();
				((FlightCheckAccessor) player.connection).implants$setAboveGroundTicks(0);
			}
		}
		if (state.roped > 0) {
			state.roped--;
			player.resetFallDistance();
			((FlightCheckAccessor) player.connection).implants$setAboveGroundTicks(0);
		}
		if (state.pullTicks <= 0) {
			return;
		}
		state.pullTicks--;
		Entity moved = state.pulled;
		Vec3 goal = player.position().add(player.getLookAngle().scale(1.5));
		if (moved == null || moved.isRemoved() || moved.level() != player.level() || player.isShiftKeyDown()) {
			state.pullTicks = 0;
			return;
		}
		Vec3 to = goal.subtract(moved.position());
		Vec3 from = player.getEyePosition().add(0, -0.3, 0);
		Vec3 rope = moved.position().add(0, moved.getBbHeight() / 2, 0).subtract(from);
		for (int i = 1; i <= 10; i++) {
			Vec3 at = from.add(rope.scale(i / 10.0));
			player.serverLevel().sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 1, 0, 0, 0, 0);
		}
		if (to.length() < 1.8) {
			state.pullTicks = 0;
			moved.setDeltaMovement(to.scale(0.2));
		} else {
			// Pulled like on a line: it gathers speed instead of jumping to it.
			moved.setDeltaMovement(moved.getDeltaMovement().scale(0.85)
					.add(to.normalize().scale(Math.min(0.28, to.length() * 0.06))).add(0, 0.06, 0));
		}
		moved.hurtMarked = true;
		moved.resetFallDistance();
		player.resetFallDistance();
	}
}
