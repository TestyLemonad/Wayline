package ru.testylemonad.wayline.nav;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the route used when the player has an elytra and the target is far
 * away: climb to a safe cruise altitude over the highest terrain between the
 * two points, glide across, then drop onto the waypoint.
 *
 * <p>This costs a handful of thousand snapshot lookups, so it is computed on
 * the client thread right away instead of being sent to the planner thread;
 * it never asks the world for anything.
 */
public final class ElytraRouter {
	/** Height above the highest obstacle of the corridor. */
	private static final double CLEARANCE = 14.0D;
	/** How many columns of the corridor are inspected for obstacles. */
	private static final int SAMPLES = 96;

	private ElytraRouter() {
	}

	public static Route build(RegionSnapshot world, WaypointTarget target, String dimension, MovementProfile profile,
			int startX, int startY, int startZ, int goalX, int goalY, int goalZ) {
		double cruiseY = cruiseAltitude(world, profile, startX, startY, startZ, goalX, goalY, goalZ);
		List<RoutePoint> points = new ArrayList<>(4);
		points.add(new RoutePoint(startX + 0.5D, startY + 1.0D, startZ + 0.5D, RoutePoint.Kind.ELYTRA));

		if (cruiseY > startY + 3.0D) {
			points.add(new RoutePoint(startX + 0.5D, cruiseY, startZ + 0.5D, RoutePoint.Kind.ELYTRA));
		}

		points.add(new RoutePoint(goalX + 0.5D, cruiseY, goalZ + 0.5D, RoutePoint.Kind.ELYTRA));
		points.add(new RoutePoint(goalX + 0.5D, goalY + 0.2D, goalZ + 0.5D, RoutePoint.Kind.ELYTRA));
		return Route.ofPoints(points, target, Route.Mode.ELYTRA, false, dimension);
	}

	private static double cruiseAltitude(RegionSnapshot world, MovementProfile profile,
			int startX, int startY, int startZ, int goalX, int goalY, int goalZ) {
		int highest = Math.max(startY, goalY);

		for (int sample = 0; sample <= SAMPLES; sample++) {
			double t = sample / (double) SAMPLES;
			int x = (int) Math.round(startX + (goalX - startX) * t);
			int z = (int) Math.round(startZ + (goalZ - startZ) * t);

			if (!world.contains(x, world.minY(), z)) {
				continue;
			}

			for (int y = world.minY() + world.sizeY() - 1; y > highest; y--) {
				if (world.kindAt(x, y, z) == BlockKind.SOLID) {
					highest = y;
					break;
				}
			}
		}

		return Math.ceil(highest + CLEARANCE);
	}
}
