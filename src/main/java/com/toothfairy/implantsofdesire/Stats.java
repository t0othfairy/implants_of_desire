package com.toothfairy.implantsofdesire;

import java.util.List;

/** Numbers that follow from the installed implants. Shared by server and client. */
public final class Stats {
	public static final int PSYCHOSIS_HUMANITY = 10;

	public static final int SEVERE_PSYCHOSIS_HUMANITY = -15;

	/** How many times more often than the original rhythm the screen glitches. */
	public static float glitchRate(int humanity) {
		if (humanity > PSYCHOSIS_HUMANITY) {
			return 0.0F;
		}
		return humanity <= SEVERE_PSYCHOSIS_HUMANITY ? 1.5F * 2.5F : 1.5F;
	}

	public static int humanity(List<String> slots) {
		int cost = 0;
		for (String name : slots) {
			ImplantItem implant = ImplantsOfDesire.IMPLANTS.get(name);
			if (implant != null) {
				cost += implant.cost;
			}
		}
		return 100 - cost;
	}

	public static float maxHeat(List<String> slots) {
		return slots.contains(ImplantLogic.RADIATOR) ? 110.0F : 100.0F;
	}

	public static float coolingPerSecond(List<String> slots) {
		return slots.contains(ImplantLogic.RADIATOR) ? 4.0F : 2.0F;
	}
}
