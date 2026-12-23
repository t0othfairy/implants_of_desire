package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Network;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;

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

	static void clear() {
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

	static float heat(UUID player) {
		Network.State state = STATES.get(player);
		return state == null ? 0.0F : state.heat();
	}

	static int humanity(UUID player) {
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
