package com.toothfairy.implantsofdesire;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** Slows time around the user. */
public final class Archon {
	public static final double RADIUS = 80.0;
	/** Slowed entities get one tick out of this many: 95% slower. */
	public static final int SLOWDOWN = 20;
	private static final int DURATION = 80;
	private static final float HEAT = 60.0F;
	private static final ResourceLocation MODIFIER = ImplantsOfDesire.id("archon");

	/** Ticks left for every user. */
	private static final Map<UUID, Integer> ACTIVE = new HashMap<>();
	private static final Map<UUID, ServerPlayer> USERS = new HashMap<>();

	static boolean activate(ServerPlayer player) {
		ImplantData data = ImplantLogic.get(player);
		if (!data.slots().contains(ImplantLogic.ARCHON) || ACTIVE.containsKey(player.getUUID())
				|| data.heat() + HEAT > Stats.maxHeat(data.slots())) {
			return false;
		}
		ACTIVE.put(player.getUUID(), DURATION);
		USERS.put(player.getUUID(), player);
		// Cooling starts 3 to 6 seconds after the effect ends.
		ImplantLogic.set(player, data.withHeat(data.heat() + HEAT, DURATION + 60 + player.getRandom().nextInt(61)));
		announce(player.server, player.getUUID(), DURATION);
		player.level().playSound(null, player.blockPosition(), ImplantsOfDesire.ARCHON_SOUND, SoundSource.PLAYERS, 1.0F, 1.0F);
		return true;
	}

	/** Should this entity skip the current tick. Players are slowed with attributes instead. */
	public static boolean slowed(Entity entity) {
		if (ACTIVE.isEmpty() || entity instanceof Player) {
			return false;
		}
		boolean near = false;
		for (ServerPlayer user : USERS.values()) {
			if (user.getRootVehicle() == entity.getRootVehicle()) {
				return false;
			}
			near |= user.level() == entity.level() && user.distanceToSqr(entity) <= RADIUS * RADIUS;
		}
		return near;
	}

	private static void announce(MinecraftServer server, UUID user, int ticks) {
		for (ServerPlayer watcher : PlayerLookup.all(server)) {
			ServerPlayNetworking.send(watcher, new Network.Archon(user, ticks));
		}
	}

	static void stop(MinecraftServer server, UUID user) {
		if (ACTIVE.remove(user) != null) {
			USERS.remove(user);
			announce(server, user, 0);
		}
	}

	static void tick(MinecraftServer server) {
		for (UUID id : new ArrayList<>(ACTIVE.keySet())) {
			ServerPlayer user = server.getPlayerList().getPlayer(id);
			int left = ACTIVE.get(id) - 1;
			if (user == null || !user.isAlive() || left <= 0 || !ImplantLogic.get(user).slots().contains(ImplantLogic.ARCHON)) {
				stop(server, id);
			} else {
				ACTIVE.put(id, left);
				USERS.put(id, user);
			}
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			boolean user = ACTIVE.containsKey(player.getUUID());
			boolean slow = !user && !player.isSpectator() && USERS.values().stream().anyMatch(
					other -> other.level() == player.level() && other.distanceToSqr(player) <= RADIUS * RADIUS);
			double speed = user ? 0.5 : slow ? -0.95 : 0.0;
			modify(player, Attributes.MOVEMENT_SPEED, speed);
			modify(player, Attributes.ATTACK_SPEED, speed);
			modify(player, Attributes.BLOCK_BREAK_SPEED, speed);
			modify(player, Attributes.JUMP_STRENGTH, slow ? -0.75 : 0.0);
			modify(player, Attributes.GRAVITY, slow ? -0.95 : 0.0);
		}
	}

	private static void modify(ServerPlayer player, Holder<Attribute> attribute, double amount) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		AttributeModifier current = instance.getModifier(MODIFIER);
		if (amount == 0.0) {
			if (current != null) {
				instance.removeModifier(MODIFIER);
			}
		} else if (current == null || current.amount() != amount) {
			instance.addOrUpdateTransientModifier(
					new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}
}
