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

	static void clear() {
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
