package sliverclient.com.client;

import net.minecraft.client.gui.GuiGraphics;

/** Small drawing and animation helpers. */
public class Ui {
	public static void round(GuiGraphics g, int x, int y, int w, int h, int color) {
		g.fill(x + 2, y, x + w - 2, y + h, color);
		g.fill(x, y + 2, x + 2, y + h - 2, color);
		g.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
		g.fill(x + 1, y + 1, x + 2, y + 2, color);
		g.fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
		g.fill(x + 1, y + h - 2, x + 2, y + h - 1, color);
		g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
	}

	/** Ease-out from 0 to 1 over the given time. */
	public static float ease(long start, int millis) {
		float t = Math.min(1F, (System.currentTimeMillis() - start) / (float) millis);
		return 1F - (1F - t) * (1F - t) * (1F - t);
	}

	public static int mix(int a, int b, float t) {
		int out = 0;
		for (int shift = 0; shift <= 24; shift += 8) {
			int from = (a >>> shift) & 255, to = (b >>> shift) & 255;
			out |= (int) (from + (to - from) * t) << shift;
		}
		return out;
	}
}
