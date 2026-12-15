package ru.testylemonad.wayline.nav;

/**
 * A sampled box of the world. One byte per block, packed so that a node index
 * doubles as a slot in every array the search needs.
 */
public final class RegionSnapshot {
	private final int minX;
	private final int minY;
	private final int minZ;
	private final int sizeX;
	private final int sizeY;
	private final int sizeZ;
	private final byte[] kinds;

	public RegionSnapshot(int minX, int minY, int minZ, int sizeX, int sizeY, int sizeZ) {
		if (sizeX <= 0 || sizeY <= 0 || sizeZ <= 0) {
			throw new IllegalArgumentException("empty snapshot");
		}

		this.minX = minX;
		this.minY = minY;
		this.minZ = minZ;
		this.sizeX = sizeX;
		this.sizeY = sizeY;
		this.sizeZ = sizeZ;
		this.kinds = new byte[sizeX * sizeY * sizeZ];
	}

	public int minX() {
		return minX;
	}

	public int minY() {
		return minY;
	}

	public int minZ() {
		return minZ;
	}

	public int sizeX() {
		return sizeX;
	}

	public int sizeY() {
		return sizeY;
	}

	public int sizeZ() {
		return sizeZ;
	}

	public int volume() {
		return kinds.length;
	}

	public boolean contains(int x, int y, int z) {
		return x >= minX && x < minX + sizeX
				&& y >= minY && y < minY + sizeY
				&& z >= minZ && z < minZ + sizeZ;
	}

	/** @return the slot of a block; {@code y} is the fastest changing component so columns are contiguous */
	public int index(int x, int y, int z) {
		return ((x - minX) * sizeZ + (z - minZ)) * sizeY + (y - minY);
	}

	public int xOf(int index) {
		return minX + index / (sizeY * sizeZ);
	}

	public int yOf(int index) {
		return minY + index % sizeY;
	}

	public int zOf(int index) {
		return minZ + (index / sizeY) % sizeZ;
	}

	public byte kind(int index) {
		return kinds[index];
	}

	public byte kindAt(int x, int y, int z) {
		if (!contains(x, y, z)) {
			return BlockKind.UNKNOWN;
		}

		return kinds[index(x, y, z)];
	}

	public void set(int index, byte kind) {
		kinds[index] = kind;
	}

	/** Clamp a world position into this box and return its index. */
	public int clampIndex(int x, int y, int z) {
		int cx = Math.max(minX, Math.min(minX + sizeX - 1, x));
		int cy = Math.max(minY, Math.min(minY + sizeY - 1, y));
		int cz = Math.max(minZ, Math.min(minZ + sizeZ - 1, z));
		return index(cx, cy, cz);
	}

	/** Whether every block of the box was sampled (that is: no unloaded chunk was hit). */
	public boolean isFullySampled() {
		for (byte kind : kinds) {
			if (kind == BlockKind.UNKNOWN) {
				return false;
			}
		}

		return true;
	}
}
