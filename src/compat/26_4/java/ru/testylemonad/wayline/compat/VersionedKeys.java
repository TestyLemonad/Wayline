package ru.testylemonad.wayline.compat;

import com.mojang.blaze3d.platform.InputConstants;

/** The input type Wayline's key bindings use in Minecraft 26.4. */
public final class VersionedKeys {
	/** Minecraft renamed this constant between game versions; the value is the same. */
	public static final InputConstants.Type KEYBOARD = InputConstants.Type.KEYBOARD;

	private VersionedKeys() {
	}
}
