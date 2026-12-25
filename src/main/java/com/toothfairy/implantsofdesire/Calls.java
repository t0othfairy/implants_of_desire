package com.toothfairy.implantsofdesire;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Calls between two or more players. Voice mods read listeners from their own threads. */
public final class Calls {
	static final class Call {
		final Set<UUID> joined = new LinkedHashSet<>();
		final Set<UUID> ringing = new LinkedHashSet<>();
		int ringTicks = 600;

		Set<UUID> everyone() {
			Set<UUID> all = new LinkedHashSet<>(joined);
			all.addAll(ringing);
			return all;
		}
	}

	static final Map<UUID, Call> CALLS = new HashMap<>();
	private static final Map<UUID, List<UUID>> LISTENERS = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> SPOKE = new ConcurrentHashMap<>();

	/** Who has to hear this speaker. */
	public static List<UUID> listeners(UUID speaker) {
		return LISTENERS.getOrDefault(speaker, List.of());
	}

	public static void spoke(UUID speaker) {
		SPOKE.put(speaker, System.currentTimeMillis());
	}

	static boolean speaking(UUID player) {
		return System.currentTimeMillis() - SPOKE.getOrDefault(player, 0L) < 500;
	}

	/** 0 none, 1 incoming, 2 outgoing, 3 talking. */
	static int state(UUID player) {
		Call call = CALLS.get(player);
		if (call == null) {
			return 0;
		}
		return call.ringing.contains(player) ? 1 : call.joined.size() < 2 ? 2 : 3;
	}

	/** Rebuild the voice routing after any change. */
	static void route() {
		LISTENERS.clear();
		CALLS.forEach((player, call) -> {
			if (call.joined.contains(player) && call.joined.size() > 1) {
				List<UUID> others = new ArrayList<>(call.joined);
				others.remove(player);
				LISTENERS.put(player, List.copyOf(others));
			}
		});
	}

	static void clear() {
		CALLS.clear();
		LISTENERS.clear();
		SPOKE.clear();
	}
}
