package ru.testylemonad.wayline.xaero;

import com.mojang.blaze3d.vertex.PoseStack;

import org.joml.Matrix4f;

/**
 * Paints the route on Xaero's maps as one solid line.
 *
 * <p>Xaero projects every element on its own: it positions the pose at the
 * element's screen coordinates and hands it over. Two consecutive route
 * elements therefore know only their own projection - but the translation of
 * the pose <em>is</em> that projection, so the painter remembers the screen
 * position of the element it saw last and, for the next one, draws the segment
 * between the two. The result is a continuous line between the projected route
 * vertices, independent of the map's zoom and rotation.
 *
 * <p>The line is a dark underlay with a turquoise core on top, both in screen
 * pixels (the pose is divided by its own scale first), so it stays readable on
 * any biome and at any map scale. Segments are drawn as a chain of overlapping
 * pixel squares, which needs nothing but {@code fill} and never leaves a gap.
 */
final class MinimapRoutePainter {
	private static final int PATH_COLOR = 0xE035E0C8;
	private static final int OUTLINE_COLOR = 0xE0000000;
	private static final int GOAL_COLOR = 0xFFFFD54A;
	/** Dark outline of the line, in screen pixels: 3 px wide. */
	private static final int OUTLINE_BEFORE = 1;
	private static final int OUTLINE_AFTER = 2;
	/** Turquoise core of the line, in screen pixels: 2 px wide. */
	private static final int CORE_BEFORE = 1;
	private static final int CORE_AFTER = 1;
	/** Segments are clipped to this box around the element, in screen pixels. */
	private static final double CLIP_LIMIT = 4096.0D;
	/** Each segment is drawn this far past both of its ends, in screen pixels: it heals the joints between consecutive segments. */
	private static final double JOINT = 4.0D;

	/** Screen position of the element painted last, and the world vertex it belongs to. */
	private static boolean hasPrevious;
	private static double previousTx;
	private static double previousTy;
	private static double previousWorldX;
	private static double previousWorldZ;
	private static boolean previousOutOfBounds;

	private MinimapRoutePainter() {
	}

	/**
	 * The two drawing operations the painter needs. Xaero's own graphics object
	 * satisfies them on newer versions, vanilla's {@code GuiGraphics} on older ones,
	 * and both arrive here through a small adapter in the version's renderer.
	 */
	interface RouteGraphics {
		PoseStack pose();

		void fill(int x1, int y1, int x2, int y2, int color);
	}

	static void paint(RouteGraphics graphics, RouteMapElement element, double depth, float optionalScale,
			double partialX, double partialZ, boolean outOfBounds) {
		PoseStack pose = graphics.pose();
		pose.pushPose();

		try {
			// The sub-pixel remainder of Xaero's own translate, plus our depth.
			pose.translate(partialX, partialZ, depth);
			Matrix4f matrix = pose.last().pose();

			// The pose's translation is where Xaero put this element on the screen.
			double tx = matrix.m30();
			double ty = matrix.m31();
			double scale = Math.sqrt(Math.abs(matrix.m00() * matrix.m11() - matrix.m01() * matrix.m10()));

			// Where the previous element sits relative to this one, in screen pixels.
			boolean connect = hasPrevious
					&& !outOfBounds
					&& !previousOutOfBounds
					&& previousWorldX == element.prevX()
					&& previousWorldZ == element.prevZ();
			double offsetX = previousTx - tx;
			double offsetY = previousTy - ty;

			// What the next element will have to connect to.
			hasPrevious = true;
			previousTx = tx;
			previousTy = ty;
			previousWorldX = element.x();
			previousWorldZ = element.z();
			previousOutOfBounds = outOfBounds;

			if (scale > 1.0E-6D) {
				if (connect) {
					// From here one pose unit is one screen pixel: the line keeps
					// its width no matter how far the map is zoomed in or out.
					double pixel = 1.0D / scale;
					pose.pushPose();

					try {
						pose.scale((float) pixel, (float) pixel, 1.0F);
						drawSegment(graphics, offsetX, offsetY);
					} finally {
						pose.popPose();
					}
				}

				if (element.goal()) {
					// A fixed 2x2 px point in screen pixels: no map zoom and no
					// Xaero marker scale may grow it into a frame around the map.
					double pixel = 1.0D / scale;
					pose.pushPose();

					try {
						pose.scale((float) pixel, (float) pixel, 1.0F);
						drawGoalMarker(graphics);
					} finally {
						pose.popPose();
					}
				}
			}
		} finally {
			pose.popPose();
		}
	}

	/**
	 * One segment of the line, from the previous element (given as the offset
	 * from this one, in screen pixels) to this element at the origin.
	 */
	private static void drawSegment(RouteGraphics graphics, double offsetX, double offsetY) {
		double[] range = {0.0D, 1.0D};

		if (!clipToBox(offsetX, offsetY, CLIP_LIMIT, range)) {
			return;
		}

		double fromX = offsetX * range[0];
		double fromY = offsetY * range[0];
		double toX = offsetX * range[1];
		double toY = offsetY * range[1];
		double length = Math.hypot(toX - fromX, toY - fromY);

		if (length > 1.0E-6D) {
			// Draw a little past both ends so the next segment's dark underlay
			// cannot cut a notch into this one's turquoise core at the joint.
			double unitX = (toX - fromX) / length;
			double unitY = (toY - fromY) / length;
			fromX -= unitX * JOINT;
			fromY -= unitY * JOINT;
			toX += unitX * JOINT;
			toY += unitY * JOINT;
		}

		int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(toX - fromX), Math.abs(toY - fromY))));

		// Two full passes per segment: every dark square first, then every
		// turquoise one - alternating per pixel would let the next square's
		// underlay eat the core that was just drawn.
		stroke(graphics, fromX, fromY, toX, toY, steps, OUTLINE_BEFORE, OUTLINE_AFTER, OUTLINE_COLOR);
		stroke(graphics, fromX, fromY, toX, toY, steps, CORE_BEFORE, CORE_AFTER, PATH_COLOR);
	}

	/**
	 * A chain of overlapping rectangles from one point to another, all in screen
	 * pixels: {@code before} pixels to the top-left of the path and {@code after}
	 * to the bottom-right, so the rectangle is {@code before + after} wide.
	 */
	private static void stroke(RouteGraphics graphics, double fromX, double fromY,
			double toX, double toY, int steps, int before, int after, int color) {
		for (int step = 0; step <= steps; step++) {
			double t = step / (double) steps;
			int x = (int) Math.round(fromX + (toX - fromX) * t);
			int y = (int) Math.round(fromY + (toY - fromY) * t);
			graphics.fill(x - before, y - before, x + after, y + after, color);
		}
	}

	/** The goal point: a 2x2 px dot with a 1 px dark ring, in screen pixels. */
	private static void drawGoalMarker(RouteGraphics graphics) {
		graphics.fill(-2, -2, 2, 2, OUTLINE_COLOR);
		graphics.fill(-1, -1, 1, 1, GOAL_COLOR);
	}

	/**
	 * Clips the segment from (0, 0) to (x, y) to the box [-limit, limit]
	 * (Liang-Barsky). Stores the surviving parameter range and returns whether
	 * any of the segment is inside.
	 */
	private static boolean clipToBox(double x, double y, double limit, double[] range) {
		double t0 = 0.0D;
		double t1 = 1.0D;
		double[] p = {x, -x, y, -y};

		for (int i = 0; i < 4; i++) {
			if (p[i] == 0.0D) {
				if (0.0D > limit) {
					return false;
				}

				continue;
			}

			double t = limit / p[i];

			if (p[i] < 0.0D) {
				if (t > t1) {
					return false;
				}

				t0 = Math.max(t0, t);
			} else {
				if (t < t0) {
					return false;
				}

				t1 = Math.min(t1, t);
			}
		}

		range[0] = t0;
		range[1] = t1;
		return t0 <= t1;
	}
}
