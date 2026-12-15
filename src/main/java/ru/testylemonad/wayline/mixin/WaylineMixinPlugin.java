package ru.testylemonad.wayline.mixin;

import net.fabricmc.loader.api.FabricLoader;

import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;

/**
 * Gates Wayline's mixins on the mods they target.
 *
 * <p>The only mixin Wayline has reaches into Xaero's World Map, which is an
 * optional dependency: without it the target class does not exist and applying
 * the mixin would fail. {@link #shouldApplyMixin} keeps the whole config inert
 * in that case, so Wayline still runs with only Xaero's Minimap installed.
 *
 * <p>Every other {@link IMixinConfigPlugin} method is left at its default:
 * Fabric's Mixin gives them all default implementations, and the only one
 * Wayline needs to change is the veto on applying the mixin.
 */
public final class WaylineMixinPlugin implements IMixinConfigPlugin {
	private static final String WORLD_MAP_MOD = "xaeroworldmap";

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return FabricLoader.getInstance().isModLoaded(WORLD_MAP_MOD);
	}
}
