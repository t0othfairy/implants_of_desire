package com.toothfairy.implantsofdesire.client;

import com.toothfairy.implantsofdesire.Stats;
import java.util.Random;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

/** First stage of psychosis: a short screen glitch every 30 to 500 seconds. */
final class PsychosisGlitch {
	private static final Random RANDOM = new Random();
	private static final int[] COLORS = {0xFF0030, 0x00E0FF, 0x000000};
	private static long nextAt;
	private static long until;

	static void render(GuiGraphics graphics, int humanity) {
		if (humanity > Stats.PSYCHOSIS_HUMANITY) {
			nextAt = 0;
			until = 0;
			return;
		}
		long now = Util.getMillis();
		if (nextAt == 0) {
			nextAt = now + 2000;
		}
		if (now >= nextAt) {
			until = now + 500;
			nextAt = now + 30_000 + RANDOM.nextInt(470_001);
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
