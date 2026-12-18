package ru.testylemonad.wayline.xaero;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import ru.testylemonad.wayline.Wayline;
import ru.testylemonad.wayline.compat.VersionedWorld;
import ru.testylemonad.wayline.nav.WaypointTarget;

/**
 * Reads Xaero's Minimap waypoints straight from its data folder.
 *
 * <p>Xaero keeps one text file per waypoint set and dimension in
 * {@code .minecraft/xaero/minimap/<world>/dim%<dimension>/}, one waypoint per
 * line:
 *
 * <pre>waypoint:name:initials:x:y:z:color:disabled:type:set:rotate_on_tp:tp_yaw:visibility_type:destination</pre>
 *
 * <p>Reading the files (instead of poking at Xaero's live objects) means
 * Wayline works with every Xaero version that uses this layout, needs no
 * Xaero classes for the waypoint data at all, and still sees the player's own
 * edits the moment they are written.
 */
public final class XaeroWaypoints {
	public static final String MOD_ID = "xaerominimap";

	/** Xaero's sixteen waypoint colours, in the order its files number them. */
	private static final int[] COLORS = {
			0xFF000000, 0xFF0000AA, 0xFF00AA00, 0xFF00AAAA, 0xFFAA0000, 0xFFAA00AA, 0xFFFFAA00, 0xFFAAAAAA,
			0xFF555555, 0xFF5555FF, 0xFF55FF55, 0xFF55FFFF, 0xFFFF5555, 0xFFFF55FF, 0xFFFFFF55, 0xFFFFFFFF
	};

	/** Xaero's death waypoint type. */
	private static final int TYPE_DEATH = 1;
	private static final String DEATH_NAME = "gui.xaero_deathpoint";
	private static final String MULTIPLAYER = "Multiplayer_";

	private XaeroWaypoints() {
	}

	/** {@code .minecraft/xaero/minimap}. */
	public static Path root(Minecraft client) {
		return client.gameDirectory.toPath().resolve("xaero").resolve("minimap");
	}

	/**
	 * The folder name Xaero uses for a dimension: {@code dim%0} for the
	 * overworld, {@code dim%-1} for the nether, {@code dim%1} for the end and
	 * {@code dim%namespace$path} for everything else.
	 */
	public static String dimensionFolder(ResourceKey<Level> dimension) {
		if (dimension.equals(Level.OVERWORLD)) {
			return "dim%0";
		}

		if (dimension.equals(Level.NETHER)) {
			return "dim%-1";
		}

		if (dimension.equals(Level.END)) {
			return "dim%1";
		}

		VersionedWorld.DimensionId id = VersionedWorld.dimensionId(dimension);
		String path = id.path();

		if (path.startsWith("dimension/")) {
			path = path.substring("dimension/".length());
		}

		return "dim%" + id.namespace() + "$" + path;
	}

	/** Every waypoint of the current world and dimension, closest first. */
	public static List<WaypointTarget> load(Minecraft client) {
		ClientLevel level = client.level;
		Path root = root(client);

		if (level == null || !Files.isDirectory(root)) {
			return List.of();
		}

		String dimension = dimensionFolder(level.dimension());

		for (Path world : worldFolders(client, root)) {
			Path folder = world.resolve(dimension);

			if (!Files.isDirectory(folder)) {
				continue;
			}

			List<WaypointTarget> waypoints = read(folder, dimension);

			if (!waypoints.isEmpty()) {
				if (client.player != null) {
					double px = client.player.getX();
					double py = client.player.getY();
					double pz = client.player.getZ();
					waypoints.sort(Comparator.comparingDouble(waypoint -> waypoint.distanceTo(px, py, pz)));
				}

				return waypoints;
			}
		}

		return List.of();
	}

	/**
	 * The worlds Xaero may have data for, most likely first: the world folder we
	 * are in, then every other folder for the same kind of world (singleplayer
	 * save, or multiplayer server).
	 */
	private static List<Path> worldFolders(Minecraft client, Path root) {
		List<Path> candidates = new ArrayList<>();
		ServerData server = client.getCurrentServer();
		String prefix;

		if (server != null) {
			prefix = MULTIPLAYER;

			if (server.ip != null && !server.ip.isEmpty()) {
				Path exact = root.resolve(MULTIPLAYER + server.ip.replace(':', '_'));

				if (Files.isDirectory(exact)) {
					candidates.add(exact);
				}
			}
		} else {
			prefix = null;
		}

		try (Stream<Path> entries = Files.list(root)) {
			List<Path> others = entries
					.filter(Files::isDirectory)
					.filter(path -> !path.getFileName().toString().equalsIgnoreCase("backup"))
					.filter(path -> prefix == null
							? !path.getFileName().toString().startsWith(MULTIPLAYER)
							: path.getFileName().toString().startsWith(MULTIPLAYER))
					.sorted(Comparator.comparingLong(XaeroWaypoints::lastModified).reversed())
					.toList();
			candidates.addAll(others);
		} catch (IOException exception) {
			Wayline.LOGGER.warn("Could not list Xaero's waypoint folders in {}", root, exception);
		}

		return candidates;
	}

	private static long lastModified(Path path) {
		try (Stream<Path> walk = Files.walk(path, 3)) {
			return walk.filter(Files::isRegularFile)
					.mapToLong(file -> {
						try {
							return Files.getLastModifiedTime(file).toMillis();
						} catch (IOException exception) {
							return 0L;
						}
					})
					.max()
					.orElse(0L);
		} catch (IOException exception) {
			return 0L;
		}
	}

	private static List<WaypointTarget> read(Path dimensionFolder, String dimension) {
		List<WaypointTarget> waypoints = new ArrayList<>();

		try (Stream<Path> files = Files.list(dimensionFolder)) {
			for (Path file : files.filter(Files::isRegularFile)
					.filter(path -> path.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".txt"))
					.sorted()
					.toList()) {
				readFile(file, dimension, waypoints);
			}
		} catch (IOException exception) {
			Wayline.LOGGER.warn("Could not read Xaero's waypoints in {}", dimensionFolder, exception);
		}

		return waypoints;
	}

	private static void readFile(Path file, String dimension, List<WaypointTarget> into) {
		List<String> lines;

		try {
			lines = Files.readAllLines(file, StandardCharsets.UTF_8);
		} catch (IOException exception) {
			Wayline.LOGGER.warn("Could not read {}", file, exception);
			return;
		}

		for (String line : lines) {
			WaypointTarget waypoint = parse(line.trim(), dimension);

			if (waypoint != null) {
				into.add(waypoint);
			}
		}
	}

	/** One line of a waypoint file, or {@code null} when it is not a usable waypoint. */
	static WaypointTarget parse(String line, String dimension) {
		if (!line.startsWith("waypoint:")) {
			return null;
		}

		String[] parts = line.split(":", -1);

		if (parts.length < 9) {
			return null;
		}

		try {
			String name = parts[1].isEmpty() ? "Waypoint" : parts[1];
			int x = Integer.parseInt(parts[3].trim());
			String yText = parts[4].trim();
			int y = yText.equals("~") || yText.isEmpty() ? Integer.MIN_VALUE : Integer.parseInt(yText);
			int z = Integer.parseInt(parts[5].trim());
			int color = colorIndex(parts[6].trim());
			boolean hidden = Boolean.parseBoolean(parts[7].trim());
			int type = Integer.parseInt(parts[8].trim());
			boolean destination = parts.length > 13 && Boolean.parseBoolean(parts[13].trim());

			if (destination) {
				// Xaero's temporary destination is not a real waypoint.
				return null;
			}

			return new WaypointTarget(name, x, y, z, dimension, color, hidden, type == TYPE_DEATH || name.equals(DEATH_NAME));
		} catch (NumberFormatException exception) {
			return null;
		}
	}

	private static int colorIndex(String text) {
		try {
			int index = Integer.parseInt(text);
			return COLORS[Math.floorMod(index, COLORS.length)];
		} catch (NumberFormatException exception) {
			return COLORS[0];
		}
	}
}
