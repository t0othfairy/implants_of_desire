package com.toothfairy.implantsofdesire;

/** Body parts in GUI order with their number of slots. */
public enum PartType {
	FRONTAL_LOBE(3), OPERATING_SYSTEM(1), ARMS(1), FACE(2), SKELETON(3), PALMS(2),
	NERVOUS_SYSTEM(3), CIRCULATORY_SYSTEM(3), SKIN(3), LEGS(1);

	public final int slots;

	PartType(int slots) {
		this.slots = slots;
	}

	/** Index of this part's first slot in the flat slot list. */
	public int offset() {
		int sum = 0;
		for (int i = 0; i < ordinal(); i++) {
			sum += values()[i].slots;
		}
		return sum;
	}

	public static final int TOTAL = 22;

	public static PartType ofSlot(int slot) {
		for (PartType part : values()) {
			if (slot < part.offset() + part.slots) {
				return part;
			}
		}
		return LEGS;
	}
}
