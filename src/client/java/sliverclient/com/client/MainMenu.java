package sliverclient.com.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

public class MainMenu extends Screen {
	public MainMenu() {
		super(Component.literal("Silver Client"));
	}

	private void button(String label, int row, Runnable action) {
		addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
				.bounds(width / 2 - 100, height / 2 - 30 + row * 24, 200, 20).build());
	}

	@Override
	protected void init() {
		button("Singleplayer", 0, () -> minecraft.setScreen(new SelectWorldScreen(this)));
		button("Multiplayer", 1, () -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
		button("Silver Client", 2, () -> minecraft.setScreen(new MenuScreen()));
		button("Options", 3, () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
		button("Quit Game", 4, () -> minecraft.stop());
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		g.fillGradient(0, 0, width, height, 0xFF1B1F27, 0xFF07080A);
		g.pose().pushMatrix();
		g.pose().translate(width / 2F, height / 2F - 70);
		g.pose().scale(3F, 3F);
		g.drawCenteredString(font, "SILVER CLIENT", 0, 0, 0xFFE0E6EE);
		g.pose().popMatrix();
		g.fill(width / 2 - 100, height / 2 - 40, width / 2 + 100, height / 2 - 38, Config.accent());
		super.render(g, mouseX, mouseY, delta);
	}

	@Override
	public boolean shouldCloseOnEsc() { return false; }
}
