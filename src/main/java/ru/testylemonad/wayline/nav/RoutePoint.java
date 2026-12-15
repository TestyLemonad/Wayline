package ru.testylemonad.wayline.nav;

/** One point of a planned route, in world coordinates (feet height). */
public record RoutePoint(double x, double y, double z, Kind kind) {
	public enum Kind {
		WALK,
		SWIM,
		CLIMB,
		ELYTRA
	}

	/** The block this point sits in. */
	public int blockX() {
		return (int) Math.floor(x);
	}

	public int blockY() {
		return (int) Math.floor(y);
	}

	public int blockZ() {
		return (int) Math.floor(z);
	}

	public double distanceTo(RoutePoint other) {
		double dx = other.x - x;
		double dy = other.y - y;
		double dz = other.z - z;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}
}
