package ru.testylemonad.wayline.mixin;

import java.util.List;
import java.util.Set;

import net.fabricmc.loader.api.FabricLoader;

import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Gates Wayline's mixins on the mods they target.
 *
 * <p>The only mixin Wayline has reaches into Xaero's World Map, which is an
 * optional dependency: without it the target class does not exist and applying
 * the mixin would fail. {@link #shouldApplyMixin} keeps the whole config inert
 * in that case, so Wayline still runs with only Xaero's Minimap installed.
 */
public final class WaylineMixinPlugin implements IMixinConfigPlugin {
	private static final String WORLD_MAP_MOD = "xaeroworldmap";

	@Override
	public void onLoad(String mixinPackage) {
	}

	@Override
	public String getRefmapper() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return FabricLoader.getInstance().isModLoaded(WORLD_MAP_MOD);
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
	}

	@Override
	public List<IMixinInfo> getMixins() {
		return null;
	}

	@Override
	public void postApply(String targetClassName, Class<?> targetClass, IMixinInfo mixinInfo) {
	}
}
