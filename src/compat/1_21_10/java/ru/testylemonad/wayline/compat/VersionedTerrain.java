package ru.testylemonad.wayline.compat;

import net.minecraft.world.level.block.state.BlockState;

/** Version-specific terrain queries for Minecraft 1.21.10. */
public final class VersionedTerrain {
	private VersionedTerrain() {
	}

	/** Whether an entity would collide with this block. */
	public static boolean blocksMovement(BlockState state) {
		return state.blocksMotion();
	}
}
