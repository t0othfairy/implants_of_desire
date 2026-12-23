package com.toothfairy.implantsofdesire;

import java.util.List;

/** Numbers that follow from the installed implants. Shared by server and client. */
public final class Stats {
	public static final int PSYCHOSIS_HUMANITY = 10;

	public static int humanity(List<String> slots) {
		int cost = 0;
		for (String name : slots) {
			ImplantItem implant = ImplantsOfDesire.IMPLANTS.get(name);
			if (implant != null) {
				cost += implant.cost;
			}
		}
		return Math.max(0, 100 - cost);
	}

	public static float maxHeat(List<String> slots) {
		return slots.contains(ImplantLogic.RADIATOR) ? 110.0F : 100.0F;
	}

	public static float coolingPerSecond(List<String> slots) {
		return slots.contains(ImplantLogic.RADIATOR) ? 4.0F : 2.0F;
	}
}
