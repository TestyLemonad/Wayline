package ru.testylemonad.wayline.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import net.fabricmc.loader.api.FabricLoader;

import ru.testylemonad.wayline.Wayline;

/**
 * The on-disk settings of Wayline.
 *
 * <p>Everything the route planner and the renderers look at lives here, so a
 * player can tune the mod without a settings screen: the file is
 * {@code config/wayline.json} and is rewritten with defaults the first time the
 * mod runs. Values are read once on start-up (and on the reload key), which
 * keeps the hot paths of the planner free of lookups.
 */
public final class WaylineConfig {
	private static final Gson GSON = new GsonBuilder()
			.setPrettyPrinting()
			.disableHtmlEscaping()
			.create();

	private static WaylineConfig instance = new WaylineConfig();

	// --- general -----------------------------------------------------------

	/** Master switch. When off, Wayline does not plan or draw anything. */
	public boolean enabled = true;

	/** Draw the planned route as a 3D ribbon in the world. */
	public boolean render3DRoute = true;

	/** Show the route on Xaero's minimap and world map (when Xaero is installed). */
	public boolean showOnXaeroMaps = true;

	/** Show a one line route summary in the action bar while navigating. */
	public boolean showActionBar = true;

	/** How often the action bar summary is refreshed, in client ticks. */
	public int actionBarIntervalTicks = 20;

	// --- player abilities --------------------------------------------------

	/** Allow routes that use elytra flight for long distances. */
	public boolean useElytra = true;

	/** Minimum straight line distance (in blocks) before elytra flight is preferred. */
	public double elytraMinDistance = 96.0D;

	/** Allow routes that climb ladders, vines and other climbable blocks. */
	public boolean allowLadders = true;

	/** Allow routes that swim through water. */
	public boolean allowWater = true;

	/** Allow one block hops and jumps up ledges. */
	public boolean allowJumping = true;

	/** Allow walking through fire, magma, cactus and other damaging blocks (they become expensive). */
	public boolean allowDangerousBlocks = false;

	/** Deepest drop the route may take without an elytra, in blocks. */
	public int maxFallDistance = 4;

	// --- search ------------------------------------------------------------

	/** Horizontal radius around the player that is snapshotted for the search, in blocks. */
	public int snapshotRadius = 64;

	/** Hard cap on the number of blocks sampled for one search (memory and time). */
	public int maxSnapshotBlocks = 1_200_000;

	/** How many blocks are copied from the world per client tick while snapping. */
	public int sampleBudgetPerTick = 24_000;

	/** Maximum number of A* nodes expanded per search. */
	public int maxSearchNodes = 300_000;

	/** Maximum wall clock time of one A* search, in milliseconds. */
	public int maxSearchMillis = 2_000;

	/** Re-plan when the player drifts further than this from the route, in blocks. */
	public double replanDeviation = 8.0D;

	/** Minimum number of ticks between two automatic re-plans. */
	public int replanCooldownTicks = 40;

	// --- speeds (blocks per second) ---------------------------------------

	public double walkSpeed = 4.3D;
	public double sprintSpeed = 5.6D;
	public double swimSpeed = 2.2D;
	public double climbSpeed = 2.0D;
	public double elytraSpeed = 25.0D;

	// --- rendering ---------------------------------------------------------

	/** Thickness of the route ribbon in the world, in blocks. */
	public double routeWidth = 0.09D;

	/** Distance between the small marker cubes along the route, in blocks. */
	public double markerSpacing = 12.0D;

	/** Height of the beam marking the destination, in blocks. */
	public double goalBeamHeight = 6.0D;

	/** How far (in blocks) route points may be from the camera before they are skipped. */
	public double renderDistance = 256.0D;

	// --- persistence -------------------------------------------------------

	public static WaylineConfig get() {
		return instance;
	}

	public static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("wayline.json");
	}

	/** Read the config from disk, falling back to defaults when it is missing or broken. */
	public static void load() {
		Path file = file();

		if (!Files.isRegularFile(file)) {
			instance = new WaylineConfig();
			save();
			return;
		}

		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			WaylineConfig loaded = GSON.fromJson(reader, WaylineConfig.class);
			instance = loaded != null ? loaded.sanitised() : new WaylineConfig();
		} catch (IOException | JsonParseException exception) {
			Wayline.LOGGER.warn("Could not read {}, using the default settings", file, exception);
			instance = new WaylineConfig();
		}
	}

	public static void save() {
		Path file = file();

		try {
			Files.createDirectories(file.getParent());

			try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException exception) {
			Wayline.LOGGER.warn("Could not write {}", file, exception);
		}
	}

	/** Clamp the values a hand edited file can push out of range. */
	private WaylineConfig sanitised() {
		snapshotRadius = clamp(snapshotRadius, 16, 192);
		maxSnapshotBlocks = clamp(maxSnapshotBlocks, 50_000, 8_000_000);
		sampleBudgetPerTick = clamp(sampleBudgetPerTick, 1_000, 200_000);
		maxSearchNodes = clamp(maxSearchNodes, 1_000, 4_000_000);
		maxSearchMillis = clamp(maxSearchMillis, 50, 20_000);
		maxFallDistance = clamp(maxFallDistance, 0, 32);
		actionBarIntervalTicks = clamp(actionBarIntervalTicks, 5, 200);
		replanCooldownTicks = clamp(replanCooldownTicks, 5, 400);
		routeWidth = clamp(routeWidth, 0.01D, 1.0D);
		markerSpacing = clamp(markerSpacing, 2.0D, 128.0D);
		goalBeamHeight = clamp(goalBeamHeight, 0.0D, 64.0D);
		renderDistance = clamp(renderDistance, 32.0D, 1_024.0D);
		walkSpeed = clamp(walkSpeed, 0.5D, 20.0D);
		sprintSpeed = clamp(sprintSpeed, 0.5D, 20.0D);
		swimSpeed = clamp(swimSpeed, 0.2D, 10.0D);
		climbSpeed = clamp(climbSpeed, 0.2D, 10.0D);
		elytraSpeed = clamp(elytraSpeed, 5.0D, 120.0D);
		return this;
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	private static double clamp(double value, double min, double max) {
		return Math.max(min, Math.min(max, value));
	}
}
