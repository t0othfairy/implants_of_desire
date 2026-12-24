package com.toothfairy.implantsofdesire.client;

/**
 * Panel and slot positions are pixels of textures/gui/implants.png.
 * focusX, focusY: point of the player model (in blocks) shown in the middle; zoom: magnification.
 */
enum BodyPart {
	FRONTAL_LOBE(60, 120, 0.0F, 1.72F, 3.6F, 231, 174, 305, 174, 377, 174),
	OPERATING_SYSTEM(60, 278, 0.0F, 1.55F, 2.8F, 231, 324),
	ARMS(60, 424, 0.33F, 1.05F, 2.3F, 230, 469, 307, 469),
	FACE(60, 566, 0.0F, 1.62F, 3.6F, 231, 615, 307, 615),
	SKELETON(60, 712, 0.0F, 1.05F, 1.4F, 231, 760, 305, 760, 377, 760),
	PALMS(1178, 122, 0.33F, 0.75F, 3.4F, 1317, 173, 1393, 173),
	NERVOUS_SYSTEM(1178, 277, 0.0F, 1.3F, 1.7F, 1317, 324, 1393, 324, 1468, 324),
	CIRCULATORY_SYSTEM(1178, 425, 0.0F, 1.2F, 2.3F, 1317, 467, 1393, 467, 1468, 467),
	SKIN(1178, 566, 0.0F, 0.95F, 1.0F, 1317, 613, 1393, 613, 1468, 613),
	LEGS(1178, 713, 0.0F, 0.35F, 2.3F, 1317, 761, 1393, 761);

	static final int PANEL_WIDTH = 440;
	static final int PANEL_HEIGHT = 127;
	static final int SLOT_SIZE = 61;

	final int x;
	final int y;
	final float focusX;
	final float focusY;
	final float zoom;
	final int[] slots;

	BodyPart(int x, int y, float focusX, float focusY, float zoom, int... slots) {
		this.x = x;
		this.y = y;
		this.focusX = focusX;
		this.focusY = focusY;
		this.zoom = zoom;
		this.slots = slots;
	}

	String key() {
		return "part.implants_of_desire." + name().toLowerCase(java.util.Locale.ROOT);
	}

	boolean contains(double px, double py) {
		return px >= x && px < x + PANEL_WIDTH && py >= y && py < y + PANEL_HEIGHT;
	}
}
