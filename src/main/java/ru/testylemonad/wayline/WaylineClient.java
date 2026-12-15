package ru.testylemonad.wayline;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import ru.testylemonad.wayline.config.WaylineConfig;
import ru.testylemonad.wayline.nav.Navigation;
import ru.testylemonad.wayline.render.RouteRenderer;
import ru.testylemonad.wayline.xaero.XaeroMapOverlay;
import ru.testylemonad.wayline.xaero.XaeroWaypoints;

/**
 * Client entry point of Wayline.
 *
 * <p>Initialisation only wires the mod up: settings, the key bindings, the world
 * render hook and the client tick. No world data is touched here, so the mod
 * starts fast and stays out of the way of Sodium, Lithium and other
 * optimisation mods; the one mixin Wayline has (the "Build route" entry of
 * Xaero's World Map waypoint menu, see {@code wayline.mixins.json}) reaches
 * into Xaero only, never into vanilla classes.
 */
public final class WaylineClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		WaylineConfig.load();
		WaylineKeybinds.register();
		RouteRenderer.register();
		ClientTickEvents.END_CLIENT_TICK.register(WaylineClient::onEndTick);

		String version = FabricLoader.getInstance()
				.getModContainer(Wayline.MOD_ID)
				.map(container -> container.getMetadata().getVersion().getFriendlyString())
				.orElse("development");

		Wayline.LOGGER.info("Wayline {} ready, Xaero's Minimap {}",
				version,
				FabricLoader.getInstance().isModLoaded(XaeroWaypoints.MOD_ID) ? "found" : "not installed");
	}

	private static void onEndTick(Minecraft client) {
		WaylineKeybinds.handle(client);
		Navigation.get().tick(client);

		// Only touch Xaero's classes when the mod is really there: referencing the
		// overlay otherwise would be a NoClassDefFoundError.
		if (FabricLoader.getInstance().isModLoaded(XaeroWaypoints.MOD_ID)) {
			XaeroMapOverlay.tick();
		}
	}
}
