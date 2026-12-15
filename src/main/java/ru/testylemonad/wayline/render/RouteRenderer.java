package ru.testylemonad.wayline.render;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import ru.testylemonad.wayline.compat.LevelDraw;
import ru.testylemonad.wayline.compat.VersionedLevelRender;
import ru.testylemonad.wayline.config.WaylineConfig;
import ru.testylemonad.wayline.nav.Navigation;
import ru.testylemonad.wayline.nav.Route;
import ru.testylemonad.wayline.nav.RoutePoint;

/**
 * Draws the route as a glowing ribbon in the world.
 *
 * <p>Geometry is submitted through Fabric's level render event, which is the
 * same hook Sodium and Lithium keep working with, and every vertex is computed
 * here from an immutable route - no world access, no chunk access, no state
 * changes, so the renderer stays compatible with renderer replacement mods.
 *
 * <p>The ribbon is one continuous quad strip: neighbouring segments share
 * their left and right vertices, so the line reads as one unbroken ribbon
 * from any angle and never tears at corners or step ups, plus small cubes
 * along the route and a beam over the destination.
 */
public final class RouteRenderer {
	private static final int PATH_COLOR = 0xC035E0C8;
	private static final int PATH_COLOR_FAR = 0x4035E0C8;
	private static final int GOAL_COLOR = 0xE0FFD54A;
	private static final double GOAL_BEAM_WIDTH = 0.14D;
	/**
	 * Vanilla's debug quads: position and colour, no depth write, no culling
	 * surprises, and a render type every supported version has.
	 */
	private static final RenderType GEOMETRY = RenderTypes.debugFilledBox();

	private RouteRenderer() {
	}

	public static void register() {
		VersionedLevelRender.collectSubmits(RouteRenderer::render);
	}

	private static void render(LevelDraw context) {
		WaylineConfig config = WaylineConfig.get();
		Navigation navigation = Navigation.get();

		if (!config.enabled || !config.render3DRoute || !navigation.isNavigating()) {
			return;
		}

		Route route = navigation.route();

		if (route == null || !route.dimension().equals(navigation.dimension())) {
			return;
		}

		double cameraX = context.cameraX();
		double cameraY = context.cameraY();
		double cameraZ = context.cameraZ();
		PoseStack pose = context.poseStack();
		pose.pushPose();

		try {
			pose.translate(-cameraX, -cameraY, -cameraZ);
			context.submitCustomGeometry(pose, GEOMETRY,
					(matrix, buffer) -> drawRoute(matrix, buffer, route, config, cameraX, cameraY, cameraZ));
		} finally {
			pose.popPose();
		}
	}

	private static void drawRoute(PoseStack.Pose pose, VertexConsumer buffer, Route route, WaylineConfig config,
			double cameraX, double cameraY, double cameraZ) {
		List<RoutePoint> points = route.points();
		double maxDistanceSquared = config.renderDistance * config.renderDistance;
		double width = config.routeWidth;
		int size = points.size();

		if (size < 2) {
			return;
		}

		// One continuous strip: every point gets a left and a right vertex and
		// neighbouring pairs share those vertices, so the end of one quad is
		// literally the start of the next and the ribbon can never tear at
		// corners or step ups. The width direction at a point is the horizontal
		// perpendicular of the averaged path direction through it.
		double[] leftX = new double[size];
		double[] leftZ = new double[size];
		double[] rightX = new double[size];
		double[] rightZ = new double[size];
		double[] height = new double[size];
		double sideX = width;
		double sideZ = 0.0D;

		for (int i = 0; i < size; i++) {
			RoutePoint point = points.get(i);
			double directionX;
			double directionZ;

			if (i == 0) {
				directionX = points.get(1).x() - point.x();
				directionZ = points.get(1).z() - point.z();
			} else if (i == size - 1) {
				directionX = point.x() - points.get(size - 2).x();
				directionZ = point.z() - points.get(size - 2).z();
			} else {
				directionX = points.get(i + 1).x() - points.get(i - 1).x();
				directionZ = points.get(i + 1).z() - points.get(i - 1).z();
			}

			double length = Math.sqrt(directionX * directionX + directionZ * directionZ);

			if (length > 1.0E-6D) {
				sideX = -directionZ / length * width;
				sideZ = directionX / length * width;
			}
			// A pure vertical step keeps the previous direction.

			// Just above the floor the player walks on, not in the block centre.
			leftX[i] = point.x() + sideX;
			leftZ[i] = point.z() + sideZ;
			rightX[i] = point.x() - sideX;
			rightZ[i] = point.z() - sideZ;
			height[i] = point.y() + 0.05D;
		}

		for (int i = 0; i < size - 1; i++) {
			RoutePoint from = points.get(i);
			RoutePoint to = points.get(i + 1);

			if (distanceSquared(cameraX, cameraY, cameraZ, from) > maxDistanceSquared
					&& distanceSquared(cameraX, cameraY, cameraZ, to) > maxDistanceSquared) {
				continue;
			}

			int color = i + 1 < size * 3 / 4 ? PATH_COLOR : PATH_COLOR_FAR;
			drawQuad(pose, buffer,
					leftX[i], height[i], leftZ[i],
					leftX[i + 1], height[i + 1], leftZ[i + 1],
					rightX[i + 1], height[i + 1], rightZ[i + 1],
					rightX[i], height[i], rightZ[i],
					color);
		}

		// Small cubes so the route is visible even when a segment is seen edge on.
		double spacing = config.markerSpacing;
		double travelled = 0.0D;
		double nextMarker = spacing;

		for (int i = 1; i < size; i++) {
			RoutePoint previous = points.get(i - 1);
			RoutePoint current = points.get(i);
			travelled += previous.distanceTo(current);

			if (travelled < nextMarker) {
				continue;
			}

			nextMarker += spacing;

			if (distanceSquared(cameraX, cameraY, cameraZ, current) > maxDistanceSquared) {
				continue;
			}

			drawBox(pose, buffer, current.x() - 0.14D, current.y() - 0.14D, current.z() - 0.14D,
					current.x() + 0.14D, current.y() + 0.14D, current.z() + 0.14D, PATH_COLOR);
		}

		// Destination beam.
		RoutePoint end = points.get(size - 1);
		double beam = config.goalBeamHeight;

		if (beam > 0.0D && distanceSquared(cameraX, cameraY, cameraZ, end) <= maxDistanceSquared) {
			double x = end.x();
			double y = end.y();
			double z = end.z();
			double half = GOAL_BEAM_WIDTH;
			drawQuad(pose, buffer,
					x - half, y, z, x + half, y, z, x + half, y + beam, z, x - half, y + beam, z, GOAL_COLOR);
			drawQuad(pose, buffer,
					x, y, z - half, x, y, z + half, x, y + beam, z + half, x, y + beam, z - half, GOAL_COLOR);
			drawBox(pose, buffer, x - 0.22D, y - 0.22D, z - 0.22D, x + 0.22D, y + 0.22D, z + 0.22D, GOAL_COLOR);
		}
	}

	/** A flat quad of the strip between two neighbouring route points. */
	private static void drawQuad(PoseStack.Pose pose, VertexConsumer buffer,
			double ax, double ay, double az,
			double bx, double by, double bz,
			double cx, double cy, double cz,
			double dx, double dy, double dz,
			int color) {
		buffer.addVertex(pose, (float) ax, (float) ay, (float) az).setColor(color);
		buffer.addVertex(pose, (float) bx, (float) by, (float) bz).setColor(color);
		buffer.addVertex(pose, (float) cx, (float) cy, (float) cz).setColor(color);
		buffer.addVertex(pose, (float) dx, (float) dy, (float) dz).setColor(color);
	}

	private static void drawBox(PoseStack.Pose pose, VertexConsumer buffer,
			double x0, double y0, double z0, double x1, double y1, double z1, int color) {
		// Bottom and top.
		drawQuad(pose, buffer, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, color);
		drawQuad(pose, buffer, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, color);
		// North and south.
		drawQuad(pose, buffer, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, color);
		drawQuad(pose, buffer, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, color);
		// West and east.
		drawQuad(pose, buffer, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, color);
		drawQuad(pose, buffer, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, color);
	}

	private static double distanceSquared(double cameraX, double cameraY, double cameraZ, RoutePoint point) {
		double dx = point.x() - cameraX;
		double dy = point.y() - cameraY;
		double dz = point.z() - cameraZ;
		return dx * dx + dy * dy + dz * dz;
	}
}
