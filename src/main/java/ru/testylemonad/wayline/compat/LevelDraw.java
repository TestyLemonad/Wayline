package ru.testylemonad.wayline.compat;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * One frame's worth of level rendering, as Wayline needs it.
 *
 * <p>Fabric's level render events hand the listener a context whose type and
 * accessors differ between Minecraft versions, so every supported version
 * provides {@link VersionedLevelRender} that adapts its own context to this
 * interface. Everything that draws lives in shared code and never sees a
 * version specific type.
 */
public interface LevelDraw {
	/** The frame's pose stack, already in camera space. */
	PoseStack poseStack();

	/** Submits geometry built in {@code poseStack} with the given render type. */
	void submitCustomGeometry(PoseStack poseStack, RenderType renderType, SubmitNodeCollector.CustomGeometryRenderer renderer);

	/** Camera position, the origin the frame's coordinates are relative to. */
	double cameraX();

	double cameraY();

	double cameraZ();
}
