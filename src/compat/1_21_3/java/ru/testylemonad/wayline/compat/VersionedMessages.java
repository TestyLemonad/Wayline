package ru.testylemonad.wayline.compat;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** Player messages whose names differ between game versions. */
public final class VersionedMessages {
	private VersionedMessages() {
	}

	/** Shows a line above the hotbar. */
	public static void overlay(LocalPlayer player, Component message) {
		player.displayClientMessage(message, true);
	}

	/** Puts a line in the chat. */
	public static void system(LocalPlayer player, Component message) {
		player.displayClientMessage(message, false);
	}
}
