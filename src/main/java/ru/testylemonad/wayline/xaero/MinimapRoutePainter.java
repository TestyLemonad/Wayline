package ru.testylemonad.wayline.xaero;

import com.mojang.blaze3d.vertex.PoseStack;

import xaero.hud.minimap.element.render.MinimapElementGraphics;

/**
 * Paints one route dot on Xaero's minimap around the origin Xaero positions the
 * element at. Kept separate from {@code WaylineMinimapRenderer}, which has to be
 * written once per Minecraft version because Xaero's element signatures take a
 * different buffer type in each.
 */
final class MinimapRoutePainter {
	private static final int PATH_COLOR = 0xC035E0C8;
	private static final int GOAL_COLOR = 0xFFFFD54A;
	private static final int PATH_HALF = 1;
	private static final int GOAL_HALF = 3;

	private MinimapRoutePainter() {
	}

	static void paint(MinimapElementGraphics graphics, RouteMapElement element, double depth, float optionalScale) {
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
	}
}
