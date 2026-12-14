package ru.testylemonad.wayline.xaero;

import com.mojang.blaze3d.vertex.PoseStack;

import xaero.common.graphics.renderer.multitexture.MultiTextureRenderTypeRendererProvider;
import xaero.hud.minimap.element.render.MinimapElementGraphics;
import xaero.hud.minimap.element.render.MinimapElementRenderInfo;
import xaero.hud.minimap.element.render.MinimapElementRenderLocation;
import xaero.hud.minimap.element.render.MinimapElementRenderer;
import net.minecraft.client.renderer.MultiBufferSource;

import ru.testylemonad.wayline.config.WaylineConfig;
import ru.testylemonad.wayline.nav.Navigation;

/**
 * Draws one route dot on Xaero's minimap (and, through Xaero's wrapper, on its
 * world map). Xaero positions the element, so this only paints around the
 * origin it is given.
 */
public final class WaylineMinimapRenderer extends MinimapElementRenderer<RouteMapElement, Object> {
	private static final Object CONTEXT = new Object();
	/** Just below Xaero's own waypoints (100), so real waypoints stay on top. */
	private static final int ORDER = 90;

	private static final int PATH_COLOR = 0xC035E0C8;
	private static final int GOAL_COLOR = 0xFFFFD54A;
	private static final int PATH_HALF = 1;
	private static final int GOAL_HALF = 3;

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
			MinimapElementGraphics graphics, MultiBufferSource.BufferSource buffers) {
		float scale = optionalScale > 0.0F ? optionalScale : 1.0F;
		int half = element.goal() ? GOAL_HALF : PATH_HALF;
		PoseStack pose = graphics.pose();
		pose.pushPose();

		try {
			pose.translate(0.0D, 0.0D, depth);
			pose.scale(scale, scale, 1.0F);
			graphics.fill(-half, -half, half + 1, half + 1, element.goal() ? GOAL_COLOR : PATH_COLOR);
		} finally {
			pose.popPose();
		}

		return true;
	}

	@Override
	public void preRender(MinimapElementRenderInfo renderInfo, MultiBufferSource.BufferSource buffers,
			MultiTextureRenderTypeRendererProvider renderTypes) {
	}

	@Override
	public void postRender(MinimapElementRenderInfo renderInfo, MultiBufferSource.BufferSource buffers,
			MultiTextureRenderTypeRendererProvider renderTypes) {
	}

	@Override
	public boolean shouldRender(MinimapElementRenderLocation location) {
		return WaylineConfig.get().showOnXaeroMaps && Navigation.get().isNavigating();
	}
}
