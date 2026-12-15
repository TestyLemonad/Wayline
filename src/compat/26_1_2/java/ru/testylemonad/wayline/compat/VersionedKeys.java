package ru.testylemonad.wayline.compat;

import com.mojang.blaze3d.platform.InputConstants;

/** The input type Wayline's key bindings use in Minecraft 26.1.2. */
public final class VersionedKeys {
	/** Minecraft renamed this constant between game versions; the value is the same. */
	public static final InputConstants.Type KEYBOARD = InputConstants.Type.KEYSYM;

	private VersionedKeys() {
	}
}
