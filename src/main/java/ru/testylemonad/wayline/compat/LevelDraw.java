package ru.testylemonad.wayline.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * One frame's worth of level rendering, as Wayline needs it.
 *
 * <p>Fabric's level render events hand the listener a context whose type and
 * accessors differ between Minecraft versions, so every supported version
 * provides {@link VersionedLevelRender} that adapts its own context to this
 * interface. Everything that draws lives in shared code and never sees a
 * version specific type - not even the render type: vanilla's filled-box
 * quads live in different classes and packages across game versions, so each
 * adapter picks its own and hands the caller only the vertex consumer.
 */
public interface LevelDraw {
	/** The frame's pose stack, already in camera space. */
	PoseStack poseStack();

	/**
	 * Submits the route's geometry as vanilla's debug filled boxes: the
	 * version's adapter resolves its own render type and calls {@code renderer}
	 * with the pose entry and the matching vertex consumer.
	 */
	void submitCustomGeometry(PoseStack poseStack, GeometryRenderer renderer);

	/** Camera position, the origin the frame's coordinates are relative to. */
	double cameraX();

	double cameraY();

	double cameraZ();

	/** Draws one piece of geometry into the vertex consumer of the current version's render type. */
	@FunctionalInterface
	interface GeometryRenderer {
		void render(PoseStack.Pose pose, VertexConsumer buffer);
	}
}
