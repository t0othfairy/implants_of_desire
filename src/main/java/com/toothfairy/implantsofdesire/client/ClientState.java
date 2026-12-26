package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Archon;
import com.toothfairy.implantsofdesire.Network;
import com.toothfairy.implantsofdesire.NetView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;

/** What the client knows about players' implants. */
public final class ClientState {
	public static final long DODGE_MILLIS = 200;

	private static final Map<UUID, Network.State> STATES = new HashMap<>();
	private static final Map<UUID, Long> DODGES = new HashMap<>();

	static void update(Network.State state) {
		STATES.put(state.player(), state);
	}

	static void dodge(UUID player) {
		DODGES.put(player, Util.getMillis());
	}

	private static final Map<UUID, Network.Social> SOCIAL = new HashMap<>();
	private static final Map<UUID, Long> CAMO_CHANGED = new HashMap<>();
	private static final Map<UUID, Long> DISRUPTED = new HashMap<>();
	public static final long CAMO_FADE_MILLIS = 700;

	static void social(Network.Social packet) {
		boolean before = camo(packet.player());
		SOCIAL.put(packet.player(), packet);
		if (before != packet.camo()) {
			CAMO_CHANGED.put(packet.player(), Util.getMillis());
		}
	}

	static Network.Social social(UUID player) {
		return SOCIAL.get(player);
	}

	static boolean camo(UUID player) {
		Network.Social packet = SOCIAL.get(player);
		return packet != null && packet.camo();
	}

	/** True while the player is drawn as a distortion, including the fade back. */
	public static boolean hidden(UUID player) {
		return camo(player) || camoAge(player) < CAMO_FADE_MILLIS;
	}

	static long camoAge(UUID player) {
		Long changed = CAMO_CHANGED.get(player);
		return changed == null ? Long.MAX_VALUE : Util.getMillis() - changed;
	}

	static void disrupt(UUID player) {
		DISRUPTED.put(player, Util.getMillis());
	}

	/** 1 right after a hit, falling to 0. */
	static float damage(UUID player) {
		Long hit = DISRUPTED.get(player);
		return hit == null ? 0.0F : Math.max(0.0F, 1.0F - (Util.getMillis() - hit) / 900.0F);
	}

	/** Game time at which each user's time slowing ends. */
	private static final Map<UUID, Long> ARCHONS = new HashMap<>();

	static void archon(Network.Archon packet) {
		ClientLevel level = Minecraft.getInstance().level;
		if (packet.ticks() > 0 && level != null) {
			ARCHONS.put(packet.player(), level.getGameTime() + packet.ticks());
			COOLDOWNS.put(packet.player(), level.getGameTime() + packet.ticks() + 600);
		} else {
			ARCHONS.remove(packet.player());
		}
	}

	public static boolean accelerating(UUID player) {
		Long end = ARCHONS.get(player);
		ClientLevel level = Minecraft.getInstance().level;
		return end != null && level != null && level.getGameTime() < end + 20;
	}

	/** Client ticks, and when each slowed entity last got one. */
	private static long clock;
	private static final Map<Entity, Long> LAST_TICK = new WeakHashMap<>();
	private static final Map<UUID, Long> COOLDOWNS = new HashMap<>();
	private static final Set<Integer> DEFLECTED = new HashSet<>();
	private static final Map<UUID, Long> DEFLECTS = new HashMap<>();

	static void tickClock() {
		clock++;
	}

	/** Decides on the client whether an entity gets this tick: one in every 20 while slowed. */
	public static boolean shouldTick(Entity entity) {
		if (entity instanceof Player || !slowed(entity)) {
			LAST_TICK.remove(entity);
			return true;
		}
		Long last = LAST_TICK.get(entity);
		if (last == null || clock - last >= Archon.SLOWDOWN) {
			LAST_TICK.put(entity, clock);
			return true;
		}
		return false;
	}

	/** Spreads one tick of movement over all the frames until the next one, without ever going back. */
	public static float stretch(Entity entity, float partialTick) {
		Long last = LAST_TICK.get(entity.getRootVehicle());
		if (last == null) {
			return partialTick;
		}
		return Math.max(0.0F, Math.min(1.0F, (clock - last - 1 + partialTick) / Archon.SLOWDOWN));
	}

	static void deflect(Network.Deflect packet) {
		DEFLECTED.addAll(packet.projectiles());
		DEFLECTS.put(packet.player(), Util.getMillis());
	}

	/** Progress of the deflecting blur from 0 to 1, or -1. */
	static float deflectProgress(UUID player) {
		Long start = DEFLECTS.get(player);
		return start == null || Util.getMillis() - start >= 320 ? -1.0F : (Util.getMillis() - start) / 320.0F;
	}

	/** Seconds until the accelerator of this player works again, 0 if it does. */
	static int cooldownSeconds(UUID player) {
		Long end = COOLDOWNS.get(player);
		ClientLevel level = Minecraft.getInstance().level;
		if (end == null || level == null || accelerating(player)) {
			return 0;
		}
		return (int) Math.max(0, (end - level.getGameTime() + 19) / 20);
	}

	static long eyes(UUID player) {
		Network.Social packet = SOCIAL.get(player);
		return packet == null ? 0L : packet.eyes();
	}

	static boolean silent(UUID player) {
		Network.Social packet = SOCIAL.get(player);
		return packet != null && packet.silent();
	}

	public static boolean isSilent(UUID player) {
		return silent(player);
	}

	/** True if this entity lives in slowed time. */
	public static boolean slowed(Entity entity) {
		if (ARCHONS.isEmpty() || DEFLECTED.contains(entity.getId())) {
			return false;
		}
		boolean near = false;
		for (Player user : entity.level().players()) {
			if (accelerating(user.getUUID())) {
				if (user.getRootVehicle() == entity.getRootVehicle()) {
					return false;
				}
				near |= user.distanceToSqr(entity) <= Archon.RADIUS * Archon.RADIUS;
			}
		}
		return near;
	}

	/** Recharging implants: {game time when ready, total ticks}. */
	private static final Map<String, long[]> RECHARGING = new java.util.LinkedHashMap<>();

	static void cooldown(Network.Cooldown packet) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level != null) {
			RECHARGING.put(packet.implant(), new long[] {level.getGameTime() + packet.left(), packet.total()});
		}
	}

	static Map<String, long[]> recharging() {
		return RECHARGING;
	}

	private static Network.DeckState deck = new Network.DeckState(0, 0, java.util.List.of(), 0, 0, java.util.List.of());
	private static long uploadEnd;

	static void deck(Network.DeckState state) {
		deck = state;
		uploadEnd = Util.getMillis() + state.uploadLeft() * 50L;
	}

	public static Network.DeckState deck() {
		return deck;
	}

	/** Progress of the running upload from 0 to 1, or -1. */
	static float upload() {
		long left = uploadEnd - Util.getMillis();
		return deck.uploadTotal() == 0 || left <= 0 ? -1.0F : 1.0F - left / (deck.uploadTotal() * 50.0F);
	}

	private static NetView net = new NetView();
	private static int netVersion;
	private static java.util.Set<Integer> targets = java.util.Set.of();

	private static String netJson = "";

	static void net(String json) {
		if (json.equals(netJson)) {
			return;
		}
		netJson = json;
		net = new com.google.gson.Gson().fromJson(json, NetView.class);
		netVersion++;
	}

	public static NetView net() {
		return net;
	}

	public static int netVersion() {
		return netVersion;
	}

	static void targets(java.util.List<Integer> ids) {
		targets = new java.util.HashSet<>(ids);
	}

	static boolean isTarget(int id) {
		return targets.contains(id);
	}

	public static int callState() {
		Network.Social packet = Minecraft.getInstance().player == null ? null
				: SOCIAL.get(Minecraft.getInstance().player.getUUID());
		return packet == null ? 0 : packet.call();
	}

	private static java.util.List<BlockPos> devices = java.util.List.of();
	private static final Map<Integer, Long> REVEALED = new HashMap<>();
	private static final Map<Integer, Long> HIDDEN = new HashMap<>();
	private static long queryUntil;
	private static long psychosisUntil;

	static void devices(java.util.List<Long> positions) {
		devices = positions.stream().map(BlockPos::of).toList();
	}

	static java.util.List<BlockPos> devices() {
		return devices;
	}

	static void effect(Network.Effect packet) {
		long until = Util.getMillis() + packet.ticks() * 50L;
		switch (packet.kind()) {
			case Network.Effect.REVEAL -> REVEALED.put(packet.entity(), until);
			case Network.Effect.HIDE -> HIDDEN.put(packet.entity(), until);
			case Network.Effect.PSYCHOSIS -> psychosisUntil = until;
			case Network.Effect.GLITCH -> PsychosisGlitch.trigger();
			default -> queryUntil = until;
		}
	}

	static boolean revealed(int entity) {
		return Util.getMillis() < REVEALED.getOrDefault(entity, 0L);
	}

	/** Amnesia: this entity is not there for the local player. */
	public static boolean forgotten(int entity) {
		return Util.getMillis() < HIDDEN.getOrDefault(entity, 0L);
	}

	static boolean querying() {
		return Util.getMillis() < queryUntil;
	}

	/** Third stage psychosis, forced by a script. */
	static boolean forcedPsychosis() {
		return Util.getMillis() < psychosisUntil;
	}

	private static final Map<UUID, Network.Look> LOOKS = new HashMap<>();

	static void look(Network.Look packet) {
		LOOKS.put(packet.player(), packet);
	}

	public static Network.Look look(UUID player) {
		return LOOKS.get(player);
	}

	static void clear() {
		LOOKS.clear();
		net = new NetView();
		netJson = "";
		devices = java.util.List.of();
		REVEALED.clear();
		HIDDEN.clear();
		queryUntil = 0;
		psychosisUntil = 0;
		targets = java.util.Set.of();
		deck = new Network.DeckState(0, 0, java.util.List.of(), 0, 0, java.util.List.of());
		RECHARGING.clear();
		ARCHONS.clear();
		LAST_TICK.clear();
		COOLDOWNS.clear();
		DEFLECTED.clear();
		DEFLECTS.clear();
		SOCIAL.clear();
		CAMO_CHANGED.clear();
		DISRUPTED.clear();
		STATES.clear();
		DODGES.clear();
	}

	public static List<String> slots(UUID player) {
		Network.State state = STATES.get(player);
		return state == null ? List.of() : state.slots();
	}

	public static float heat(UUID player) {
		Network.State state = STATES.get(player);
		return state == null ? 0.0F : state.heat();
	}

	public static int humanity(UUID player) {
		Network.State state = STATES.get(player);
		return state == null ? 100 : state.humanity();
	}

	/** Progress of the dodge animation from 0 to 1, or -1 when there is none. */
	public static float dodgeProgress(UUID player) {
		Long start = DODGES.get(player);
		if (start == null || Util.getMillis() - start >= DODGE_MILLIS) {
			return -1.0F;
		}
		return (Util.getMillis() - start) / (float) DODGE_MILLIS;
	}
}
