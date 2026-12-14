package ru.testylemonad.wayline.compat;

import java.util.function.Consumer;

import com.mojang.blaze3d.vertex.PoseStack;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

/** Fabric's level render events for Minecraft 26.1.2, adapted to {@link LevelDraw}. */
public final class VersionedLevelRender {
	private VersionedLevelRender() {
	}

	/** Runs {@code listener} while the frame collects the geometry it draws. */
	public static void collectSubmits(Consumer<LevelDraw> listener) {
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> listener.accept(new Draw(context)));
	}

	private record Draw(LevelRenderContext context) implements LevelDraw {
		@Override
		public PoseStack poseStack() {
			return context.poseStack();
		}

		@Override
		public void submitCustomGeometry(PoseStack poseStack, RenderType renderType,
				SubmitNodeCollector.CustomGeometryRenderer renderer) {
			context.submitNodeCollector().submitCustomGeometry(poseStack, renderType, renderer);
		}

		@Override
		public double cameraX() {
			return context.levelState().cameraRenderState.pos.x;
		}

		@Override
		public double cameraY() {
			return context.levelState().cameraRenderState.pos.y;
		}

		@Override
		public double cameraZ() {
			return context.levelState().cameraRenderState.pos.z;
		}
	}
}
