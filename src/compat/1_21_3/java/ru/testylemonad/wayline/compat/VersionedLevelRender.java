package ru.testylemonad.wayline.compat;

import java.util.function.Consumer;

import com.mojang.blaze3d.vertex.PoseStack;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/** Fabric's level render events for Minecraft 1.21.3, adapted to {@link LevelDraw}. */
public final class VersionedLevelRender {
	private VersionedLevelRender() {
	}

	/** Runs {@code listener} after translucent rendering, while the frame is still buffered. */
	public static void collectSubmits(Consumer<LevelDraw> listener) {
		WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> listener.accept(new Draw(context)));
	}

	private record Draw(WorldRenderContext context) implements LevelDraw {
		@Override
		public PoseStack poseStack() {
			return context.matrixStack();
		}

		@Override
		public void submitCustomGeometry(PoseStack poseStack, GeometryRenderer renderer) {
			// Immediate draw into the frame's vertex consumer, with this
			// version's filled-box render type.
			MultiBufferSource consumers = context.consumers();
			if (consumers != null) {
				renderer.render(poseStack.last(), consumers.getBuffer(RenderType.debugFilledBox()));
			}
		}

		@Override
		public double cameraX() {
			return context.camera().getPosition().x;
		}

		@Override
		public double cameraY() {
			return context.camera().getPosition().y;
		}

		@Override
		public double cameraZ() {
			return context.camera().getPosition().z;
		}
	}
}
