package dev.bubbleworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;

import dev.bubbleworks.MechanicalBubblerBlockEntity;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction.Axis;
import net.neoforged.neoforge.fluids.FluidStack;

public class MechanicalBubblerRenderer extends KineticBlockEntityRenderer<MechanicalBubblerBlockEntity> {

	private static final float FLUID_MIN = 2 / 16f;
	private static final float FLUID_MAX = 14 / 16f;
	private static final float FLUID_HEIGHT = 7 / 16f;

	public MechanicalBubblerRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	/** Always draws everything here, as there is no Flywheel visual for this block. */
	@Override
	protected void renderSafe(MechanicalBubblerBlockEntity be, float partialTicks, PoseStack ms,
		MultiBufferSource buffer, int light, int overlay) {
		Axis axis = getRotationAxisOf(be);
		renderRotatingKineticBlock(be, shaft(axis), ms, buffer.getBuffer(RenderType.solid()), light);

		VertexConsumer cutout = buffer.getBuffer(RenderType.cutoutMipped());
		SuperByteBuffer wheel = CachedBuffers.partial(BubblePartialModels.WAND_WHEEL, be.getBlockState());
		standardKineticRotationTransform(wheel, be, light);
		if (axis == Axis.Z)
			wheel.rotateYCenteredDegrees(90);
		wheel.renderInto(ms, cutout);

		renderSoap(be, partialTicks, ms, buffer, light);
	}

	private void renderSoap(MechanicalBubblerBlockEntity be, float partialTicks, PoseStack ms,
		MultiBufferSource buffer, int light) {
		TankSegment soap = be.tank.getPrimaryTank();
		FluidStack fluid = soap.getRenderedFluid();
		float level = soap.getFluidLevel()
			.getValue(partialTicks);
		if (fluid.isEmpty() || level < 1 / 64f)
			return;

		NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid, FLUID_MIN, FLUID_MIN, FLUID_MIN, FLUID_MAX,
			FLUID_MIN + FLUID_HEIGHT * level, FLUID_MAX, buffer, ms, light, false, false);
	}
}
