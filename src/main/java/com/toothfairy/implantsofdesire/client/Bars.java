package com.toothfairy.implantsofdesire.client;

import java.util.function.IntUnaryOperator;
import net.minecraft.client.gui.GuiGraphics;

/** Segmented gauges and frames in the style of the implant screen. */
public final class Bars {
	static final int FRAME = 0xFFFF2A45;

	/** A frame with cut corners around a dark box. */
	public static void frame(GuiGraphics graphics, int x, int y, int width, int height, int color) {
		int cut = Math.min(3, height / 3);
		graphics.fill(x, y, x + width, y + height, 0xF0100306);
		graphics.fill(x + cut, y, x + width, y + 1, color);
		graphics.fill(x, y + height - 1, x + width - cut, y + height, color);
		graphics.fill(x, y + cut, x + 1, y + height, color);
		graphics.fill(x + width - 1, y, x + width, y + height - cut, color);
		for (int i = 0; i < cut; i++) {
			graphics.fill(x + i, y + cut - 1 - i, x + i + 1, y + cut - i, color);
			graphics.fill(x + width - 1 - i, y + height - cut + i, x + width - i, y + height - cut + i + 1, color);
		}
	}

	/** Small bars filling the frame; the colour may differ from segment to segment. */
	public static void draw(GuiGraphics graphics, int x, int y, int width, int height, int segments, float fraction,
			IntUnaryOperator color) {
		frame(graphics, x, y, width, height, FRAME);
		float step = (width - 5) / (float) segments;
		int filled = (int) Math.ceil(Math.max(0.0F, Math.min(1.0F, fraction)) * segments);
		for (int i = 0; i < segments; i++) {
			int from = x + 3 + Math.round(i * step);
			int to = Math.max(from + 1, x + 3 + Math.round((i + 1) * step) - 1);
			graphics.fill(from, y + 2, to, y + height - 2, i < filled ? color.applyAsInt(i) : 0xFF32080E);
		}
	}
}
