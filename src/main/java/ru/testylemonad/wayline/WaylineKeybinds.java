package ru.testylemonad.wayline;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import ru.testylemonad.wayline.compat.VersionedKeys;
import ru.testylemonad.wayline.compat.VersionedMessages;
import ru.testylemonad.wayline.config.WaylineConfig;
import ru.testylemonad.wayline.nav.Navigation;

/** The five keys Wayline binds, and what they do. */
public final class WaylineKeybinds {
	private static KeyMapping navigate;
	private static KeyMapping nextWaypoint;
	private static KeyMapping cancel;
	private static KeyMapping toggleRoute;
	private static KeyMapping toggleInfo;
	private static KeyMapping reload;

	private WaylineKeybinds() {
	}

	public static void register() {
		// The category, the KeyMapping constructor and Fabric's registration
		// helper all differ per game version; only the translation key and the
		// default key are shared.
		navigate = VersionedKeys.register("key.wayline.navigate", InputConstants.KEY_O);
		nextWaypoint = VersionedKeys.register("key.wayline.next_waypoint", InputConstants.KEY_P);
		cancel = VersionedKeys.register("key.wayline.cancel", InputConstants.KEY_L);
		toggleRoute = VersionedKeys.register("key.wayline.toggle_route", InputConstants.KEY_K);
		toggleInfo = VersionedKeys.register("key.wayline.toggle_info", InputConstants.KEY_J);
		reload = VersionedKeys.register("key.wayline.reload", InputConstants.KEY_R);
	}

	public static void handle(Minecraft client) {
		if (client.player == null) {
			return;
		}

		Navigation navigation = Navigation.get();
		WaylineConfig config = WaylineConfig.get();

		while (navigate.consumeClick()) {
			navigation.toggle(client);
		}

		while (nextWaypoint.consumeClick()) {
			navigation.cycleWaypoint(client);
		}

		while (cancel.consumeClick()) {
			navigation.cancel(client);
		}

		while (toggleRoute.consumeClick()) {
			config.render3DRoute = !config.render3DRoute;
			WaylineConfig.save();
			Navigation.message(client, config.render3DRoute
					? "wayline.message.route_enabled"
					: "wayline.message.route_disabled");
		}

		while (toggleInfo.consumeClick()) {
			config.showActionBar = !config.showActionBar;
			WaylineConfig.save();
			Navigation.message(client, config.showActionBar
					? "wayline.message.info_enabled"
					: "wayline.message.info_disabled");
		}

		while (reload.consumeClick()) {
			int count = navigation.reload(client);
			VersionedMessages.system(client.player, Component.translatable("wayline.message.reloaded", count));
		}
	}
}
