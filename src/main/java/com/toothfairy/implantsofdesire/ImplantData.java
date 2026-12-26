package com.toothfairy.implantsofdesire;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Everything saved for a player. Empty slots are empty strings. */
public record ImplantData(List<String> slots, float heat, int coolDelay, int humanityOverride) {
	public ImplantData {
		// Saves from before arms and legs got their second slot.
		if (slots.size() == 22) {
			List<String> moved = new ArrayList<>(slots);
			moved.add(5, "");
			moved.add("");
			slots = List.copyOf(moved);
		}
	}

	/** A slot holds the implant's id, for prosthetics optionally followed by the side shown: @R or @L. */
	public static String idOf(String slot) {
		int at = slot.indexOf('@');
		return at < 0 ? slot : slot.substring(0, at);
	}

	/** Cyber eyes and the monovisor do the same job. */
	public static boolean hasEyes(List<String> slots) {
		return slots.contains("cyber_eyes") || slots.contains("monovisor");
	}

	public static boolean isProsthetic(String id) {
		return id.endsWith("_arms") || id.endsWith("_legs");
	}

	public static final int NO_OVERRIDE = 1000;
	public static final ImplantData EMPTY = new ImplantData(Collections.nCopies(PartType.TOTAL, ""), 0.0F, 0, ImplantData.NO_OVERRIDE);

	public static final Codec<ImplantData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.listOf().fieldOf("slots").forGetter(ImplantData::slots),
			Codec.FLOAT.fieldOf("heat").forGetter(ImplantData::heat),
			Codec.INT.fieldOf("cool_delay").forGetter(ImplantData::coolDelay),
			Codec.INT.optionalFieldOf("humanity_override", ImplantData.NO_OVERRIDE).forGetter(ImplantData::humanityOverride)
	).apply(instance, ImplantData::new));

	public ImplantData withSlot(int slot, String implant) {
		List<String> copy = new ArrayList<>(slots);
		while (copy.size() < PartType.TOTAL) {
			copy.add("");
		}
		copy.set(slot, implant);
		return new ImplantData(List.copyOf(copy), heat, coolDelay, humanityOverride);
	}

	public ImplantData withHeat(float newHeat, int delay) {
		return new ImplantData(slots, newHeat, delay, humanityOverride);
	}

	public ImplantData withHumanityOverride(int value) {
		return new ImplantData(slots, heat, coolDelay, value);
	}

	/** The test command can set humanity directly. */
	public int humanity() {
		return humanityOverride != NO_OVERRIDE ? humanityOverride : Stats.humanity(slots);
	}

	public String slot(int slot) {
		return slot < slots.size() ? slots.get(slot) : "";
	}
}
