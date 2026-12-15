package ru.testylemonad.wayline;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import ru.testylemonad.wayline.compat.VersionedKeys;
import ru.testylemonad.wayline.config.WaylineConfig;
import ru.testylemonad.wayline.nav.Navigation;

/** The five keys Wayline binds, and what they do. */
public final class WaylineKeybinds {
	private static final KeyMapping.Category CATEGORY =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Wayline.MOD_ID, "main"));

	private static KeyMapping navigate;
	private static KeyMapping nextWaypoint;
	private static KeyMapping cancel;
	private static KeyMapping toggleRoute;
	private static KeyMapping toggleInfo;
	private static KeyMapping reload;

	private WaylineKeybinds() {
	}

	public static void register() {
		navigate = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.wayline.navigate", VersionedKeys.KEYBOARD, InputConstants.KEY_O, CATEGORY));
		nextWaypoint = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.wayline.next_waypoint", VersionedKeys.KEYBOARD, InputConstants.KEY_P, CATEGORY));
		cancel = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.wayline.cancel", VersionedKeys.KEYBOARD, InputConstants.KEY_L, CATEGORY));
		toggleRoute = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.wayline.toggle_route", VersionedKeys.KEYBOARD, InputConstants.KEY_K, CATEGORY));
		toggleInfo = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.wayline.toggle_info", VersionedKeys.KEYBOARD, InputConstants.KEY_J, CATEGORY));
		reload = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.wayline.reload", VersionedKeys.KEYBOARD, InputConstants.KEY_R, CATEGORY));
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
			client.player.sendSystemMessage(Component.translatable("wayline.message.reloaded", count));
		}
	}
}
