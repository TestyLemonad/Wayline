package ru.testylemonad.wayline.compat;

import net.minecraft.world.level.block.state.BlockState;

/** The block test Wayline's terrain rules use in Minecraft 26.1.2. */
public final class VersionedTerrain {
	private VersionedTerrain() {
	}

	/** Whether the block stops movement, and so is walked around rather than over. */
	public static boolean blocksMovement(BlockState state) {
		return state.blocksMotion();
	}
}
