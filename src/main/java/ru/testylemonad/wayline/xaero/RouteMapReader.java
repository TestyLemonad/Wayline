package ru.testylemonad.wayline.xaero;

import net.minecraft.client.Minecraft;

import xaero.hud.minimap.element.render.MinimapElementReader;
import xaero.hud.minimap.element.render.MinimapElementRenderLocation;

/**
 * Tells Xaero where on the map a route dot belongs. Xaero does the projection,
 * the zooming and the pinning to the minimap's edge, exactly as it does for its
 * own waypoints, so the route always lines up with the terrain.
 */
final class RouteMapReader extends MinimapElementReader<RouteMapElement, Object> {
	private static final int BOX = 2;

	@Override
	public boolean isHidden(RouteMapElement element, Object context) {
		return false;
	}

	@Override
	public double getRenderX(RouteMapElement element, Object context, float partialTicks) {
		return element.x();
	}

	@Override
	public double getRenderY(RouteMapElement element, Object context, float partialTicks) {
		return element.y();
	}

	@Override
	public double getRenderZ(RouteMapElement element, Object context, float partialTicks) {
		return element.z();
	}

	@Override
	public int getInteractionBoxLeft(RouteMapElement element, Object context, float optionalScale) {
		return -BOX;
	}

	@Override
	public int getInteractionBoxRight(RouteMapElement element, Object context, float optionalScale) {
		return BOX;
	}

	@Override
	public int getInteractionBoxTop(RouteMapElement element, Object context, float optionalScale) {
		return -BOX;
	}

	@Override
	public int getInteractionBoxBottom(RouteMapElement element, Object context, float optionalScale) {
		return BOX;
	}

	@Override
	public int getRenderBoxLeft(RouteMapElement element, Object context, float optionalScale) {
		return -BOX;
	}

	@Override
	public int getRenderBoxRight(RouteMapElement element, Object context, float optionalScale) {
		return BOX;
	}

	@Override
	public int getRenderBoxTop(RouteMapElement element, Object context, float optionalScale) {
		return -BOX;
	}

	@Override
	public int getRenderBoxBottom(RouteMapElement element, Object context, float optionalScale) {
		return BOX;
	}

	@Override
	public int getLeftSideLength(RouteMapElement element, Minecraft client) {
		return 0;
	}

	@Override
	public String getMenuName(RouteMapElement element) {
		return "Wayline";
	}

	@Override
	public String getFilterName(RouteMapElement element) {
		return "Wayline";
	}

	@Override
	public int getMenuTextFillLeftPadding(RouteMapElement element) {
		return 0;
	}

	@Override
	public int getRightClickTitleBackgroundColor(RouteMapElement element) {
		return 0;
	}

	@Override
	public boolean shouldScaleBoxWithOptionalScale() {
		return false;
	}

	@Override
	public boolean isInteractable(MinimapElementRenderLocation location, RouteMapElement element) {
		return false;
	}
}
