package dev.bubbleworks.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import dev.bubbleworks.MechanicalBubblerBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Always draws everything here, as there is no Flywheel visual for this block. The ports of Create have different ways
 * to draw a model, so each loader has its own version of this.
 */
public abstract class MechanicalBubblerRenderer
	implements BlockEntityRenderer<MechanicalBubblerBlockEntity, MechanicalBubblerRenderer.State> {

	protected static final float FLUID_MIN = 2 / 16f;
	protected static final float FLUID_MAX = 14 / 16f;
	private static final float FLUID_HEIGHT = 7 / 16f;

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(MechanicalBubblerBlockEntity be, State state, float partialTicks, Vec3 camera,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, camera, breaking);
		state.axis = KineticBlockEntityRenderer.getRotationAxisOf(be);
		state.angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), state.axis);
		state.shaft = shaft(be, KineticBlockEntityRenderer.shaft(state.axis), state.lightCoords);
		state.wheel = wheel(be, state.lightCoords);

		float level = be.tank.getPrimaryTank()
			.getFluidLevel()
			.getValue(partialTicks);
		state.soap = be.tank.getPrimaryTank()
			.getRenderedFluid()
			.isEmpty() || level < 1 / 64f ? null : soap(be, FLUID_MIN + FLUID_HEIGHT * level, state.lightCoords);
	}

	protected abstract Part shaft(MechanicalBubblerBlockEntity be, BlockState shaft, int light);

	/** The wheel of wand loops inside the machine. Modelled to spin around the X axis. */
	protected abstract Part wheel(MechanicalBubblerBlockEntity be, int light);

	/** The fluid that the tank shows, in a box from {@link #FLUID_MIN} to {@link #FLUID_MAX}, up to this height. */
	protected abstract Part soap(MechanicalBubblerBlockEntity be, float height, int light);

	@Override
	public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		ms.pushPose();
		ms.rotateAround((state.axis == Direction.Axis.X ? Axis.XP : Axis.ZP).rotation(state.angle), .5f, .5f, .5f);
		state.shaft.submit(ms, collector);
		if (state.axis == Direction.Axis.Z)
			ms.rotateAround(Axis.YP.rotationDegrees(90), .5f, .5f, .5f);
		state.wheel.submit(ms, collector);
		ms.popPose();

		if (state.soap != null)
			state.soap.submit(ms, collector);
	}

	protected interface Part {
		void submit(PoseStack ms, SubmitNodeCollector collector);
	}

	public static class State extends BlockEntityRenderState {
		private Direction.Axis axis;
		private float angle;
		private Part shaft;
		private Part wheel;
		private @Nullable Part soap;
	}
}
