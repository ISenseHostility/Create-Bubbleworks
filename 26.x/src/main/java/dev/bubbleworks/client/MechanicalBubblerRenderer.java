package dev.bubbleworks.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper.FluidRenderState;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import com.zurrtum.create.infrastructure.fluids.FluidStack;

import dev.bubbleworks.MechanicalBubblerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** Always draws everything here, as there is no Flywheel visual for this block. */
public class MechanicalBubblerRenderer
	implements BlockEntityRenderer<MechanicalBubblerBlockEntity, MechanicalBubblerRenderer.State> {

	private static final float FLUID_MIN = 2 / 16f;
	private static final float FLUID_MAX = 14 / 16f;
	private static final float FLUID_HEIGHT = 7 / 16f;

	public MechanicalBubblerRenderer(BlockEntityRendererProvider.Context context) {
	}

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

		int color = KineticBlockEntityRenderer.getTintColor(be);
		state.shaft = extract(CachedBuffers.block(KineticBlockEntityRenderer.KINETIC_BLOCK,
			KineticBlockEntityRenderer.shaft(state.axis)), be, state, color);
		state.wheel = extract(CachedBuffers.partial(BubblePartialModels.WAND_WHEEL, be.getBlockState()), be, state,
			color);
		state.soap = extractSoap(be, state, partialTicks);
	}

	private static SuperByteBufferRenderState extract(SuperByteBuffer model, MechanicalBubblerBlockEntity be,
		State state, int color) {
		return model.cardinalLighting(be.getLevel())
			.light(state.lightCoords)
			.color(color)
			.extractRenderState();
	}

	private static @Nullable FluidRenderState extractSoap(MechanicalBubblerBlockEntity be, State state,
		float partialTicks) {
		TankSegment soap = be.tank.getPrimaryTank();
		FluidStack fluid = soap.getRenderedFluid();
		float level = soap.getFluidLevel()
			.getValue(partialTicks);
		if (fluid.isEmpty() || level < 1 / 64f)
			return null;
		return FluidRenderHelper.extractFluidRenderState((BlockAndTintGetter) be.getLevel(), state.blockPos,
			Minecraft.getInstance()
				.getModelManager()
				.getFluidStateModelSet(),
			fluid.getFluid(), fluid.getComponentChanges(), FLUID_MIN, FLUID_MIN, FLUID_MIN, FLUID_MAX,
			FLUID_MIN + FLUID_HEIGHT * level, FLUID_MAX, state.lightCoords, false, false);
	}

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

	public static class State extends BlockEntityRenderState {
		private Direction.Axis axis;
		private float angle;
		private SuperByteBufferRenderState shaft;
		private SuperByteBufferRenderState wheel;
		private @Nullable FluidRenderState soap;
	}
}
