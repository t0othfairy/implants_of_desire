package com.toothfairy.implantsofdesire;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Who is calling whom. Voice mods read this from their own threads. */
public final class Calls {
	public static final int NONE = 0;
	public static final int INCOMING = 1;
	public static final int OUTGOING = 2;
	public static final int ACTIVE = 3;

	public static final class Call {
		public final UUID caller;
		public final UUID callee;
		public volatile boolean active;
		int ringTicks = 600;

		Call(UUID caller, UUID callee) {
			this.caller = caller;
			this.callee = callee;
		}

		public UUID other(UUID player) {
			return player.equals(caller) ? callee : caller;
		}
	}

	private static final Map<UUID, Call> CALLS = new ConcurrentHashMap<>();

	static Call get(UUID player) {
		return CALLS.get(player);
	}

	static void start(UUID caller, UUID callee) {
		Call call = new Call(caller, callee);
		CALLS.put(caller, call);
		CALLS.put(callee, call);
	}

	static void end(Call call) {
		CALLS.remove(call.caller, call);
		CALLS.remove(call.callee, call);
	}

	static List<Call> all() {
		return new ArrayList<>(CALLS.values().stream().distinct().toList());
	}

	static int state(UUID player) {
		Call call = CALLS.get(player);
		if (call == null) {
			return NONE;
		}
		return call.active ? ACTIVE : call.caller.equals(player) ? OUTGOING : INCOMING;
	}

	/** The other side of an accepted call, or null. */
	public static UUID talkingTo(UUID player) {
		Call call = CALLS.get(player);
		return call != null && call.active ? call.other(player) : null;
	}
}
