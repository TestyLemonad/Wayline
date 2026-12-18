package ru.testylemonad.wayline.xaero;

import net.minecraft.client.renderer.MultiBufferSource;
import xaero.common.graphics.renderer.multitexture.MultiTextureRenderTypeRendererProvider;
import xaero.hud.minimap.element.render.MinimapElementGraphics;
import xaero.hud.minimap.element.render.MinimapElementRenderInfo;
import xaero.hud.minimap.element.render.MinimapElementRenderLocation;
import xaero.hud.minimap.element.render.MinimapElementRenderer;

import ru.testylemonad.wayline.config.WaylineConfig;
import ru.testylemonad.wayline.nav.Navigation;

/**
 * Draws the route on Xaero's minimap in Minecraft 1.21.10, where Xaero's element
 * methods take {@code net.minecraft.client.renderer.MultiBufferSource.BufferSource}. The drawing itself is in
 * {@link MinimapRoutePainter}, so only these signatures differ per version.
 */
public final class WaylineMinimapRenderer extends MinimapElementRenderer<RouteMapElement, Object> {
	private static final Object CONTEXT = new Object();
	/** Just below Xaero's own waypoints (100), so real waypoints stay on top. */
	private static final int ORDER = 90;

	public WaylineMinimapRenderer() {
		super(new RouteMapReader(), new RouteMapProvider(), CONTEXT);
	}

	@Override
	public int getOrder() {
		return ORDER;
	}

	@Override
	public boolean renderElement(RouteMapElement element, boolean highlighted, boolean outOfBounds, double depth,
			float optionalScale, double partialX, double partialZ, MinimapElementRenderInfo renderInfo,
			MinimapElementGraphics graphics, net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers) {
		MinimapRoutePainter.paint(graphics, element, depth, optionalScale, partialX, partialZ, outOfBounds);
		return true;
	}

	@Override
	public void preRender(MinimapElementRenderInfo renderInfo, net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers,
			MultiTextureRenderTypeRendererProvider renderTypes) {
	}

	@Override
	public void postRender(MinimapElementRenderInfo renderInfo, net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers,
			MultiTextureRenderTypeRendererProvider renderTypes) {
	}

	@Override
	public boolean shouldRender(MinimapElementRenderLocation location) {
		return WaylineConfig.get().showOnXaeroMaps && Navigation.get().isNavigating();
	}
}
