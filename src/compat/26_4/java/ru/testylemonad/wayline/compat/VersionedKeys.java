package ru.testylemonad.wayline.compat;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

import ru.testylemonad.wayline.Wayline;

/** The key binding registration Wayline uses in Minecraft 26.4. */
public final class VersionedKeys {
	/** Wayline's category in the controls screen, registered once per game run. */
	private static final KeyMapping.Category CATEGORY =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Wayline.MOD_ID, "main"));

	private VersionedKeys() {
	}

	/** Builds a key binding with the default key and registers it with Fabric. */
	public static KeyMapping register(String name, int keyCode) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.Type.KEYBOARD, keyCode, CATEGORY));
	}
}
