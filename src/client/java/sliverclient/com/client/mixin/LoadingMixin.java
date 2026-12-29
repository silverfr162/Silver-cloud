package sliverclient.com.client.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
public class LoadingMixin {
	@Shadow private long fadeOutStart;

	@Unique private long silver$start = -1L;

	// Fonts are not loaded yet at startup, so the letters are drawn as blocks
	@Unique private static final String LETTERS = "SILVERCNT";
	@Unique private static final String[] SHAPES = {
			"01111100001000001110000010000111110", "11111001000010000100001000010011111",
			"10000100001000010000100001000011111", "10001100011000110001100010101000100",
			"11111100001000011110100001000011111", "11110100011000111110101001001010001",
			"01111100001000010000100001000001111", "10001110011010110011100011000110001",
			"11111001000010000100001000010000100"};

	@Inject(method = "render", at = @At("TAIL"), require = 0)
	private void silver$intro(GuiGraphics g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		long now = Util.getMillis();
		if (silver$start < 0) silver$start = now;
		float fade = fadeOutStart < 0 ? 1F : Math.max(0F, 1F - (now - fadeOutStart) / 1000F);
		if (fade <= 0F) return;

		g.nextStratum();
		int width = g.guiWidth(), height = g.guiHeight();
		g.fill(0, 0, width, height, (int) (fade * 255) << 24);

		int px = Math.max(1, width / 150);
		String text = "SILVER CLIENT";
		int x = (width - (text.length() * 6 - 1) * px) / 2;
		int y = height / 2 - 4 * px;
		for (int i = 0; i < text.length(); i++) {
			// each letter rises and fades in after the one before it
			float in = Math.max(0F, Math.min(1F, (now - silver$start - i * 90L) / 400F));
			int alpha = (int) (in * fade * 255);
			int letter = LETTERS.indexOf(text.charAt(i));
			if (letter >= 0 && alpha > 4) {
				int rise = (int) ((1F - in) * 6 * px);
				for (int bit = 0; bit < 35; bit++) {
					if (SHAPES[letter].charAt(bit) != '1') continue;
					int bx = x + i * 6 * px + bit % 5 * px;
					int by = y + bit / 5 * px + rise;
					g.fill(bx, by, bx + px, by + px, alpha << 24 | 0xD5DCE6);
				}
			}
		}

		// moving loading bar
		int barW = width / 4, left = (width - barW) / 2, top = y + 12 * px;
		int pos = (int) ((now - silver$start) / 6 % (barW + 30)) - 30;
		g.fill(left, top, left + barW, top + 2, (int) (fade * 255) << 24 | 0x2A2D34);
		g.fill(left + Math.max(0, pos), top, left + Math.min(barW, pos + 30), top + 2, (int) (fade * 255) << 24 | 0xD5DCE6);
	}
}
