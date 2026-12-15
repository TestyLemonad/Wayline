package ru.testylemonad.wayline.nav;

/**
 * A* over a {@link RegionSnapshot}.
 *
 * <p>The search is index based: every node is a slot of the snapshot, so the
 * open list, the costs and the parent pointers are plain arrays and no boxing
 * happens anywhere. It is completely independent of Minecraft and therefore
 * runs happily on a worker thread.
 *
 * <p>The movement model is what makes the routes usable in practice:
 * <ul>
 *     <li>eight horizontal directions, never cutting a corner;</li>
 *     <li>one block hops when jumping is allowed (extra cost, so stairs are
 *     preferred over hopping);</li>
 *     <li>drops up to the configured fall distance - or from any height at
 *     all when the player wears an elytra or flies - always with a small
 *     cost per block fallen, so a glide off a cliff is legal but not free;
 *     past that limit only water or a ladder may break a fall, and climbing
 *     down costs less than jumping;</li>
 *     <li>ladders, vines and scaffolding when the player can climb;</li>
 *     <li>swimming through water when the player can swim, at a higher
 *     cost;</li>
 *     <li>lava, fire, cactus, magma, powder snow and berry bushes are either
 *     avoided or very expensive.</li>
 * </ul>
 */
public final class PathFinder {
	private static final float INFINITY = Float.POSITIVE_INFINITY;
	private static final float SQRT2 = 1.4142135F;
	private static final byte NEW = 0;
	private static final byte OPEN = 1;
	private static final byte CLOSED = 2;

	private PathFinder() {
	}

	public record Params(int maxFallDistance, int maxNodes, long maxMillis) {
		public static Params of(int maxFallDistance, int maxNodes, int maxMillis) {
			return new Params(maxFallDistance, maxNodes, maxMillis);
		}
	}

	/**
	 * @param nodes        the block indices of the route, start first
	 * @param reached      the goal was reached
	 * @param partial      the goal was not reached; {@code nodes} ends at the best position found
	 * @param length       straight line length of the route in blocks
	 * @param expanded     how many nodes were expanded
	 * @param millis       wall clock time of the search
	 * @param visitedGoal  which goal index was used (the clamped one when the target is outside the snapshot)
	 */
	public record Result(int[] nodes, boolean reached, boolean partial, double length, int expanded, long millis) {
	}

	public static Result find(RegionSnapshot world, MovementProfile profile, Params params,
			int startX, int startY, int startZ, int goalX, int goalY, int goalZ) {
		long started = System.nanoTime();
		int start = resolveStart(world, profile, startX, startY, startZ);
		int goal = world.clampIndex(goalX, goalY, goalZ);
		int goalBlockX = world.xOf(goal);
		int goalBlockY = world.yOf(goal);
		int goalBlockZ = world.zOf(goal);
		int volume = world.volume();

		float[] cost = new float[volume];
		int[] parent = new int[volume];
		byte[] state = new byte[volume];

		java.util.Arrays.fill(cost, INFINITY);
		java.util.Arrays.fill(parent, -1);

		MinHeap open = new MinHeap(Math.min(volume, 4096));
		cost[start] = 0.0F;
		parent[start] = -1;
		state[start] = OPEN;
		open.push(start, heuristic(world, start, goalBlockX, goalBlockY, goalBlockZ));

		int expanded = 0;
		int best = start;
		float bestScore = heuristic(world, start, goalBlockX, goalBlockY, goalBlockZ);
		boolean reached = false;
		long deadline = started + params.maxMillis() * 1_000_000L;

		while (!open.isEmpty()) {
			if (expanded >= params.maxNodes() || System.nanoTime() > deadline) {
				break;
			}

			int current = open.pop();
			float currentCost = cost[current];
			float storedF = open.lastPoppedPriority();

			// Lazy deletion: a stale entry is one whose priority no longer matches.
			if (storedF > currentCost + heuristic(world, current, goalBlockX, goalBlockY, goalBlockZ) + 1.0E-4F) {
				continue;
			}

			if (state[current] == CLOSED) {
				continue;
			}

			state[current] = CLOSED;
			expanded++;

			int cx = world.xOf(current);
			int cy = world.yOf(current);
			int cz = world.zOf(current);

			if (isGoal(cx, cy, cz, goalBlockX, goalBlockY, goalBlockZ)) {
				reached = true;
				best = current;
				break;
			}

			float score = heuristic(world, current, goalBlockX, goalBlockY, goalBlockZ);
			if (score < bestScore) {
				bestScore = score;
				best = current;
			}

			// --- horizontal movement ---------------------------------------
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					if (dx == 0 && dz == 0) {
						continue;
					}

					boolean diagonal = dx != 0 && dz != 0;
					int nx = cx + dx;
					int nz = cz + dz;
					int ny = cy;
					float verticalCost = 0.0F;

					if (!TerrainRules.canStand(world, profile, nx, ny, nz)) {
						// A single block hop upwards.
						if (profile.canJump()
								&& TerrainRules.canStand(world, profile, nx, ny + 1, nz)
								&& BlockKind.isPassable(world.kindAt(cx, cy + 2, cz), profile)) {
							ny = cy + 1;
							verticalCost = 0.5F;
						} else {
							int landing = findLanding(world, profile, params, nx, ny, nz);

							if (landing == Integer.MIN_VALUE) {
								continue;
							}

							ny = landing;
							// The weight of a descent: every fallen block costs, so a
							// drop (with or without an elytra) is legal but never free.
							// Landing on a ladder costs less than the same fall, so the
							// route prefers climbing down over jumping off.
							float rate = world.kindAt(nx, landing, nz) == BlockKind.CLIMBABLE ? 0.1F : 0.25F;
							verticalCost = rate * Math.abs(landing - cy);
						}
					}

					if (diagonal) {
						// Do not slip through the corner between two walls.
						if (!BlockKind.isPassable(world.kindAt(cx + dx, ny, cz), profile)
								|| !BlockKind.isPassable(world.kindAt(cx, ny, cz + dz), profile)
								|| !BlockKind.isPassable(world.kindAt(cx + dx, ny + 1, cz), profile)
								|| !BlockKind.isPassable(world.kindAt(cx, ny + 1, cz + dz), profile)) {
							continue;
						}
					}

					float step = (diagonal ? SQRT2 : 1.0F) * BlockKind.walkCost(world.kindAt(nx, ny, nz), profile);

					if (!Float.isFinite(step)) {
						continue;
					}

					relax(world, open, cost, parent, state, current, nx, ny, nz,
							currentCost + step + verticalCost, goalBlockX, goalBlockY, goalBlockZ);
				}
			}

			// --- climbing --------------------------------------------------
			if (profile.canClimb()) {
				for (int dy = -1; dy <= 1; dy += 2) {
					int ny = cy + dy;

					if (world.kindAt(cx, ny, cz) != BlockKind.CLIMBABLE) {
						continue;
					}

					if (!TerrainRules.canStand(world, profile, cx, ny, cz)) {
						continue;
					}

					// Climbing down is cheaper than falling the same distance,
					// so a ladder always beats a jump off the edge.
					float climbCost = dy > 0 ? 0.8F : 0.1F;
					relax(world, open, cost, parent, state, current, cx, ny, cz,
							currentCost + climbCost, goalBlockX, goalBlockY, goalBlockZ);
				}
			}

			// --- swimming up and down -------------------------------------
			if (profile.canSwim() && world.kindAt(cx, cy, cz) == BlockKind.WATER) {
				for (int dy = -1; dy <= 1; dy += 2) {
					int ny = cy + dy;

					if (!TerrainRules.canStand(world, profile, cx, ny, cz)) {
						continue;
					}

					relax(world, open, cost, parent, state, current, cx, ny, cz,
							currentCost + 1.3F, goalBlockX, goalBlockY, goalBlockZ);
				}
			}
		}

		int[] raw = reconstruct(parent, best);
		double length = length(world, raw);
		long millis = (System.nanoTime() - started) / 1_000_000L;
		return new Result(raw, reached, !reached, length, expanded, millis);
	}

	/**
	 * Walk the snapshot from the player's feet to something that can actually be
	 * stood on, so a route never starts inside a wall or in mid air.
	 */
	private static int resolveStart(RegionSnapshot world, MovementProfile profile, int x, int y, int z) {
		if (TerrainRules.canStand(world, profile, x, y, z)) {
			return world.clampIndex(x, y, z);
		}

		for (int dy = 1; dy <= 4; dy++) {
			if (TerrainRules.canStand(world, profile, x, y + dy, z)) {
				return world.clampIndex(x, y + dy, z);
			}

			if (TerrainRules.canStand(world, profile, x, y - dy, z)) {
				return world.clampIndex(x, y - dy, z);
			}
		}

		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (TerrainRules.canStand(world, profile, x + dx, y, z + dz)) {
					return world.clampIndex(x + dx, y, z + dz);
				}
			}
		}

		return world.clampIndex(x, y, z);
	}

	/**
	 * The y of a landing spot below {@code (x, y, z)}, or {@link Integer#MIN_VALUE}.
	 *
	 * <p>Within the configured fall distance any spot the player can stand on
	 * is fine. Past that limit only water or a ladder may end the fall: a drop
	 * onto plain ground deeper than {@code maxFallDistance} is forbidden, no
	 * matter how the profile looks. The scan still stops at lava, the first
	 * solid ceiling or the edge of the snapshot, so it always terminates - even
	 * while an elytra lifts the limit entirely
	 * ({@link TerrainRules#maxFallDistance}).
	 */
	private static int findLanding(RegionSnapshot world, MovementProfile profile, Params params, int x, int y, int z) {
		int maxFallDistance = TerrainRules.maxFallDistance(profile, params.maxFallDistance());

		for (int drop = 1; drop <= maxFallDistance; drop++) {
			byte kind = world.kindAt(x, y - drop, z);

			if (kind == BlockKind.UNKNOWN || kind == BlockKind.LAVA) {
				return Integer.MIN_VALUE;
			}

			if (TerrainRules.canStand(world, profile, x, y - drop, z)) {
				return y - drop;
			}

			if (kind == BlockKind.SOLID) {
				return Integer.MIN_VALUE;
			}
		}

		// Past the fall limit only water or a ladder may break the fall.
		for (int drop = maxFallDistance + 1; ; drop++) {
			byte kind = world.kindAt(x, y - drop, z);

			if (kind == BlockKind.UNKNOWN || kind == BlockKind.LAVA || kind == BlockKind.SOLID) {
				return Integer.MIN_VALUE;
			}

			if (kind == BlockKind.WATER || kind == BlockKind.CLIMBABLE) {
				return y - drop;
			}
		}
	}

	private static void relax(RegionSnapshot world, MinHeap open, float[] cost, int[] parent, byte[] state,
			int from, int x, int y, int z, float newCost, int goalX, int goalY, int goalZ) {
		if (!world.contains(x, y, z)) {
			return;
		}

		int index = world.index(x, y, z);

		if (cost[index] <= newCost) {
			return;
		}

		cost[index] = newCost;
		parent[index] = from;

		if (state[index] != CLOSED) {
			state[index] = OPEN;
			open.push(index, newCost + heuristic(world, index, goalX, goalY, goalZ));
		}
	}

	private static boolean isGoal(int x, int y, int z, int goalX, int goalY, int goalZ) {
		int dx = x - goalX;
		int dz = z - goalZ;
		int dy = y - goalY;
		return dx * dx + dz * dz <= 2 && Math.abs(dy) <= 2;
	}

	private static float heuristic(RegionSnapshot world, int index, int goalX, int goalY, int goalZ) {
		int dx = world.xOf(index) - goalX;
		int dz = world.zOf(index) - goalZ;
		int dy = world.yOf(index) - goalY;
		return (float) Math.sqrt((double) (dx * dx + dz * dz)) + 0.25F * Math.abs(dy);
	}

	private static int[] reconstruct(int[] parent, int end) {
		int count = 0;

		for (int node = end; node != -1; node = parent[node]) {
			count++;

			if (count > parent.length) {
				break;
			}
		}

		int[] reversed = new int[count];
		int cursor = count;

		for (int node = end; node != -1 && cursor > 0; node = parent[node]) {
			reversed[--cursor] = node;
		}

		if (cursor != 0) {
			int[] trimmed = new int[count - cursor];
			System.arraycopy(reversed, cursor, trimmed, 0, trimmed.length);
			return trimmed;
		}

		return reversed;
	}

	public static double length(RegionSnapshot world, int[] nodes) {
		double length = 0.0D;

		for (int i = 1; i < nodes.length; i++) {
			double dx = world.xOf(nodes[i]) - world.xOf(nodes[i - 1]);
			double dy = world.yOf(nodes[i]) - world.yOf(nodes[i - 1]);
			double dz = world.zOf(nodes[i]) - world.zOf(nodes[i - 1]);
			length += Math.sqrt(dx * dx + dy * dy + dz * dz);
		}

		return length;
	}

	/** A binary min heap over (node index, priority). Duplicates are resolved lazily. */
	private static final class MinHeap {
		private int[] nodes;
		private float[] priorities;
		private int size;
		private float lastPopped;

		private MinHeap(int capacity) {
			this.nodes = new int[Math.max(16, capacity)];
			this.priorities = new float[nodes.length];
		}

		private boolean isEmpty() {
			return size == 0;
		}

		private float lastPoppedPriority() {
			return lastPopped;
		}

		private void push(int node, float priority) {
			if (size == nodes.length) {
				int capacity = nodes.length * 2;
				int[] newNodes = new int[capacity];
				float[] newPriorities = new float[capacity];
				System.arraycopy(nodes, 0, newNodes, 0, size);
				System.arraycopy(priorities, 0, newPriorities, 0, size);
				nodes = newNodes;
				priorities = newPriorities;
			}

			int index = size++;
			nodes[index] = node;
			priorities[index] = priority;
			siftUp(index);
		}

		private int pop() {
			int top = nodes[0];
			lastPopped = priorities[0];
			size--;

			if (size > 0) {
				nodes[0] = nodes[size];
				priorities[0] = priorities[size];
				siftDown(0);
			}

			return top;
		}

		private void siftUp(int index) {
			while (index > 0) {
				int parent = (index - 1) >>> 1;

				if (priorities[parent] <= priorities[index]) {
					break;
				}

				swap(parent, index);
				index = parent;
			}
		}

		private void siftDown(int index) {
			while (true) {
				int left = index * 2 + 1;
				int right = left + 1;
				int smallest = index;

				if (left < size && priorities[left] < priorities[smallest]) {
					smallest = left;
				}

				if (right < size && priorities[right] < priorities[smallest]) {
					smallest = right;
				}

				if (smallest == index) {
					return;
				}

				swap(index, smallest);
				index = smallest;
			}
		}

		private void swap(int a, int b) {
			int node = nodes[a];
			nodes[a] = nodes[b];
			nodes[b] = node;
			float priority = priorities[a];
			priorities[a] = priorities[b];
			priorities[b] = priority;
		}
	}
}
