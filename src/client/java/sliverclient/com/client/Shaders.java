package sliverclient.com.client;

import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Talks to Iris by reflection, so the mod still runs without it. */
public class Shaders {
	private static Class<?> iris() throws ClassNotFoundException {
		return Class.forName("net.irisshaders.iris.Iris");
	}

	public static List<String> list() {
		List<String> names = new ArrayList<>();
		try {
			Path dir = (Path) iris().getMethod("getShaderpacksDirectory").invoke(null);
			try (DirectoryStream<Path> files = Files.newDirectoryStream(dir)) {
				for (Path p : files) {
					if (Files.isDirectory(p) || p.toString().endsWith(".zip")) names.add(p.getFileName().toString());
				}
			}
		} catch (Exception e) {
			sliverclient.com.SilverClient.LOGGER.warn("Could not list shader packs", e);
		}
		return names;
	}

	public static String current() {
		try {
			Object config = iris().getMethod("getIrisConfig").invoke(null);
			if (!(boolean) config.getClass().getMethod("areShadersEnabled").invoke(config)) return null;
			return (String) ((java.util.Optional<?>) config.getClass().getMethod("getShaderPackName").invoke(config)).orElse(null);
		} catch (Exception e) {
			return null;
		}
	}

	/** null turns shaders off. */
	public static void apply(String name) {
		try {
			Object config = iris().getMethod("getIrisConfig").invoke(null);
			if (name != null) config.getClass().getMethod("setShaderPackName", String.class).invoke(config, name);
			config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, name != null);
			config.getClass().getMethod("save").invoke(config);
			iris().getMethod("reload").invoke(null);
		} catch (Exception e) {
			sliverclient.com.SilverClient.LOGGER.warn("Could not apply shader pack", e);
		}
	}
}
