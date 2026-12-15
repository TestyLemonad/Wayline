package ru.testylemonad.wayline.nav;

import java.util.ArrayList;
import java.util.List;

/**
 * Pulls the A* result straight: wherever a whole stretch of the route can be
 * walked in one line, the intermediate nodes are dropped. The result is the
 * handful of corners a player actually follows, which also draws much better
 * than the raw grid path.
 */
public final class PathSmoother {
	/** How many nodes ahead a straight line is tried. */
	private static final int LOOKAHEAD = 48;

	private PathSmoother() {
	}

	public static int[] smooth(RegionSnapshot world, MovementProfile profile, int[] nodes) {
		if (nodes.length <= 2) {
			return nodes;
		}

		List<Integer> kept = new ArrayList<>(nodes.length);
		int index = 0;

		while (index < nodes.length - 1) {
			int limit = Math.min(nodes.length - 1, index + LOOKAHEAD);
			int next = index + 1;

			for (int candidate = limit; candidate > index + 1; candidate--) {
				if (walkableLine(world, profile, nodes[index], nodes[candidate])) {
					next = candidate;
					break;
				}
			}

			kept.add(nodes[index]);
			index = next;
		}

		kept.add(nodes[nodes.length - 1]);

		int[] result = new int[kept.size()];

		for (int i = 0; i < result.length; i++) {
			result[i] = kept.get(i);
		}

		return result;
	}

	/** Whether the straight line between two nodes can be walked without a jump, a drop or a swim. */
	private static boolean walkableLine(RegionSnapshot world, MovementProfile profile, int from, int to) {
		int ax = world.xOf(from);
		int ay = world.yOf(from);
		int az = world.zOf(from);
		int bx = world.xOf(to);
		int by = world.yOf(to);
		int bz = world.zOf(to);

		if (Math.abs(ay - by) > 1) {
			return false;
		}

		double horizontal = Math.max(Math.abs(bx - ax), Math.abs(bz - az));

		if (horizontal < 1.0D) {
			return true;
		}

		int steps = (int) Math.ceil(horizontal * 2.0D);

		for (int step = 1; step < steps; step++) {
			double t = step / (double) steps;
			int x = (int) Math.round(ax + (bx - ax) * t);
			int y = (int) Math.round(ay + (by - ay) * t);
			int z = (int) Math.round(az + (bz - az) * t);

			if (!TerrainRules.canStand(world, profile, x, y, z)) {
				return false;
			}
		}

		return true;
	}
}
