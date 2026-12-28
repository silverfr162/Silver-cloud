package sliverclient.com.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.Pack;

import java.util.ArrayList;
import java.util.List;

public class MenuScreen extends Screen {
	private static final String[] TABS = {"Mods", "Resource Packs", "Servers", "Installed", "Edit HUD", "Themes", "Waypoints", "Shaders", "Get Packs", "Get Shaders"};
	private static int tab = 0;
	private int scroll = 0;
	private String dragging;
	private int dragX, dragY;

	private record Row(String label, String state, Runnable click) { }

	public MenuScreen() {
		super(Component.literal("Silver Client"));
	}

	private int left() { return width / 2 - 160; }
	private int top() { return height / 2 - 105; }

	private List<Row> rows() {
		List<Row> rows = new ArrayList<>();
		if (tab == 0) {
			Config.INSTANCE.mods.forEach((name, m) -> rows.add(new Row(name, m.on ? "ON" : "OFF", () -> {
				m.on = !m.on;
				Config.save();
			})));
		} else if (tab == 1) {
			var repo = minecraft.getResourcePackRepository();
			for (Pack pack : repo.getAvailablePacks()) {
				boolean used = repo.getSelectedIds().contains(pack.getId());
				rows.add(new Row(pack.getTitle().getString(), pack.isRequired() ? "REQUIRED" : used ? "ON" : "OFF", () -> {
					if (pack.isRequired()) return;
					if (used) repo.removePack(pack.getId());
					else repo.addPack(pack.getId());
					minecraft.options.updateResourcePacks(repo);
				}));
			}
		} else if (tab == 2) {
			ServerList list = new ServerList(minecraft);
			list.load();
			for (int i = 0; i < list.size(); i++) {
				var server = list.get(i);
				rows.add(new Row(server.name, "JOIN", () -> join(server)));
			}
		} else if (tab == 3) {
			FabricLoader.getInstance().getAllMods().forEach(c -> rows.add(new Row(
					c.getMetadata().getName(), c.getMetadata().getVersion().getFriendlyString(), () -> { })));
		} else if (tab == 5) {
			for (int i = 0; i < Config.THEME_NAMES.length; i++) {
				int id = i;
				rows.add(new Row(Config.THEME_NAMES[i], Config.INSTANCE.theme == i ? "ON" : "", () -> {
					Config.INSTANCE.theme = id;
					Config.save();
				}));
			}
		} else if (tab == 6 && minecraft.player != null) {
			var p = minecraft.player;
			String dim = minecraft.level.dimension().identifier().toString();
			rows.add(new Row("+ Add waypoint here", "", () -> {
				Config.INSTANCE.waypoints.add(new Config.Waypoint(dim, p.getBlockX(), p.getBlockY(), p.getBlockZ()));
				Config.save();
			}));
			for (Config.Waypoint w : Config.INSTANCE.waypoints) {
				rows.add(new Row(w.x() + " " + w.y() + " " + w.z(), "DELETE", () -> {
					Config.INSTANCE.waypoints.remove(w);
					Config.save();
				}));
			}
		} else if (tab == 7) {
			if (!FabricLoader.getInstance().isModLoaded("iris")) {
				rows.add(new Row("Install Iris to use shaders", "", () -> { }));
			} else {
				String current = Shaders.current();
				rows.add(new Row("No shaders", current == null ? "ON" : "", () -> Shaders.apply(null)));
				for (String name : Shaders.list()) {
					rows.add(new Row(name, name.equals(current) ? "ON" : "", () -> Shaders.apply(name)));
				}
			}
		} else if (tab == 8 || tab == 9) {
			String type = tab == 8 ? "resourcepack" : "shader";
			Downloads.search(type);
			var items = Downloads.RESULTS.get(type);
			if (items == null) {
				String status = Downloads.STATUS.getOrDefault(type, "Loading...");
				rows.add(new Row(status, "", () -> {
					if (status.startsWith("Failed")) Downloads.STATUS.remove(type);
				}));
			} else {
				for (Downloads.Item item : items) {
					rows.add(new Row(item.title(), Downloads.STATUS.getOrDefault(item.id(), "GET"), () -> Downloads.install(item, type)));
				}
			}
		}
		return rows;
	}

	private void join(ServerData server) {
		var mc = minecraft;
		if (mc.level != null) mc.disconnectFromWorld(Component.literal("Switching server"));
		ConnectScreen.startConnecting(new MainMenu(), mc, ServerAddress.parseString(server.ip), server, false, null);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		int l = left(), t = top();
		if (tab != 4) {
			g.fill(l, t, l + 320, t + 204, 0xE614161B);
			g.fill(l, t, l + 320, t + 2, Config.accent());
		}
		g.drawString(font, "SILVER CLIENT", l + 8, t + 8, 0xFFC9D1DC, true);
		for (int i = 0; i < TABS.length; i++) {
			int y = t + 24 + i * 18;
			g.fill(l + 6, y, l + 96, y + 17, i == tab ? Config.accent() : 0xFF23262E);
			g.drawString(font, TABS[i], l + 11, y + 5, 0xFFFFFFFF, false);
		}
		if (tab == 4) {
			g.drawString(font, "Drag elements to move them", l + 108, t + 8, 0xFFFFFFFF, true);
			Config.INSTANCE.mods.forEach((name, m) -> {
				if (m.on && m.x >= 0) {
					g.fill(m.x - 3, m.y - 3, m.x + 60, m.y + 12, 0x50C0C8D4);
					g.drawString(font, name, m.x, m.y, 0xFFFFFFFF, true);
				}
			});
			return;
		}
		List<Row> rows = rows();
		scroll = Math.max(0, Math.min(scroll, rows.size() - 9));
		if (rows.isEmpty()) g.drawString(font, "Nothing here yet", l + 108, t + 32, 0xFF9099A6, false);
		for (int i = 0; i < 9 && i + scroll < rows.size(); i++) {
			Row row = rows.get(i + scroll);
			int y = t + 28 + i * 19;
			boolean hover = mouseX >= l + 102 && mouseX < l + 314 && mouseY >= y && mouseY < y + 17;
			g.fill(l + 102, y, l + 314, y + 17, hover ? 0xFF343945 : 0xFF23262E);
			g.drawString(font, font.plainSubstrByWidth(row.label(), 125), l + 107, y + 5, 0xFFFFFFFF, false);
			String state = font.plainSubstrByWidth(row.state(), 75);
			g.drawString(font, state, l + 309 - font.width(state), y + 5,
					"ON".equals(state) ? 0xFF7CE08A : 0xFF9099A6, false);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (event.button() != 0) return false;
		double mx = event.x(), my = event.y();
		int l = left(), t = top();
		for (int i = 0; i < TABS.length; i++) {
			int y = t + 24 + i * 18;
			if (mx >= l + 6 && mx < l + 96 && my >= y && my < y + 17) {
				tab = i;
				scroll = 0;
				return true;
			}
		}
		if (tab == 4) {
			Config.INSTANCE.mods.forEach((name, m) -> {
				if (m.on && m.x >= 0 && mx >= m.x - 3 && mx < m.x + 60 && my >= m.y - 3 && my < m.y + 12) {
					dragging = name;
					dragX = (int) mx - m.x;
					dragY = (int) my - m.y;
				}
			});
			return true;
		}
		List<Row> rows = rows();
		for (int i = 0; i < 9 && i + scroll < rows.size(); i++) {
			int y = t + 28 + i * 19;
			if (mx >= l + 102 && mx < l + 314 && my >= y && my < y + 17) {
				rows.get(i + scroll).click().run();
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging == null) return false;
		var m = Config.INSTANCE.mods.get(dragging);
		m.x = Math.max(0, Math.min(width - 20, (int) event.x() - dragX));
		m.y = Math.max(0, Math.min(height - 10, (int) event.y() - dragY));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) Config.save();
		dragging = null;
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		scroll -= (int) Math.signum(sy);
		return true;
	}

	@Override
	public boolean isPauseScreen() { return false; }
}
