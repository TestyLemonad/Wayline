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

	/**
	 * The deepest drop the walking search may take.
	 *
	 * <p>Without a safe way to fall (a working elytra or creative flight) the
	 * configured limit applies: a longer fall would hurt the player. With one,
	 * every fall is safe - the player simply jumps off and glides down - so the
	 * limit is lifted and any drop the snapshot can see becomes legal. The
	 * descent still costs distance in the search (see {@code PathFinder}), so
	 * walking stays preferred when it is roughly as short.
	 *
	 * <p>Drops onto water or a ladder are handled by {@code PathFinder} and are
	 * allowed deeper than this limit regardless of the profile.
	 */
	public static int maxFallDistance(MovementProfile profile, int configured) {
		return profile.elytra() ? Integer.MAX_VALUE : configured;
	}
}
