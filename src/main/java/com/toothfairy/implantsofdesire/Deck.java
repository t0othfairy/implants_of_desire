package com.toothfairy.implantsofdesire;

import java.util.List;

/** The cyberdecks, installed in the operating system slot. level is the highest script level it runs. */
public enum Deck {
	BASIC("cyberdeck_basic", 3, 8, 3),
	ADVANCED("cyberdeck_advanced", 4, 12, 5),
	PSI("cyberdeck_psi", 5, 16, 10);

	public final String id;
	public final int level;
	public final int ram;
	public final int slots;

	Deck(String id, int level, int ram, int slots) {
		this.id = id;
		this.level = level;
		this.ram = ram;
		this.slots = slots;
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
