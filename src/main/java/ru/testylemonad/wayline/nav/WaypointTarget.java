package ru.testylemonad.wayline.nav;

/**
 * One waypoint of Xaero's Minimap, as far as Wayline cares about it.
 *
 * @param name      the displayed name (a translation key for Xaero's own waypoints)
 * @param x         block x
 * @param y         block y, or {@code Integer.MIN_VALUE} when Xaero stores no height
 * @param z         block z
 * @param dimension the Xaero dimension folder the waypoint was read from
 * @param color     ARGB colour as stored by Xaero (its sixteen waypoint colours)
 * @param hidden    the waypoint is disabled in Xaero's list
 * @param death     the waypoint was created by a death
 */
public record WaypointTarget(String name, int x, int y, int z, String dimension, int color, boolean hidden, boolean death) {
	public double distanceTo(double px, double py, double pz) {
		double dy = y == Integer.MIN_VALUE ? 0.0D : py - y;
		double dx = px - x;
		double dz = pz - z;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	public boolean hasHeight() {
		return y != Integer.MIN_VALUE;
	}
}
