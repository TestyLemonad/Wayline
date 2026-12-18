package ru.testylemonad.wayline.compat;

import java.util.function.Consumer;

import com.mojang.blaze3d.vertex.PoseStack;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Fabric's level render events for Minecraft 1.21.11, adapted to {@link LevelDraw}. */
public final class VersionedLevelRender {
	private VersionedLevelRender() {
	}

	/** Runs {@code listener} right before translucent rendering starts. */
	public static void collectSubmits(Consumer<LevelDraw> listener) {
		WorldRenderEvents.BEFORE_TRANSLUCENT.register(context -> listener.accept(new Draw(context)));
	}

	private record Draw(WorldRenderContext context) implements LevelDraw {
		@Override
		public PoseStack poseStack() {
			return context.matrices();
		}

		@Override
		public void submitCustomGeometry(PoseStack poseStack, GeometryRenderer renderer) {
			// Immediate draw: these events hand out the frame's vertex
			// consumer, so the route is written straight into the buffer with
			// this version's filled-box render type.
			MultiBufferSource consumers = context.consumers();
			if (consumers != null) {
				renderer.render(poseStack.last(), consumers.getBuffer(RenderTypes.debugFilledBox()));
			}
		}

		@Override
		public double cameraX() {
			return context.worldState().cameraRenderState.pos.x;
		}

		@Override
		public double cameraY() {
			return context.worldState().cameraRenderState.pos.y;
		}

		@Override
		public double cameraZ() {
			return context.worldState().cameraRenderState.pos.z;
		}
	}
}
