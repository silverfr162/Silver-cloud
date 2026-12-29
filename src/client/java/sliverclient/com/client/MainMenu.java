package sliverclient.com.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.nio.file.Files;
import java.nio.file.Path;

public class MainMenu extends Screen {
	private static final String[] LABELS = {"Singleplayer", "Multiplayer", "Mods & Cosmetics", "Screenshots", "Options", "Quit Game"};
	private final float[] hover = new float[LABELS.length];
	private final long opened = System.currentTimeMillis();

	public MainMenu() {
		super(Component.literal("Silver Client"));
	}

	// the column of buttons is centred; Quit Game sits a little lower
	private int buttonW(int i) { return i == 5 ? 100 : 160; }
	private int buttonX(int i) { return (width - buttonW(i)) / 2; }
	private int buttonY(int i) { return height / 2 - 48 + i * 23 + (i == 5 ? 10 : 0); }

	private int buttonAt(double mx, double my) {
		for (int i = 0; i < LABELS.length; i++) {
			if (mx >= buttonX(i) && mx < buttonX(i) + buttonW(i) && my >= buttonY(i) && my < buttonY(i) + 20) return i;
		}
		return -1;
	}

	/** Silver Client emblem: a diamond with a cut centre. */
	private void emblem(GuiGraphics g, int cx, int cy) {
		for (int row = -10; row <= 10; row++) {
			int half = 10 - Math.abs(row);
			g.fill(cx - half, cy + row, cx + half + 1, cy + row + 1, Config.shade(row < 0 ? 1.6F : 1.1F, 0xFF));
		}
		for (int row = -4; row <= 4; row++) {
			int half = 4 - Math.abs(row);
			g.fill(cx - half, cy + row, cx + half + 1, cy + row + 1, 0xFF14161B);
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		// dim the whole panorama
		g.fillGradient(0, 0, width, height, 0x90000000, 0xD0000000);

		int logoY = height / 2 - 76;
		int titleW = font.width("SILVER CLIENT") * 3 / 2;
		int logoX = (width - (titleW + 30)) / 2;
		emblem(g, logoX + 10, logoY);
		g.pose().pushMatrix();
		g.pose().translate(logoX + 30F, logoY - 6F);
		g.pose().scale(1.5F, 1.5F);
		g.drawString(font, "SILVER CLIENT", 0, 0, 0xFFFFFFFF, true);
		g.pose().popMatrix();

		int hovered = buttonAt(mouseX, mouseY);
		for (int i = 0; i < LABELS.length; i++) {
			long start = opened + i * 60L;
			float in = System.currentTimeMillis() < start ? 0F : Ui.ease(start, 350);
			hover[i] += ((i == hovered ? 1F : 0F) - hover[i]) * 0.25F;
			int y = buttonY(i) + (int) ((1F - in) * 14);
			int grow = (int) (hover[i] * 3);
			if (in > 0F) {
				Ui.round(g, buttonX(i) - grow, y, buttonW(i) + grow * 2, 20, Ui.mix(0xD816181D, Config.accent(), hover[i]));
				g.drawCenteredString(font, LABELS[i], width / 2, y + 6, 0xFFFFFFFF);
			}
		}

		// player name, top right
		String name = minecraft.getUser().getName();
		int pillW = font.width(name) + 20;
		Ui.round(g, width - pillW - 8, 8, pillW, 18, 0xD816181D);
		g.drawString(font, name, width - pillW + 2, 13, 0xFFFFFFFF, false);

		g.drawCenteredString(font, "Silver Client 1.0.0  |  Minecraft 1.21.11", width / 2, height - 12, 0xFF9AA0AA);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (event.button() != 0) return false;
		switch (buttonAt(event.x(), event.y())) {
			case 0 -> minecraft.setScreen(new SelectWorldScreen(this));
			case 1 -> minecraft.setScreen(new JoinMultiplayerScreen(this));
			case 2 -> minecraft.setScreen(new MenuScreen());
			case 3 -> openScreenshots();
			case 4 -> minecraft.setScreen(new OptionsScreen(this, minecraft.options));
			case 5 -> minecraft.stop();
			default -> {
				return false;
			}
		}
		return true;
	}

	private void openScreenshots() {
		Path dir = minecraft.gameDirectory.toPath().resolve("screenshots");
		try {
			Files.createDirectories(dir);
			Util.getPlatform().openPath(dir);
		} catch (Exception e) {
			sliverclient.com.SilverClient.LOGGER.warn("Could not open screenshots", e);
		}
	}

	@Override
	public boolean shouldCloseOnEsc() { return false; }
}
