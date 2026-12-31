package dev.bubbleworks.fabric;

import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.infrastructure.fluids.FluidStack;

import dev.bubbleworks.MechanicalBubblerBlockEntity;
import dev.bubbleworks.client.MechanicalBubblerRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

class FabricBubblerRenderer extends MechanicalBubblerRenderer {

	FabricBubblerRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	protected Part shaft(MechanicalBubblerBlockEntity be, BlockState shaft, int light) {
		return part(be, CachedBuffers.block(KineticBlockEntityRenderer.KINETIC_BLOCK, shaft), light);
	}

	@Override
	protected Part wheel(MechanicalBubblerBlockEntity be, int light) {
		return part(be, CachedBuffers.partial(BubblePartialModels.WAND_WHEEL, be.getBlockState()), light);
	}

	private static Part part(MechanicalBubblerBlockEntity be, SuperByteBuffer model, int light) {
		return model.cardinalLighting(be.getLevel())
			.light(light)
			.color(KineticBlockEntityRenderer.getTintColor(be))
			.extractRenderState()::submit;
	}

	@Override
	protected Part soap(MechanicalBubblerBlockEntity be, float height, int light) {
		FluidStack fluid = be.tank.getPrimaryTank()
			.getRenderedFluid();
		return FluidRenderHelper.extractFluidRenderState((BlockAndTintGetter) be.getLevel(), be.getBlockPos(),
			Minecraft.getInstance()
				.getModelManager()
				.getFluidStateModelSet(),
			fluid.getFluid(), fluid.getComponentChanges(), FLUID_MIN, FLUID_MIN, FLUID_MIN, FLUID_MAX, height,
			FLUID_MAX, light, false, false)::submit;
	}
}
