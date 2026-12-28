package sliverclient.com.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import org.lwjgl.glfw.GLFW;
import sliverclient.com.SilverClient;

public class SilverClientClient implements ClientModInitializer {
	public static KeyMapping menuKey, zoomKey, freelookKey;
	public static boolean addedNightVision, freelooking;
	public static float lookYaw, lookPitch;
	private static CameraType before;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(SilverClient.id("main"));
		menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.silver-client.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
		zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.silver-client.zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, category));

		freelookKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.silver-client.freelook", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, category));

		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (g, delta) -> {
			if (!Config.on("Crosshair")) {
				original.render(g, delta);
				return;
			}
			int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2, c = Config.accent();
			g.fill(cx - 5, cy, cx - 1, cy + 1, c);
			g.fill(cx + 2, cy, cx + 6, cy + 1, c);
			g.fill(cx, cy - 5, cx + 1, cy - 1, c);
			g.fill(cx, cy + 2, cx + 1, cy + 6, c);
		});

		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof PauseScreen) {
				Screens.getButtons(screen).add(Button.builder(Component.literal("Silver Client"),
						b -> mc.setScreen(new MenuScreen())).bounds(6, 6, 90, 20).build());
			}
		});

		HudElementRegistry.addLast(SilverClient.id("hud"), (graphics, delta) -> Hud.render(graphics));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (menuKey.consumeClick()) mc.setScreen(new MenuScreen());
			if (mc.screen instanceof TitleScreen) mc.setScreen(new MainMenu());
			if (mc.player == null) {
				addedNightVision = false;
				return;
			}
			if (Config.on("Toggle Sprint")) mc.options.keySprint.setDown(true);

			if (Config.on("Fullbright")) {
				if (!mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
					mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false));
					addedNightVision = true;
				}
			} else if (addedNightVision) {
				mc.player.removeEffect(MobEffects.NIGHT_VISION);
				addedNightVision = false;
			}

			boolean want = Config.on("Freelook") && freelookKey.isDown() && mc.screen == null;
			if (want && !freelooking) {
				lookYaw = mc.player.getYRot();
				lookPitch = mc.player.getXRot();
				before = mc.options.getCameraType();
				mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			} else if (!want && freelooking) {
				mc.options.setCameraType(before);
			}
			freelooking = want;

			if (!mc.options.getCameraType().isFirstPerson()) {
				var pl = mc.player;
				int t = pl.tickCount;
				if (Config.on("Flame Trail (only you)")) {
					mc.level.addParticle(ParticleTypes.FLAME, pl.getX(), pl.getY() + 0.1, pl.getZ(), 0, 0, 0);
				}
				if (Config.on("Heart Aura (only you)") && t % 8 == 0) {
					mc.level.addParticle(ParticleTypes.HEART, pl.getRandomX(1.2), pl.getRandomY(), pl.getRandomZ(1.2), 0, 0, 0);
				}
				if (Config.on("Wings (only you)") && t % 3 == 0) {
					double yaw = Math.toRadians(pl.yBodyRot);
					for (int side : new int[]{-1, 1}) {
						for (int i = 1; i <= 5; i++) {
							double out = side * i * 0.18;
							mc.level.addParticle(ParticleTypes.END_ROD,
									pl.getX() + Math.cos(yaw) * out + Math.sin(yaw) * 0.3,
									pl.getY() + 1.1 + Math.sin(i * 0.6) * 0.45,
									pl.getZ() + Math.sin(yaw) * out - Math.cos(yaw) * 0.3, 0, 0, 0);
						}
					}
				}
			}

			// Local cosmetic: spawned only on this client, hidden in first person
			if (Config.on("Halo (only you see it)") && !mc.options.getCameraType().isFirstPerson()) {
				double a = mc.player.tickCount * 0.4;
				mc.level.addParticle(ParticleTypes.END_ROD, mc.player.getX() + Math.cos(a) * 0.4,
						mc.player.getY() + mc.player.getBbHeight() + 0.35, mc.player.getZ() + Math.sin(a) * 0.4, 0, 0, 0);
			}
		});
	}
}
