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
	private static final String[] LABELS = {"Singleplayer", "Multiplayer", "Silver Client", "Screenshots", "Options", "Quit Game"};
	private final float[] hover = new float[LABELS.length];
	private final long opened = System.currentTimeMillis();

	public MainMenu() {
		super(Component.literal("Silver Client"));
	}

	private int buttonY(int i) { return height / 2 - 55 + i * 24; }

	private int buttonAt(double mx, double my) {
		for (int i = 0; i < LABELS.length; i++) {
			if (mx >= 20 && mx < 160 && my >= buttonY(i) && my < buttonY(i) + 20) return i;
		}
		return -1;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		// the moving panorama is already drawn behind this
		g.fill(0, 0, 180, height, Config.shade(0.12F, 0xD8));
		g.fill(180, 0, 181, height, Config.accent());

		g.pose().pushMatrix();
		g.pose().translate(20F, height / 2F - 96);
		g.pose().scale(2.4F, 2.4F);
		g.drawString(font, "SILVER", 0, 0, Config.shade(1.6F, 0xFF), true);
		g.pose().popMatrix();
		g.drawString(font, "C L I E N T", 21, height / 2 - 72, 0xFF9AA0AA, false);

		int hovered = buttonAt(mouseX, mouseY);
		for (int i = 0; i < LABELS.length; i++) {
			// buttons slide in one after another
			float in = Ui.ease(opened + i * 60L, 350);
			if (System.currentTimeMillis() < opened + i * 60L) in = 0F;
			hover[i] += ((i == hovered ? 1F : 0F) - hover[i]) * 0.25F;
			int x = (int) (-150 + 170 * in) + (int) (hover[i] * 6);
			Ui.round(g, x, buttonY(i), 140, 20, Ui.mix(Config.shade(0.3F, 0xE0), Config.accent(), hover[i]));
			g.drawString(font, LABELS[i], x + 10, buttonY(i) + 6, 0xFFFFFFFF, false);
		}
		g.drawString(font, "Silver Client 1.0.0  |  Minecraft 1.21.11", 186, height - 12, 0xFFDDDDDD, true);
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
