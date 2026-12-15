package ru.testylemonad.wayline.nav;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import ru.testylemonad.wayline.config.WaylineConfig;

/**
 * A finished route: the points to follow, the distances to each of them and
 * everything needed to describe it in the action bar.
 */
public final class Route {
	public enum Mode {
		WALK,
		ELYTRA
	}

	private final List<RoutePoint> points;
	private final double[] cumulative;
	private final WaypointTarget target;
	private final Mode mode;
	private final boolean partial;
	private final String dimension;
	private final long createdAt;

	private Route(List<RoutePoint> points, WaypointTarget target, Mode mode, boolean partial, String dimension) {
		if (points.size() < 2) {
			throw new IllegalArgumentException("a route needs at least two points");
		}

		this.points = Collections.unmodifiableList(new ArrayList<>(points));
		this.target = target;
		this.mode = mode;
		this.partial = partial;
		this.dimension = dimension;
		this.createdAt = System.currentTimeMillis();
		this.cumulative = new double[this.points.size()];

		double travelled = 0.0D;

		for (int i = 1; i < this.points.size(); i++) {
			travelled += this.points.get(i - 1).distanceTo(this.points.get(i));
			cumulative[i] = travelled;
		}
	}

	/**
	 * Build a walking route out of the raw A* nodes.
	 *
	 * <p>Two details keep the ribbon out of the terrain: the first point is the
	 * player's real position (so the line starts at the feet, not at a block
	 * centre the player has already stepped out of), and every step up onto a
	 * block gains an intermediate point at the top of the column the player
	 * stands in. The ribbon therefore rises first and then crosses the top of
	 * the step instead of running into its front face.
	 *
	 * @param playerX the player's exact feet position, used for the first point
	 * @param playerY the player's exact feet position, used for the first point
	 * @param playerZ the player's exact feet position, used for the first point
	 */
	public static Route fromNodes(RegionSnapshot world, int[] nodes, double playerX, double playerY, double playerZ,
			WaypointTarget target, String dimension, boolean partial) {
		if (nodes.length < 2) {
			return null;
		}

		List<RoutePoint> points = new ArrayList<>(nodes.length + 1);

		for (int i = 0; i < nodes.length; i++) {
			int node = nodes[i];
			int x = world.xOf(node);
			int y = world.yOf(node);
			int z = world.zOf(node);

			if (i > 0) {
				int previous = nodes[i - 1];
				int previousX = world.xOf(previous);
				int previousZ = world.zOf(previous);

				// A hop up: rise in the column the route comes from, then cross
				// the top of the step. Same-column moves are ladder climbs and
				// need no helper point.
				if (y == world.yOf(previous) + 1 && (x != previousX || z != previousZ)) {
					points.add(new RoutePoint(previousX + 0.5D, y, previousZ + 0.5D, kindOf(world, previous)));
				}
			}

			RoutePoint.Kind pointKind = kindOf(world, node);

			if (i == 0
					&& (int) Math.floor(playerX) == x
					&& (int) Math.floor(playerY) == y
					&& (int) Math.floor(playerZ) == z) {
				points.add(new RoutePoint(playerX, playerY, playerZ, pointKind));
			} else {
				points.add(new RoutePoint(x + 0.5D, y, z + 0.5D, pointKind));
			}
		}

		return new Route(points, target, Mode.WALK, partial, dimension);
	}

	private static RoutePoint.Kind kindOf(RegionSnapshot world, int node) {
		return switch (world.kind(node)) {
			case BlockKind.WATER -> RoutePoint.Kind.SWIM;
			case BlockKind.CLIMBABLE -> RoutePoint.Kind.CLIMB;
			default -> RoutePoint.Kind.WALK;
		};
	}

	/** Build a route from points that were computed directly, such as an elytra glide. */
	public static Route ofPoints(List<RoutePoint> points, WaypointTarget target, Mode mode, boolean partial, String dimension) {
		if (points.size() < 2) {
			return null;
		}

		return new Route(points, target, mode, partial, dimension);
	}

	public List<RoutePoint> points() {
		return points;
	}

	public RoutePoint point(int index) {
		return points.get(index);
	}

	public int size() {
		return points.size();
	}

	public WaypointTarget target() {
		return target;
	}

	public Mode mode() {
		return mode;
	}

	public boolean partial() {
		return partial;
	}

	public String dimension() {
		return dimension;
	}

	public long createdAt() {
		return createdAt;
	}

	/** Total length of the route in blocks. */
	public double length() {
		return cumulative[cumulative.length - 1];
	}

	/** Distance along the route at which the given point sits. */
	public double distanceAt(int index) {
		return cumulative[Math.max(0, Math.min(cumulative.length - 1, index))];
	}

	/** Estimated travel time in seconds, using the configured speeds. */
	public double estimatedSeconds(WaylineConfig config) {
		double seconds = 0.0D;

		for (int i = 1; i < points.size(); i++) {
			double segment = points.get(i - 1).distanceTo(points.get(i));
			double speed = speedOf(points.get(i).kind(), config);

			if (speed <= 0.0D) {
				speed = config.walkSpeed;
			}

			seconds += segment / speed;
		}

		return seconds;
	}

	private static double speedOf(RoutePoint.Kind kind, WaylineConfig config) {
		return switch (kind) {
			case SWIM -> config.swimSpeed;
			case CLIMB -> config.climbSpeed;
			case ELYTRA -> config.elytraSpeed;
			default -> config.walkSpeed;
		};
	}

	/**
	 * The point of the route closest to the given position. A hint is used to
	 * look only around the last known progress, which keeps this cheap enough to
	 * call every tick.
	 */
	public int nearestIndex(double x, double y, double z, int hint) {
		int from = hint < 0 ? 0 : Math.max(0, hint - 12);
		int to = hint < 0 ? points.size() - 1 : Math.min(points.size() - 1, hint + 96);
		int best = Math.max(0, Math.min(points.size() - 1, hint));
		double bestDistance = Double.MAX_VALUE;

		for (int i = from; i <= to; i++) {
			RoutePoint point = points.get(i);
			double dx = point.x() - x;
			double dy = point.y() - y;
			double dz = point.z() - z;
			double distance = dx * dx + dy * dy + dz * dz;

			if (distance < bestDistance) {
				bestDistance = distance;
				best = i;
			}
		}

		return best;
	}

	/** Remaining distance from a position to the end of the route. */
	public double remaining(double x, double y, double z, int index) {
		RoutePoint point = points.get(index);
		double dx = point.x() - x;
		double dy = point.y() - y;
		double dz = point.z() - z;
		double offRoute = Math.sqrt(dx * dx + dy * dy + dz * dz);
		return offRoute + (length() - cumulative[index]);
	}

	/** How far the position is from the route itself, in blocks. */
	public double distanceFrom(double x, double y, double z, int index) {
		RoutePoint point = points.get(index);
		double dx = point.x() - x;
		double dy = point.y() - y;
		double dz = point.z() - z;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	/** {@code m:ss} for a duration in seconds. */
	public static String formatDuration(double seconds) {
		long total = Math.max(0L, Math.round(seconds));
		long minutes = total / 60L;
		long rest = total % 60L;
		return String.format("%d:%02d", minutes, rest);
	}
}
