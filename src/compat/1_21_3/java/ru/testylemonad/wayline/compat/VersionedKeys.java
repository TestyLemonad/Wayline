package ru.testylemonad.wayline.compat;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;

/** The key binding registration Wayline uses in Minecraft 1.21.3. */
public final class VersionedKeys {

	private VersionedKeys() {
	}

	/** Builds a key binding with the default key and registers it with Fabric. */
	public static KeyMapping register(String name, int keyCode) {
		// Before 1.21.10 the controls screen grouped keys by a plain
		// translation key instead of a registered Category object.
		return KeyBindingHelper.registerKeyBinding(
				new KeyMapping(name, InputConstants.Type.KEYSYM, keyCode, "key.categories.wayline.main"));
	}
}
