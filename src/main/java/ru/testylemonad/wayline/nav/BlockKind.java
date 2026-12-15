package ru.testylemonad.wayline.nav;

/**
 * What a single block looks like to the route planner.
 *
 * <p>The world is sampled once, incrementally, on the client thread; from then
 * on the search only ever looks at these constants. That is what makes it safe
 * to run A* on a worker thread: it never touches the game world.
 */
public final class BlockKind {
	/** Not sampled yet, outside the snapshot or in an unloaded chunk. */
	public static final byte UNKNOWN = 0;
	/** Air, plants, torches, signs: walking through is free. */
	public static final byte AIR = 1;
	/** Full collision block: can be walked on, cannot be walked through. */
	public static final byte SOLID = 2;
	/** Water or another swimmable fluid. */
	public static final byte WATER = 3;
	/** Lava: deadly and never part of a plan. */
	public static final byte LAVA = 4;
	/** Fire, magma, cactus, powder snow, berry bushes, campfires. */
	public static final byte DANGER = 5;
	/** Ladders, vines, scaffolding and anything else in the climbable tag. */
	public static final byte CLIMBABLE = 6;
	/** Any other non-solid, non-fluid block. */
	public static final byte PASSABLE = 7;

	private BlockKind() {
	}

	public static boolean isPassable(byte kind, MovementProfile profile) {
		return switch (kind) {
			case AIR, PASSABLE -> true;
			case WATER -> profile.canSwim();
			case CLIMBABLE -> profile.canClimb();
			default -> false;
		};
	}

	/** Cost multiplier of standing in a block of this kind. */
	public static float walkCost(byte kind, MovementProfile profile) {
		return switch (kind) {
			case WATER -> 2.2F;
			case CLIMBABLE -> 1.4F;
			case DANGER -> profile.allowDangerous() ? 25.0F : Float.POSITIVE_INFINITY;
			default -> 1.0F;
		};
	}

	public static String name(byte kind) {
		return switch (kind) {
			case AIR -> "air";
			case SOLID -> "solid";
			case WATER -> "water";
			case LAVA -> "lava";
			case DANGER -> "danger";
			case CLIMBABLE -> "climbable";
			case PASSABLE -> "passable";
			default -> "unknown";
		};
	}
}
