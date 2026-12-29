package sliverclient.com.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.Pack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MenuScreen extends Screen {
	private static final String[] TABS = {"Mods", "Resource Packs", "Get Packs", "Shaders", "Get Shaders",
			"Servers", "Waypoints", "Themes", "Installed", "Edit HUD"};
	private static final int MODS = 0, PACKS = 1, GET_PACKS = 2, SHADERS = 3, GET_SHADERS = 4,
			SERVERS = 5, WAYPOINTS = 6, THEMES = 7, INSTALLED = 8, EDIT_HUD = 9;
	private static int tab = MODS;

	private record Row(String label, String state, Runnable click) { }

	private final long opened = System.currentTimeMillis();
	private final Map<String, Float> anim = new HashMap<>();
	private long tabChanged = opened, refreshed;
	private List<Row> rows = new ArrayList<>();
	private EditBox search;
	private int scroll;
	private String dragging;
	private int dragX, dragY;

	private static String startQuery = "";

	/** Opens the menu on a chosen tab, optionally already searched. */
	public static MenuScreen at(int startTab, String query) {
		tab = startTab;
		startQuery = query;
		return new MenuScreen();
	}

	public MenuScreen() {
		super(Component.literal("Silver Client"));
	}

	private int panelW() { return Math.min(430, width - 16); }
	private int panelH() { return Math.min(240, height - 16); }
	private int left() { return (width - panelW()) / 2; }
	private int top() { return (height - panelH()) / 2; }
	private boolean grid() { return tab == MODS || tab == THEMES; }
	private int columns() { return grid() ? 3 : 1; }
	private int cellH() { return grid() ? 46 : 22; }
	private int areaX() { return left() + 108; }
	private int areaY() { return top() + 34; }
	private int areaW() { return panelW() - 116; }
	private int areaH() { return panelH() - 42; }

	@Override
	protected void init() {
		search = new EditBox(font, left() + panelW() - 128, top() + 9, 120, 16, Component.literal("Search"));
		search.setHint(Component.literal("Search..."));
		search.setResponder(text -> {
			scroll = 0;
			refreshed = 0;
		});
		search.visible = tab != EDIT_HUD;
		search.setValue(startQuery);
		startQuery = "";
		addRenderableWidget(search);
		refreshed = 0;
	}

	private void openTab(int i) {
		tab = i;
		scroll = 0;
		tabChanged = System.currentTimeMillis();
		search.setValue("");
		search.visible = tab != EDIT_HUD;
		refreshed = 0;
	}

	private void refresh() {
		if (System.currentTimeMillis() - refreshed < 300) return;
		refreshed = System.currentTimeMillis();
		String query = search.getValue().toLowerCase();
		rows = build();
		rows.removeIf(row -> !row.label().toLowerCase().contains(query));
	}

	private List<Row> build() {
		List<Row> list = new ArrayList<>();
		if (tab == MODS) {
			Config.INSTANCE.mods.forEach((name, m) -> list.add(new Row(name, m.on ? "ON" : "OFF", () -> {
				m.on = !m.on;
				Config.save();
			})));
		} else if (tab == PACKS) {
			var repo = minecraft.getResourcePackRepository();
			for (Pack pack : repo.getAvailablePacks()) {
				boolean used = repo.getSelectedIds().contains(pack.getId());
				list.add(new Row(pack.getTitle().getString(), pack.isRequired() ? "REQUIRED" : used ? "ON" : "OFF", () -> {
					if (pack.isRequired()) return;
					if (used) repo.removePack(pack.getId());
					else repo.addPack(pack.getId());
					minecraft.options.updateResourcePacks(repo);
				}));
			}
		} else if (tab == GET_PACKS || tab == GET_SHADERS) {
			String type = tab == GET_PACKS ? "resourcepack" : "shader";
			Downloads.search(type);
			var items = Downloads.RESULTS.get(type);
			if (items == null) {
				String status = Downloads.STATUS.getOrDefault(type, "Loading...");
				list.add(new Row(status, "", () -> {
					if (status.startsWith("Failed")) Downloads.STATUS.remove(type);
				}));
			} else {
				for (Downloads.Item item : items) {
					list.add(new Row(item.title(), Downloads.STATUS.getOrDefault(item.id(), "GET"), () -> Downloads.install(item, type)));
				}
			}
		} else if (tab == SHADERS) {
			if (!FabricLoader.getInstance().isModLoaded("iris")) {
				list.add(new Row(Downloads.STATUS.getOrDefault("iris-mods", "Click to install Iris + Sodium"), "",
						Downloads::installShaderMods));
			} else {
				String current = Shaders.current();
				list.add(new Row("No shaders", current == null ? "ON" : "OFF", () -> Shaders.apply(null)));
				for (String name : Shaders.list()) {
					list.add(new Row(name, name.equals(current) ? "ON" : "OFF", () -> Shaders.apply(name)));
				}
			}
		} else if (tab == SERVERS) {
			ServerList servers = new ServerList(minecraft);
			servers.load();
			for (int i = 0; i < servers.size(); i++) {
				ServerData server = servers.get(i);
				list.add(new Row(server.name, "JOIN", () -> join(server)));
			}
		} else if (tab == WAYPOINTS && minecraft.player != null) {
			var p = minecraft.player;
			String dim = minecraft.level.dimension().identifier().toString();
			list.add(new Row("+ Add waypoint here", "", () -> {
				Config.INSTANCE.waypoints.add(new Config.Waypoint(dim, p.getBlockX(), p.getBlockY(), p.getBlockZ()));
				Config.save();
			}));
			for (Config.Waypoint w : Config.INSTANCE.waypoints) {
				list.add(new Row(w.x() + " " + w.y() + " " + w.z(), "DELETE", () -> {
					Config.INSTANCE.waypoints.remove(w);
					Config.save();
				}));
			}
		} else if (tab == THEMES) {
			for (int i = 0; i < Config.THEME_NAMES.length; i++) {
				int id = i;
				list.add(new Row(Config.THEME_NAMES[i], Config.INSTANCE.theme == i ? "ON" : "OFF", () -> {
					Config.INSTANCE.theme = id;
					Config.save();
				}));
			}
		} else if (tab == INSTALLED) {
			FabricLoader.getInstance().getAllMods().forEach(c -> list.add(new Row(
					c.getMetadata().getName(), c.getMetadata().getVersion().getFriendlyString(), () -> { })));
		}
		return list;
	}

	private void join(ServerData server) {
		var mc = minecraft;
		if (mc.level != null) mc.disconnectFromWorld(Component.literal("Switching server"));
		ConnectScreen.startConnecting(new MainMenu(), mc, ServerAddress.parseString(server.ip), server, false, null);
	}

	private float approach(String key, float target) {
		float now = anim.getOrDefault(key, target);
		now += (target - now) * 0.25F;
		anim.put(key, now);
		return now;
	}

	private int maxScroll() {
		int lines = (rows.size() + columns() - 1) / columns();
		return Math.max(0, lines * cellH() - areaH());
	}

	/** Index of the card under the mouse, or -1. */
	private int cardAt(double mx, double my) {
		if (mx < areaX() || mx >= areaX() + areaW() || my < areaY() || my >= areaY() + areaH()) return -1;
		int column = (int) ((mx - areaX()) * columns() / areaW());
		int line = (int) ((my - areaY() + scroll) / cellH());
		int i = line * columns() + column;
		return i < rows.size() ? i : -1;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		if (tab == EDIT_HUD) {
			renderEditor(g);
			return;
		}
		refresh();
		scroll = Math.max(0, Math.min(scroll, maxScroll()));
		int l = left(), t = top();
		int slide = (int) ((1F - Ui.ease(opened, 250)) * 30);

		g.pose().pushMatrix();
		g.pose().translate(0F, (float) slide);
		Ui.round(g, l, t, panelW(), panelH(), Config.shade(0.16F, 0xF2));
		Ui.round(g, l + 4, t + 4, 98, panelH() - 8, Config.shade(0.1F, 0xFF));
		g.drawString(font, "SILVER", l + 12, t + 12, Config.shade(1.6F, 0xFF), true);
		g.drawString(font, "CLIENT", l + 14 + font.width("SILVER"), t + 12, 0xFF8B919C, false);
		g.drawString(font, TABS[tab], areaX(), t + 13, 0xFFFFFFFF, false);

		float highlight = approach("tab", tab);
		Ui.round(g, l + 8, t + 28 + (int) (highlight * 20), 90, 18, Config.accent());
		for (int i = 0; i < TABS.length; i++) {
			g.drawString(font, TABS[i], l + 14, t + 33 + i * 20, i == tab ? 0xFFFFFFFF : 0xFFAAB0BA, false);
		}

		int fade = (int) ((1F - Ui.ease(tabChanged, 220)) * 24);
		g.enableScissor(areaX(), areaY(), areaX() + areaW(), areaY() + areaH());
		if (rows.isEmpty()) g.drawString(font, "Nothing here yet", areaX() + 4, areaY() + 6, 0xFF8B919C, false);
		int hovered = cardAt(mouseX, mouseY);
		int w = areaW() / columns();
		for (int i = 0; i < rows.size(); i++) {
			int x = areaX() + (i % columns()) * w + fade;
			int y = areaY() + (i / columns()) * cellH() - scroll;
			if (y > areaY() + areaH() || y + cellH() < areaY()) continue;
			card(g, rows.get(i), x, y, w - 4, cellH() - 4, i == hovered);
		}
		g.disableScissor();
		super.render(g, mouseX, mouseY, delta);
		g.pose().popMatrix();
	}

	private void card(GuiGraphics g, Row row, int x, int y, int w, int h, boolean hover) {
		float glow = approach("h" + tab + row.label(), hover ? 1F : 0F);
		Ui.round(g, x, y, w, h, Ui.mix(Config.shade(0.28F, 0xFF), Config.shade(0.55F, 0xFF), glow));
		boolean isSwitch = row.state().equals("ON") || row.state().equals("OFF");
		if (grid()) {
			g.drawString(font, font.plainSubstrByWidth(row.label(), w - 12), x + 6, y + 8, 0xFFFFFFFF, false);
		} else {
			g.drawString(font, font.plainSubstrByWidth(row.label(), w - 96), x + 8, y + 5, 0xFFFFFFFF, false);
		}
		if (isSwitch) {
			float on = approach("s" + tab + row.label(), row.state().equals("ON") ? 1F : 0F);
			int sx = x + w - 28, sy = y + h - 15;
			Ui.round(g, sx, sy, 22, 11, Ui.mix(0xFF4A4F59, Config.accent(), on));
			Ui.round(g, sx + 1 + (int) (on * 11), sy + 1, 9, 9, 0xFFFFFFFF);
			if (grid()) g.drawString(font, row.state().equals("ON") ? "Enabled" : "Disabled", x + 6, sy + 2, 0xFF9AA0AA, false);
		} else {
			String state = font.plainSubstrByWidth(row.state(), 80);
			g.drawString(font, state, x + w - 8 - font.width(state), y + 5, Config.shade(1.5F, 0xFF), false);
		}
	}

	private void renderEditor(GuiGraphics g) {
		g.drawCenteredString(font, "Drag elements to move them", width / 2, height / 2 - 30, 0xFFFFFFFF);
		Ui.round(g, width / 2 - 30, height / 2 - 10, 60, 20, Config.accent());
		g.drawCenteredString(font, "Done", width / 2, height / 2 - 4, 0xFFFFFFFF);
		Config.INSTANCE.mods.forEach((name, m) -> {
			if (m.on && m.x >= 0) {
				g.fill(m.x - 3, m.y - 3, m.x + 70, m.y + 12, 0x60000000);
				g.drawString(font, name, m.x, m.y, Config.shade(1.5F, 0xFF), true);
			}
		});
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (event.button() != 0) return false;
		double mx = event.x(), my = event.y();
		if (tab == EDIT_HUD) {
			if (Math.abs(mx - width / 2.0) < 30 && Math.abs(my - height / 2.0) < 10) {
				openTab(MODS);
				return true;
			}
			Config.INSTANCE.mods.forEach((name, m) -> {
				if (m.on && m.x >= 0 && mx >= m.x - 3 && mx < m.x + 70 && my >= m.y - 3 && my < m.y + 12) {
					dragging = name;
					dragX = (int) mx - m.x;
					dragY = (int) my - m.y;
				}
			});
			return true;
		}
		if (super.mouseClicked(event, doubled)) return true;
		for (int i = 0; i < TABS.length; i++) {
			int y = top() + 28 + i * 20;
			if (mx >= left() + 8 && mx < left() + 98 && my >= y && my < y + 18) {
				openTab(i);
				return true;
			}
		}
		int card = cardAt(mx, my);
		if (card < 0) return false;
		rows.get(card).click().run();
		refreshed = 0;
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging == null) return super.mouseDragged(event, dx, dy);
		var m = Config.INSTANCE.mods.get(dragging);
		m.x = Math.max(0, Math.min(width - 20, (int) event.x() - dragX));
		m.y = Math.max(0, Math.min(height - 10, (int) event.y() - dragY));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) Config.save();
		dragging = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		scroll -= (int) (sy * 20);
		return true;
	}

	@Override
	public boolean isPauseScreen() { return false; }
}
