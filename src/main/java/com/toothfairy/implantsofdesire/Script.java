package com.toothfairy.implantsofdesire;

import java.util.Locale;

/** Quickhacks: level 1-5, memory, upload and recharge times in ticks. */
public enum Script {
	FRIENDLY_MODE(1, 2, 5, 200, Kind.SELF, "hardware", false),
	QUERY(2, 5, 20, 400, Kind.SELF, "hardware", true),
	CAMERA_CONTROL(1, 6, 30, 200, Kind.DEVICE, "hardware", false),
	SHORT_CIRCUIT(2, 4, 30, 160, Kind.ENEMY, "combat", false),
	CONTAGION(2, 5, 60, 300, Kind.ENEMY, "combat", false),
	OVERHEAT(3, 5, 100, 300, Kind.ENEMY, "combat", false),
	SYNAPSE_MELT(4, 14, 60, 600, Kind.ENEMY, "combat", false),
	MIND_DESTRUCTION(5, 14, 180, 1200, Kind.ENEMY, "ideal", false),
	CYBERPSYCHOSIS(5, 22, 30, 1200, Kind.ENEMY, "ideal", false),
	AMNESIA(3, 10, 200, 600, Kind.ENEMY, "spy", true),
	DISTRACTION(2, 7, 140, 300, Kind.ENEMY, "spy", true);

	public enum Kind {
		ENEMY, SELF, DEVICE
	}

	public final int level;
	public final int ram;
	public final int uploadTicks;
	public final int cooldownTicks;
	public final Kind kind;
	public final String type;
	public final boolean undetectable;

	Script(int level, int ram, int uploadTicks, int cooldownTicks, Kind kind, String type, boolean undetectable) {
		this.level = level;
		this.ram = ram;
		this.uploadTicks = uploadTicks;
		this.cooldownTicks = cooldownTicks;
		this.kind = kind;
		this.type = type;
		this.undetectable = undetectable;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Script byId(String id) {
		for (Script script : values()) {
			if (script.id().equals(id)) {
				return script;
			}
		}
		return null;
	}

	/** Tougher and more augmented targets cost more memory. */
	public int cost(float targetMaxHealth, int targetImplants) {
		return ram + Math.min(4, (int) (Math.max(0.0F, targetMaxHealth - 20.0F) / 20.0F)) + targetImplants / 3;
	}
}
