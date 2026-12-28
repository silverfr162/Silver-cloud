package sliverclient.com.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;

public class Hud {
	private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
	private static boolean wasLeft, wasRight;

	public static void render(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui) return;
		countClicks(mc);
		Config.INSTANCE.mods.forEach((name, m) -> {
			if (m.on && m.x >= 0) draw(g, name, m.x, m.y);
		});
	}

	private static void countClicks(Minecraft mc) {
		long now = System.currentTimeMillis();
		long win = mc.getWindow().handle();
		boolean l = mc.screen == null && GLFW.glfwGetMouseButton(win, 0) == GLFW.GLFW_PRESS;
		boolean r = mc.screen == null && GLFW.glfwGetMouseButton(win, 1) == GLFW.GLFW_PRESS;
		if (l && !wasLeft) LEFT.add(now);
		if (r && !wasRight) RIGHT.add(now);
		wasLeft = l;
		wasRight = r;
		while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
		while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
	}

	private static void text(GuiGraphics g, String s, int x, int y) {
		var font = Minecraft.getInstance().font;
		g.fill(x - 2, y - 2, x + font.width(s) + 2, y + 10, 0x90000000);
		g.drawString(font, s, x, y, Config.shade(1.5F, 0xFF), true);
	}

	private static void key(GuiGraphics g, String label, boolean down, int x, int y, int w) {
		g.fill(x, y, x + w, y + 18, down ? Config.accent() : 0x90000000);
		g.drawCenteredString(Minecraft.getInstance().font, label, x + w / 2, y + 5, down ? 0xFF101216 : 0xFFFFFFFF);
	}

	static void draw(GuiGraphics g, String name, int x, int y) {
		Minecraft mc = Minecraft.getInstance();
		var p = mc.player;
		var o = mc.options;
		switch (name) {
			case "FPS" -> text(g, mc.getFps() + " FPS", x, y);
			case "CPS" -> text(g, LEFT.size() + " | " + RIGHT.size() + " CPS", x, y);
			case "Coordinates" -> text(g, "XYZ " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ(), x, y);
			case "Direction" -> text(g, "Facing " + p.getDirection().getName(), x, y);
			case "Ping" -> {
				var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
				text(g, (info == null ? 0 : info.getLatency()) + " ms", x, y);
			}
			case "Clock" -> text(g, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), x, y);
			case "Keystrokes" -> {
				key(g, "W", o.keyUp.isDown(), x + 20, y, 18);
				key(g, "A", o.keyLeft.isDown(), x, y + 20, 18);
				key(g, "S", o.keyDown.isDown(), x + 20, y + 20, 18);
				key(g, "D", o.keyRight.isDown(), x + 40, y + 20, 18);
				key(g, "SPACE", o.keyJump.isDown(), x, y + 40, 58);
			}
			case "Armor" -> {
				int row = 0;
				for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
					ItemStack stack = p.getItemBySlot(slot);
					if (!stack.isEmpty()) {
						g.renderItem(stack, x, y + row * 18);
						g.renderItemDecorations(mc.font, stack, x, y + row * 18);
					}
					row++;
				}
			}
			case "Potion Effects" -> {
				int row = 0;
				for (MobEffectInstance e : p.getActiveEffects()) {
					if (SilverClientClient.addedNightVision && e.getEffect().equals(net.minecraft.world.effect.MobEffects.NIGHT_VISION)) continue;
					int sec = e.getDuration() / 20;
					String time = e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60);
					text(g, e.getEffect().value().getDisplayName().getString() + " " + time, x, y + row++ * 13);
				}
			}
			case "Memory" -> {
				Runtime r = Runtime.getRuntime();
				text(g, "RAM " + (r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " MB", x, y);
			}
			case "Speed" -> text(g, String.format("%.1f blocks/s", Math.hypot(p.getX() - p.xOld, p.getZ() - p.zOld) * 20), x, y);
			case "Day" -> text(g, "Day " + mc.level.getDayTime() / 24000L, x, y);
			case "Biome" -> text(g, mc.level.getBiome(p.blockPosition()).unwrapKey()
					.map(k -> k.identifier().getPath()).orElse("unknown"), x, y);
			case "Server" -> text(g, mc.getCurrentServer() == null ? "Singleplayer" : mc.getCurrentServer().ip, x, y);
			case "Held Item" -> {
				ItemStack held = p.getMainHandItem();
				if (!held.isEmpty()) text(g, held.getHoverName().getString() + " x" + held.getCount(), x, y);
			}
			case "Waypoints" -> {
				int row = 0;
				String dim = mc.level.dimension().identifier().toString();
				for (Config.Waypoint w : Config.INSTANCE.waypoints) {
					if (!w.dimension().equals(dim)) continue;
					int dist = (int) Math.sqrt(p.distanceToSqr(w.x(), w.y(), w.z()));
					text(g, w.x() + " " + w.y() + " " + w.z() + " (" + dist + "m)", x, y + row++ * 13);
				}
			}
			default -> { }
		}
	}
}
