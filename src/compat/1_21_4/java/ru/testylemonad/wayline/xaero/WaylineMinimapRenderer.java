package ru.testylemonad.wayline.xaero;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;

import xaero.common.graphics.renderer.multitexture.MultiTextureRenderTypeRendererProvider;
import xaero.hud.minimap.element.render.MinimapElementRenderInfo;
import xaero.hud.minimap.element.render.MinimapElementRenderLocation;
import xaero.hud.minimap.element.render.MinimapElementRenderer;

import ru.testylemonad.wayline.config.WaylineConfig;
import ru.testylemonad.wayline.nav.Navigation;

/**
 * Draws the route on Xaero's minimap in Minecraft 1.21.4, where Xaero's element
 * methods take vanilla's `net.minecraft.client.gui.GuiGraphics` instead of Xaero's own graphics object. The drawing itself is in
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
			net.minecraft.client.gui.GuiGraphics graphics, MultiBufferSource.BufferSource buffers) {
		MinimapRoutePainter.paint(new GuiGraphicsRouteGraphics(graphics), element, depth, optionalScale, partialX, partialZ,
				outOfBounds);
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

	/** Feeds vanilla's drawing context to the shared painter. */
	private static final class GuiGraphicsRouteGraphics implements MinimapRoutePainter.RouteGraphics {
		private final net.minecraft.client.gui.GuiGraphics graphics;

		private GuiGraphicsRouteGraphics(net.minecraft.client.gui.GuiGraphics graphics) {
			this.graphics = graphics;
		}

		@Override
		public PoseStack pose() {
			return graphics.pose();
		}

		@Override
		public void fill(int x1, int y1, int x2, int y2, int color) {
			graphics.fill(x1, y1, x2, y2, color);
		}
	}
}
