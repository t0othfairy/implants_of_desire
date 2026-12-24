package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Stats;
import java.util.Random;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

/** Short screen glitches. The lower the humanity, the more often they come. */
final class PsychosisGlitch {
	private static final Random RANDOM = new Random();
	private static final int[] COLORS = {0xFF0030, 0x00E0FF, 0x000000};
	/** Time left until the next glitch, counted at the original rhythm. */
	private static float left = -1;
	private static long last;
	private static long until;

	static void trigger() {
		until = Util.getMillis() + 500;
	}

	static void render(GuiGraphics graphics, int humanity) {
		long now = Util.getMillis();
		long passed = Math.min(100, now - last);
		last = now;
		float rate = Stats.glitchRate(humanity);
		if (rate == 0) {
			left = -1;
		} else if (left < 0) {
			left = 2000 * rate;
		} else if ((left -= passed * rate) <= 0) {
			trigger();
			// 30 to 500 seconds at the original rhythm.
			left = 30_000 + RANDOM.nextInt(470_001);
		}
		if (now >= until) {
			return;
		}
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		Random frame = new Random(now / 60);
		for (int i = 0; i < 9; i++) {
			int y = frame.nextInt(height);
			int x = frame.nextInt(width);
			graphics.fill(x - width / 4, y, x + frame.nextInt(width / 3 + 1), y + 1 + frame.nextInt(5),
					(50 + frame.nextInt(80)) << 24 | COLORS[frame.nextInt(COLORS.length)]);
		}
	}
}
