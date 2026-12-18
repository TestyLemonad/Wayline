package ru.testylemonad.wayline.compat;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** World queries whose names differ between game versions. */
public final class VersionedWorld {
	private VersionedWorld() {
	}

	/**
	 * The id of a dimension key, in the same {@code namespace:path} spelling
	 * {@code ResourceLocation#toString} uses.
	 */
	public static DimensionId dimensionId(ResourceKey<Level> dimension) {
		return new DimensionId(dimension.location().getNamespace(), dimension.location().getPath());
	}

	/** The lowest Y of the world. */
	public static int minY(ClientLevel level) {
		return level.getMinBuildHeight();
	}

	/** A dimension id split into the two parts Xaero's file names need. */
	public record DimensionId(String namespace, String path) {
		@Override
		public String toString() {
			return namespace + ":" + path;
		}
	}
}
