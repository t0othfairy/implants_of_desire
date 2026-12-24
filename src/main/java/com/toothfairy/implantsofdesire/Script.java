package com.toothfairy.implantsofdesire;

import java.util.Locale;

/** Quickhacks. tier is the lowest deck tier that can run it. */
public enum Script {
	OVERHEAT(4, 30, 1),
	SHORT_CIRCUIT(5, 30, 1),
	REBOOT_OPTICS(3, 40, 1),
	CRIPPLE_MOVEMENT(3, 30, 1),
	SYNAPSE_BURNOUT(8, 60, 2);

	public final int ram;
	public final int uploadTicks;
	public final int tier;

	Script(int ram, int uploadTicks, int tier) {
		this.ram = ram;
		this.uploadTicks = uploadTicks;
		this.tier = tier;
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
