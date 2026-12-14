package ru.testylemonad.wayline.nav;

/** The rules that decide whether a block can be occupied and whether a position can be stood on. */
public final class TerrainRules {
	private TerrainRules() {
	}

	public static boolean passable(byte kind, MovementProfile profile) {
		return BlockKind.isPassable(kind, profile);
	}

	/**
	 * A position the player's feet can occupy: the feet and head blocks are
	 * passable and there is something to stand on (or the feet are in water or
	 * in a climbable block).
	 */
	public static boolean canStand(RegionSnapshot world, MovementProfile profile, int x, int y, int z) {
		byte feet = world.kindAt(x, y, z);
		byte head = world.kindAt(x, y + 1, z);

		if (!BlockKind.isPassable(feet, profile) || !BlockKind.isPassable(head, profile)) {
			return false;
		}

		byte below = world.kindAt(x, y - 1, z);
		return below == BlockKind.SOLID
				|| below == BlockKind.CLIMBABLE
				|| feet == BlockKind.WATER
				|| feet == BlockKind.CLIMBABLE;
	}
}
