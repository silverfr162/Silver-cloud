package sliverclient.com.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class Config {
	public static class Mod {
		public boolean on;
		public int x, y;
		Mod(boolean on, int x, int y) { this.on = on; this.x = x; this.y = y; }
	}

	public Map<String, Mod> mods = new LinkedHashMap<>();
	public int theme = 0;
	public java.util.List<Waypoint> waypoints = new java.util.ArrayList<>();
	public record Waypoint(String dimension, int x, int y, int z) { }

	public static final String[] THEME_NAMES = {"Silver", "Midnight Blue", "Emerald", "Crimson", "Violet", "Gold", "Sakura", "Ocean"};
	private static final int[] THEMES = {0xFF8A95A5, 0xFF3D6BE0, 0xFF2FA66A, 0xFFC0394B, 0xFF8454D6, 0xFFD4A22C, 0xFFE06A9F, 0xFF1FA7B8};
	/** A darker or lighter version of the theme colour, with the given alpha. */
	public static int shade(float f, int alpha) {
		int c = accent();
		int r = Math.min(255, (int) (((c >> 16) & 255) * f));
		int g = Math.min(255, (int) (((c >> 8) & 255) * f));
		int b = Math.min(255, (int) ((c & 255) * f));
		return alpha << 24 | r << 16 | g << 8 | b;
	}
	public static int accent() { return THEMES[Math.floorMod(INSTANCE.theme, THEMES.length)]; }

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("silver-client.json");
	public static Config INSTANCE = load();

	private static Config load() {
		Config c = null;
		try {
			if (Files.exists(FILE)) c = GSON.fromJson(Files.readString(FILE), Config.class);
		} catch (Exception ignored) {
		}
		if (c == null || c.mods == null) c = new Config();
		String[] hud = {"FPS", "CPS", "Coordinates", "Direction", "Ping", "Keystrokes", "Armor", "Potion Effects", "Clock"};
		int[][] pos = {{4, 4}, {4, 18}, {4, 32}, {4, 46}, {4, 60}, {4, 80}, {4, 150}, {120, 4}, {200, 4}};
		for (int i = 0; i < hud.length; i++) c.mods.putIfAbsent(hud[i], new Mod(i < 6, pos[i][0], pos[i][1]));
		c.mods.putIfAbsent("Toggle Sprint", new Mod(false, -1, -1));
		c.mods.putIfAbsent("Zoom", new Mod(true, -1, -1));
		for (String s : new String[]{"Fullbright", "Crosshair", "Freelook", "Halo (only you see it)"}) c.mods.putIfAbsent(s, new Mod(false, -1, -1));
		c.mods.putIfAbsent("Waypoints", new Mod(true, 120, 20));
		String[] extra = {"Memory", "Speed", "Day", "Biome", "Server", "Held Item"};
		for (int i = 0; i < extra.length; i++) c.mods.putIfAbsent(extra[i], new Mod(false, 250, 20 + i * 14));
		for (String s : new String[]{"Flame Trail (only you)", "Heart Aura (only you)", "Wings (only you)"}) c.mods.putIfAbsent(s, new Mod(false, -1, -1));
		return c;
	}

	public static boolean on(String name) { return INSTANCE.mods.get(name).on; }

	public static void save() {
		try {
			Files.writeString(FILE, GSON.toJson(INSTANCE));
		} catch (Exception e) {
			sliverclient.com.SilverClient.LOGGER.warn("Could not save config", e);
		}
	}
}
