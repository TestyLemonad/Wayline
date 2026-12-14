package ru.testylemonad.wayline.xaero;

import java.util.function.Supplier;

import net.fabricmc.loader.api.FabricLoader;

import ru.testylemonad.wayline.Wayline;

/**
 * Hooks Wayline's route into Xaero's Minimap and Xaero's World Map.
 *
 * <p>Xaero documents its Maven for compiling against, but its element handlers
 * are reached through the mod's runtime objects, so the two attachments are done
 * reflectively: one renderer is added to the minimap's over-map handler and, via
 * Xaero's own wrapper, to the world map's element handler. Every step is
 * guarded, so a future Xaero version can only cost the map overlay - never the
 * game.
 */
public final class XaeroMapOverlay {
	private static final String MINIMAP_MOD = "xaerominimap";
	private static final String WORLD_MAP_MOD = "xaeroworldmap";
	private static final long RETRY_MILLIS = 3_000L;

	private static final boolean MINIMAP_LOADED = FabricLoader.getInstance().isModLoaded(MINIMAP_MOD);
	private static final boolean WORLD_MAP_LOADED = FabricLoader.getInstance().isModLoaded(WORLD_MAP_MOD);

	private static Object renderer;
	private static Object minimapHandler;
	private static Object worldMapHandler;
	private static long nextAttempt;
	private static boolean minimapFailed;
	private static boolean worldMapFailed;

	private XaeroMapOverlay() {
	}

	public static boolean isMinimapLoaded() {
		return MINIMAP_LOADED;
	}

	public static boolean isWorldMapLoaded() {
		return WORLD_MAP_LOADED;
	}

	/** Try to attach the overlay to whichever Xaero maps are installed. Cheap to call every tick. */
	public static void tick() {
		if (!MINIMAP_LOADED) {
			return;
		}

		long now = System.currentTimeMillis();

		if (now < nextAttempt) {
			return;
		}

		nextAttempt = now + RETRY_MILLIS;
		boolean attached = attachMinimap();

		if (WORLD_MAP_LOADED) {
			attached |= attachWorldMap();
		}

		if (attached) {
			nextAttempt = now + 60_000L;
		}
	}

	private static Object renderer() {
		if (renderer == null) {
			renderer = new WaylineMinimapRenderer();
		}

		return renderer;
	}

	private static boolean attachMinimap() {
		if (minimapFailed) {
			return false;
		}

		try {
			Class<?> hudModClass = Class.forName("xaero.common.HudMod");
			Object hudMod = hudModClass.getField("INSTANCE").get(null);

			if (hudMod == null) {
				return false;
			}

			Object minimap = hudModClass.getMethod("getMinimap").invoke(hudMod);

			if (minimap == null) {
				return false;
			}

			Object handler = minimap.getClass().getMethod("getOverMapRendererHandler").invoke(minimap);

			if (handler == null) {
				return false;
			}

			if (handler == minimapHandler) {
				return true;
			}

			Class<?> rendererClass = Class.forName("xaero.hud.minimap.element.render.MinimapElementRenderer");
			handler.getClass().getMethod("add", rendererClass).invoke(handler, renderer());
			minimapHandler = handler;
			Wayline.LOGGER.info("Wayline's route is now drawn on Xaero's Minimap");
			return true;
		} catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
			minimapFailed = true;
			Wayline.LOGGER.warn("Could not attach the route overlay to Xaero's Minimap; "
					+ "the 3D route and the action bar hint keep working", exception);
			return false;
		}
	}

	private static boolean attachWorldMap() {
		if (worldMapFailed || renderer == null) {
			return false;
		}

		try {
			Class<?> worldMapClass = Class.forName("xaero.map.WorldMap");
			Object handler = worldMapClass.getField("mapElementRenderHandler").get(null);

			if (handler == null) {
				return false;
			}

			if (handler == worldMapHandler) {
				return true;
			}

			Class<?> minimapRendererClass = Class.forName("xaero.hud.minimap.element.render.MinimapElementRenderer");
			Class<?> builderClass = Class.forName("xaero.map.mods.minimap.element.MinimapElementRendererWrapper$Builder");
			Object builder = builderClass.getMethod("begin", minimapRendererClass).invoke(null, renderer());
			Class<?> hudModClass = Class.forName("xaero.common.HudMod");
			Object hudMod = hudModClass.getField("INSTANCE").get(null);

			if (hudMod == null) {
				return false;
			}

			builder = builderClass.getMethod("setModMain", Class.forName("xaero.common.IXaeroMinimap"))
					.invoke(builder, hudMod);
			Supplier<Boolean> enabled = () -> WaylineConfigHolder.isShownOnMaps();
			builder = builderClass.getMethod("setShouldRenderSupplier", Supplier.class).invoke(builder, enabled);
			builder = builderClass.getMethod("setOrder", int.class).invoke(builder, 90);
			Object wrapper = builderClass.getMethod("build").invoke(builder);
			handler.getClass().getMethod("add", Class.forName("xaero.map.element.render.ElementRenderer"))
					.invoke(handler, wrapper);
			worldMapHandler = handler;
			Wayline.LOGGER.info("Wayline's route is now drawn on Xaero's World Map");
			return true;
		} catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
			worldMapFailed = true;
			Wayline.LOGGER.warn("Could not attach the route overlay to Xaero's World Map", exception);
			return false;
		}
	}

	/** Keeps the Guava-free supplier above readable. */
	private static final class WaylineConfigHolder {
		private static boolean isShownOnMaps() {
			return ru.testylemonad.wayline.config.WaylineConfig.get().showOnXaeroMaps;
		}
	}
}
