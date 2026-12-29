package sliverclient.com.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/** Popular packs for 1.21.11 from the public Modrinth API. */
public class Downloads {
	public record Item(String id, String title) { }

	private static final HttpClient HTTP = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
	private static final String API = "https://api.modrinth.com/v2/";
	public static final Map<String, List<Item>> RESULTS = new ConcurrentHashMap<>();
	public static final Map<String, String> STATUS = new ConcurrentHashMap<>();

	private static HttpRequest request(String url) {
		return HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "silver-client/1.0.0").build();
	}

	private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

	private static String get(String url) throws Exception {
		var response = HTTP.send(request(url), HttpResponse.BodyHandlers.ofString());
		if (response.statusCode() != 200) throw new IllegalStateException("HTTP " + response.statusCode());
		return response.body();
	}

	/** Downloads Iris and the Sodium version it asks for into the mods folder. Needs a restart. */
	public static void installShaderMods() {
		String old = STATUS.get("iris-mods");
		if ("Downloading...".equals(old) || "Done, restart the game".equals(old)) return;
		STATUS.put("iris-mods", "Downloading...");
		Path mods = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("mods");
		CompletableFuture.runAsync(() -> {
			try {
				String query = "?game_versions=" + enc("[\"1.21.11\"]") + "&loaders=" + enc("[\"fabric\"]");
				JsonObject iris = JsonParser.parseString(get(API + "project/iris/version" + query))
						.getAsJsonArray().get(0).getAsJsonObject();
				JsonObject sodium = null;
				for (JsonElement e : iris.getAsJsonArray("dependencies")) {
					JsonObject dep = e.getAsJsonObject();
					if (dep.get("dependency_type").getAsString().equals("required") && !dep.get("version_id").isJsonNull()) {
						sodium = JsonParser.parseString(get(API + "version/" + dep.get("version_id").getAsString())).getAsJsonObject();
					}
				}
				if (sodium == null) {
					sodium = JsonParser.parseString(get(API + "project/sodium/version" + query)).getAsJsonArray().get(0).getAsJsonObject();
				}
				Files.createDirectories(mods);
				if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("sodium")) saveJar(sodium, mods);
				saveJar(iris, mods);
				STATUS.put("iris-mods", "Done, restart the game");
			} catch (Exception e) {
				sliverclient.com.SilverClient.LOGGER.warn("Could not install Iris", e);
				STATUS.put("iris-mods", "Failed, click to retry");
			}
		});
	}

	private static void saveJar(JsonObject version, Path dir) throws Exception {
		var files = version.getAsJsonArray("files");
		JsonObject file = files.get(0).getAsJsonObject();
		for (JsonElement e : files) {
			if (e.getAsJsonObject().get("primary").getAsBoolean()) file = e.getAsJsonObject();
		}
		String name = Path.of(file.get("filename").getAsString()).getFileName().toString();
		if (!name.endsWith(".jar")) throw new IllegalStateException("Not a jar");
		Path temp = dir.resolve(name + ".part");
		var response = HTTP.send(request(file.get("url").getAsString()), HttpResponse.BodyHandlers.ofFile(temp));
		if (response.statusCode() != 200) throw new IllegalStateException("HTTP " + response.statusCode());
		Files.move(temp, dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
	}

	/** type is "resourcepack" or "shader". Loads once; a failed load can be retried. */
	public static void search(String type) {
		if (STATUS.putIfAbsent(type, "Loading...") != null) return;
		CompletableFuture.runAsync(() -> {
			try {
				String facets = "[[\"project_type:" + type + "\"],[\"versions:1.21.11\"]]";
				JsonObject json = JsonParser.parseString(get(API + "search?limit=100&index=downloads&facets=" + enc(facets))).getAsJsonObject();
				List<Item> items = new ArrayList<>();
				for (JsonElement e : json.getAsJsonArray("hits")) {
					JsonObject o = e.getAsJsonObject();
					items.add(new Item(o.get("project_id").getAsString(), o.get("title").getAsString()));
				}
				RESULTS.put(type, items);
			} catch (Exception e) {
				STATUS.put(type, "Failed, click to retry");
			}
		});
	}

	public static void install(Item item, String type) {
		String old = STATUS.get(item.id());
		if ("...".equals(old) || "DONE".equals(old)) return;
		STATUS.put(item.id(), "...");
		Minecraft mc = Minecraft.getInstance();
		Path dir = type.equals("shader") ? mc.gameDirectory.toPath().resolve("shaderpacks") : mc.getResourcePackDirectory();
		CompletableFuture.runAsync(() -> {
			try {
				String url = API + "project/" + item.id() + "/version?game_versions=" + enc("[\"1.21.11\"]");
				if (type.equals("shader")) url += "&loaders=" + enc("[\"iris\"]");
				var files = JsonParser.parseString(get(url)).getAsJsonArray().get(0).getAsJsonObject().getAsJsonArray("files");
				JsonObject file = files.get(0).getAsJsonObject();
				for (JsonElement e : files) {
					if (e.getAsJsonObject().get("primary").getAsBoolean()) file = e.getAsJsonObject();
				}
				// keep only the file name, so a download can never land outside the folder
				String name = Path.of(file.get("filename").getAsString()).getFileName().toString();
				if (!name.endsWith(".zip")) throw new IllegalStateException("Not a zip");
				Files.createDirectories(dir);
				Path temp = dir.resolve(name + ".part");
				var response = HTTP.send(request(file.get("url").getAsString()), HttpResponse.BodyHandlers.ofFile(temp));
				if (response.statusCode() != 200) throw new IllegalStateException("HTTP " + response.statusCode());
				Files.move(temp, dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
				STATUS.put(item.id(), "DONE");
				mc.execute(() -> mc.getResourcePackRepository().reload());
			} catch (Exception e) {
				sliverclient.com.SilverClient.LOGGER.warn("Download failed", e);
				STATUS.put(item.id(), "FAILED");
			}
		});
	}
}
