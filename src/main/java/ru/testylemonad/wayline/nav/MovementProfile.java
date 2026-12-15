package ru.testylemonad.wayline.nav;

/**
 * The abilities a route may use. Built from the player's actual state and the
 * mod settings every time a route is requested, so a player who takes off the
 * elytra or runs out of food immediately gets a route they can actually walk.
 *
 * @param elytra          the player may fall from any height safely: a working
 *                        (not broken) elytra in the chest, or creative flight.
 *                        Without it the configured fall limit applies (see
 *                        {@link TerrainRules#maxFallDistance})
 * @param canJump         the player may hop up single blocks
 * @param canClimb        ladders, vines, scaffolding may be used
 * @param canSwim         water may be crossed
 * @param allowDangerous  fire, magma, cactus and similar may be crossed at a high cost
 */
public record MovementProfile(boolean elytra, boolean canJump, boolean canClimb, boolean canSwim, boolean allowDangerous) {
	/** A profile that walks and jumps but cannot swim, climb or fly. */
	public static MovementProfile walking() {
		return new MovementProfile(false, true, false, false, false);
	}

	/** A profile with every ability enabled, used when nothing is known about the player yet. */
	public static MovementProfile unrestricted() {
		return new MovementProfile(true, true, true, true, false);
	}
}
