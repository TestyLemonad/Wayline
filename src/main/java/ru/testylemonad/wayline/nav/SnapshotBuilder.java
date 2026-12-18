package ru.testylemonad.wayline.nav;

import ru.testylemonad.wayline.compat.VersionedTerrain;
import ru.testylemonad.wayline.compat.VersionedWorld;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import ru.testylemonad.wayline.config.WaylineConfig;

/**
 * Copies the part of the world a route can use into a {@link RegionSnapshot}.
 *
 * <p>The copy is made on the client thread, in slices, with a budget per tick:
 * the world is never touched by the planner thread in any way. Because the
 * whole box is sampled before the search starts, the search itself is a pure
 * array walk and cannot block the render thread or fight Sodium/Lithium for
 * chunk data.
 */
public final class SnapshotBuilder {
	private static final int HORIZONTAL_MARGIN = 12;
	private static final int VERTICAL_MARGIN = 40;
	private static final int UNKNOWN_GOAL_Y = Integer.MIN_VALUE;

	private final RegionSnapshot snapshot;
	private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
	private int index;

	private SnapshotBuilder(RegionSnapshot snapshot) {
		this.snapshot = snapshot;
	}

	/**
	 * Choose the box to sample: the whole corridor between the player and the
	 * target, clipped to the configured radius around the player and to a
	 * bounded number of blocks.
	 */
	public static SnapshotBuilder create(ClientLevel level, int startX, int startY, int startZ,
			int goalX, int goalY, int goalZ, WaylineConfig config) {
		int radius = config.snapshotRadius;
		int minX = Math.max(startX - radius, Math.min(startX, goalX) - HORIZONTAL_MARGIN);
		int maxX = Math.min(startX + radius, Math.max(startX, goalX) + HORIZONTAL_MARGIN);
		int minZ = Math.max(startZ - radius, Math.min(startZ, goalZ) - HORIZONTAL_MARGIN);
		int maxZ = Math.min(startZ + radius, Math.max(startZ, goalZ) + HORIZONTAL_MARGIN);

		int worldMinY = VersionedWorld.minY(level);
		int worldMaxY = worldMinY + level.getHeight() - 1;
		int goalYForBounds = goalY == UNKNOWN_GOAL_Y ? startY : goalY;
		int minY = Math.max(worldMinY, Math.min(startY, goalYForBounds) - VERTICAL_MARGIN);
		int maxY = Math.min(worldMaxY, Math.max(startY, goalYForBounds) + VERTICAL_MARGIN);

		long budget = config.maxSnapshotBlocks;

		while ((long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1) > budget
				&& (maxX - minX > 24 || maxZ - minZ > 24 || maxY - minY > 24)) {
			minX = Math.min(startX - 8, minX + 4);
			maxX = Math.max(startX + 8, maxX - 4);
			minZ = Math.min(startZ - 8, minZ + 4);
			maxZ = Math.max(startZ + 8, maxZ - 4);
			minY = Math.min(Math.max(worldMinY, startY - 8), minY + 4);
			maxY = Math.max(Math.min(worldMaxY, startY + 8), maxY - 4);
		}

		RegionSnapshot snapshot = new RegionSnapshot(minX, minY, minZ, maxX - minX + 1, maxY - minY + 1, maxZ - minZ + 1);
		return new SnapshotBuilder(snapshot);
	}

	public RegionSnapshot snapshot() {
		return snapshot;
	}

	public double progress() {
		return index / (double) snapshot.volume();
	}

	public boolean isDone() {
		return index >= snapshot.volume();
	}

	/**
	 * Copy up to {@code budget} blocks. Returns true once the snapshot is
	 * complete.
	 */
	public boolean step(ClientLevel level, int budget) {
		int sizeY = snapshot.sizeY();
		int minY = snapshot.minY();
		int maxY = minY + sizeY;
		int minZ = snapshot.minZ();
		int maxZ = minZ + snapshot.sizeZ();
		int volume = snapshot.volume();

		int x = snapshot.xOf(index);
		int z = snapshot.zOf(index);
		int y = snapshot.yOf(index);
		int sampled = 0;

		while (sampled < budget && index < volume) {
			byte kind;

			if (!level.hasChunk(x >> 4, z >> 4)) {
				kind = BlockKind.UNKNOWN;
			} else {
				cursor.set(x, y, z);
				kind = classify(level.getBlockState(cursor));
			}

			snapshot.set(index, kind);
			index++;
			sampled++;

			if (++y >= maxY) {
				y = minY;

				if (++z >= maxZ) {
					z = minZ;
					x++;
				}
			}
		}

		return index >= volume;
	}

	/** The highest position in a column that can be stood on, or {@code fallback} when there is none. */
	public static int surfaceY(RegionSnapshot snapshot, int x, int z, int fallback) {
		if (!snapshot.contains(x, snapshot.minY(), z)) {
			return fallback;
		}

		for (int y = snapshot.minY() + snapshot.sizeY() - 2; y > snapshot.minY(); y--) {
			if (TerrainRules.canStand(snapshot, MovementProfile.unrestricted(), x, y, z)) {
				return y;
			}
		}

		return fallback;
	}

	/** Turn a block state into the one byte the search understands. */
	private static byte classify(BlockState state) {
		if (state.isAir()) {
			return BlockKind.AIR;
		}

		FluidState fluid = state.getFluidState();

		if (!fluid.isEmpty()) {
			if (fluid.is(FluidTags.LAVA)) {
				return BlockKind.LAVA;
			}

			if (fluid.is(FluidTags.WATER)) {
				return BlockKind.WATER;
			}
		}

		if (state.is(Blocks.LAVA)) {
			return BlockKind.LAVA;
		}

		if (state.is(Blocks.WATER)) {
			return BlockKind.WATER;
		}

		if (state.is(BlockTags.CLIMBABLE)) {
			return BlockKind.CLIMBABLE;
		}

		if (state.is(Blocks.FIRE)
				|| state.is(Blocks.SOUL_FIRE)
				|| state.is(Blocks.MAGMA_BLOCK)
				|| state.is(Blocks.CACTUS)
				|| state.is(Blocks.SWEET_BERRY_BUSH)
				|| state.is(Blocks.POWDER_SNOW)
				|| state.is(Blocks.CAMPFIRE)
				|| state.is(Blocks.SOUL_CAMPFIRE)) {
			return BlockKind.DANGER;
		}

		if (VersionedTerrain.blocksMovement(state)) {
			return BlockKind.SOLID;
		}

		return BlockKind.PASSABLE;
	}
}
