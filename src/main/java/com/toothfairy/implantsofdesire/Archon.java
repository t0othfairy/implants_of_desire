package com.toothfairy.implantsofdesire;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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
	private static final int DURATION = 100;
	private static final float HEAT = 60.0F;
	private static final ResourceLocation MODIFIER = ImplantsOfDesire.id("archon");

	/** Ticks left for every user. */
	private static final Map<UUID, Integer> ACTIVE = new HashMap<>();
	private static final Map<UUID, ServerPlayer> USERS = new HashMap<>();

	private static final int COOLDOWN = 600;
	private static final float DEFLECT_HEAT = 10.0F;
	/** Game time at which the accelerator works again. */
	private static AttachmentType<Long> ready;
	/** Knocked away projectiles fly in normal time. */
	private static final Map<Entity, Boolean> DEFLECTED = new WeakHashMap<>();

	static void sendCooldown(ServerPlayer player) {
		long left = player.getAttachedOrElse(ready, 0L) - player.server.overworld().getGameTime();
		if (left > 0) {
			ServerPlayNetworking.send(player,
					new Network.Cooldown(ImplantLogic.ARCHON, (int) left, DURATION + COOLDOWN));
		}
	}

	static void register() {
		ready = AttachmentRegistry.<Long>builder().persistent(Codec.LONG).copyOnDeath()
				.buildAndRegister(ImplantsOfDesire.id("archon_ready"));
	}

	static int cooldownSeconds(ServerPlayer player) {
		long left = player.getAttachedOrElse(ready, 0L) - player.server.overworld().getGameTime();
		return left <= 0 ? 0 : (int) ((left + 19) / 20);
	}

	static void deflect(ServerPlayer player) {
		ImplantData data = ImplantLogic.get(player);
		if (!Stats.holdsWeapon(player) || !data.slots().contains(ImplantLogic.ARCHON) || data.heat() + DEFLECT_HEAT > Stats.maxHeat(data.slots())
				|| !ACTIVE.containsKey(player.getUUID()) && cooldownSeconds(player) > 0) {
			return;
		}
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		List<Integer> hit = new ArrayList<>();
		for (Projectile projectile : player.level().getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(8.0))) {
			Vec3 velocity = projectile.getDeltaMovement();
			Vec3 relative = projectile.position().subtract(eye);
			// Skip arrows stuck in blocks and the user's own shots flying away.
			if (velocity.lengthSqr() < 0.01 || projectile.getOwner() == player && velocity.dot(relative) > 0) {
				continue;
			}
			// Also count where it is about to be, so that fast arrows can be caught.
			double closest = Double.MAX_VALUE;
			for (int i = 0; i <= 4; i++) {
				closest = Math.min(closest, relative.add(velocity.scale(i * 0.5)).length());
			}
			if (closest > 4.0 || relative.normalize().dot(look) < 0 && closest > 2.0) {
				continue;
			}
			launch(player, projectile, hit);
		}
		launched(player, data, hit);
	}

	private static void launch(ServerPlayer player, Projectile projectile, List<Integer> hit) {
		double speed = Math.min(4.5, Math.max(2.5, projectile.getDeltaMovement().length() * 1.6));
		projectile.setOwner(player);
		projectile.setDeltaMovement(player.getLookAngle().scale(speed));
		projectile.hasImpulse = true;
		projectile.hurtMarked = true;
		DEFLECTED.put(projectile, true);
		hit.add(projectile.getId());
	}

	private static void launched(ServerPlayer player, ImplantData data, List<Integer> hit) {
		if (hit.isEmpty()) {
			return;
		}
		ImplantLogic.set(player, data.withHeat(data.heat() + DEFLECT_HEAT,
				Math.max(data.coolDelay(), 60 + player.getRandom().nextInt(61))));
		for (ServerPlayer watcher : PlayerLookup.all(player.server)) {
			ServerPlayNetworking.send(watcher, new Network.Deflect(player.getUUID(), hit));
		}
		player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.6F);
	}

	/** Without any click: knock away what is about to hit the user. It does not start the cooldown. */
	private static void guard(ServerPlayer player) {
		ImplantData data = ImplantLogic.get(player);
		if (player.isSpectator() || !player.isAlive() || !Stats.holdsWeapon(player)
				|| !data.slots().contains(ImplantLogic.ARCHON)
				|| data.heat() + DEFLECT_HEAT > Stats.maxHeat(data.slots())
				|| !ACTIVE.containsKey(player.getUUID()) && cooldownSeconds(player) > 0) {
			return;
		}
		AABB body = player.getBoundingBox().inflate(0.6);
		List<Integer> hit = new ArrayList<>();
		for (Projectile projectile : player.level().getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(12.0))) {
			Vec3 velocity = projectile.getDeltaMovement();
			if (velocity.lengthSqr() < 0.01 || projectile.getOwner() == player || DEFLECTED.containsKey(projectile)) {
				continue;
			}
			Vec3 from = projectile.position();
			// Where it will be in the next three ticks.
			if (body.contains(from) || body.clip(from, from.add(velocity.scale(3.0))).isPresent()) {
				launch(player, projectile, hit);
			}
		}
		launched(player, data, hit);
	}

	static boolean activate(ServerPlayer player) {
		ImplantData data = ImplantLogic.get(player);
		if (!data.slots().contains(ImplantLogic.ARCHON) || ACTIVE.containsKey(player.getUUID())
				|| data.heat() + HEAT > Stats.maxHeat(data.slots()) || cooldownSeconds(player) > 0) {
			return false;
		}
		player.setAttached(ready, player.server.overworld().getGameTime() + DURATION + COOLDOWN);
		ACTIVE.put(player.getUUID(), DURATION);
		ServerPlayNetworking.send(player, new Network.Cooldown(ImplantLogic.ARCHON, DURATION + COOLDOWN, DURATION + COOLDOWN));
		USERS.put(player.getUUID(), player);
		// Cooling starts 3 to 6 seconds after the effect ends.
		ImplantLogic.set(player, data.withHeat(data.heat() + HEAT, DURATION + 60 + player.getRandom().nextInt(61)));
		announce(player.server, player.getUUID(), DURATION);
		player.level().playSound(null, player.blockPosition(), ImplantsOfDesire.ARCHON_SOUND, SoundSource.PLAYERS, 1.0F, 1.0F);
		return true;
	}

	/** Should this entity skip the current tick. Players are slowed with attributes instead. */
	public static boolean slowed(Entity entity) {
		if (ACTIVE.isEmpty() || entity instanceof Player || DEFLECTED.containsKey(entity)) {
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
		server.getPlayerList().getPlayers().forEach(Archon::guard);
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
