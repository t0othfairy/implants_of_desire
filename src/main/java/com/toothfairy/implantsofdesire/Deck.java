package com.toothfairy.implantsofdesire;

import java.util.List;

/** The cyberdecks, installed in the operating system slot. */
public enum Deck {
	BASIC("cyberdeck_basic", 1, 8, 3, List.of("overheat", "short_circuit")),
	ADVANCED("cyberdeck_advanced", 2, 12, 5,
			List.of("overheat", "short_circuit", "reboot_optics", "cripple_movement"));

	public final String id;
	public final int tier;
	public final int ram;
	public final int slots;
	public final List<String> preinstalled;

	Deck(String id, int tier, int ram, int slots, List<String> preinstalled) {
		this.id = id;
		this.tier = tier;
		this.ram = ram;
		this.slots = slots;
		this.preinstalled = preinstalled;
	}

	public static Deck of(List<String> implants) {
		for (Deck deck : values()) {
			if (implants.contains(deck.id)) {
				return deck;
			}
		}
		return null;
	}
}
