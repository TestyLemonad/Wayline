package ru.testylemonad.wayline.compat;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;

import ru.testylemonad.wayline.Wayline;

/** The key binding registration Wayline uses in Minecraft 1.21.10. */
public final class VersionedKeys {
	/** Wayline's category in the controls screen, registered once per game run. */
	private static final KeyMapping.Category CATEGORY =
			KeyMapping.Category.register(ResourceLocation.fromNamespaceAndPath(Wayline.MOD_ID, "main"));

	private VersionedKeys() {
	}

	/** Builds a key binding with the default key and registers it with Fabric. */
	public static KeyMapping register(String name, int keyCode) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping(name, InputConstants.Type.KEYSYM, keyCode, CATEGORY));
	}
}
