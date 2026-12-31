package dev.bubbleworks.neoforge;

import java.util.ArrayList;
import java.util.List;

import dev.bubbleworks.Bubbleworks;
import dev.bubbleworks.MechanicalBubblerBlockEntity;
import dev.bubbleworks.client.MechanicalBubblerRenderer;
import net.createmod.catnip.api.client.render.FluidRenderHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.fluids.FluidStack;

/** Draws through the models of the game itself, as Create: Adapted does for its own machines. */
class NeoForgeBubblerRenderer extends MechanicalBubblerRenderer {

	private static final StandaloneModelKey<BlockStateModelPart> WAND_WHEEL =
		new StandaloneModelKey<>(() -> Bubbleworks.ID + ":wand_wheel");

	private final ModelManager models = Minecraft.getInstance()
		.getModelManager();

	NeoForgeBubblerRenderer(BlockEntityRendererProvider.Context context) {
	}

	static void registerModel(ModelEvent.RegisterStandalone event) {
		event.register(WAND_WHEEL, SimpleUnbakedStandaloneModel
			.simpleModelWrapper(Bubbleworks.asResource("block/mechanical_bubbler/wand_wheel")));
	}

	@Override
	protected Part shaft(MechanicalBubblerBlockEntity be, BlockState shaft, int light) {
		List<BlockStateModelPart> parts = new ArrayList<>();
		models.getBlockStateModelSet()
			.get(shaft)
			.collectParts(RandomSource.create(42), parts);
		return part(parts, light);
	}

	@Override
	protected Part wheel(MechanicalBubblerBlockEntity be, int light) {
		BlockStateModelPart wheel = models.getStandaloneModel(WAND_WHEEL);
		return part(wheel == null ? List.of() : List.of(wheel), light);
	}

	private static Part part(List<BlockStateModelPart> parts, int light) {
		return (ms, collector) -> collector.submitBlockModel(ms, RenderTypes.cutoutMovingBlock(), parts,
			BlockModelRenderState.EMPTY_TINTS, light, OverlayTexture.NO_OVERLAY, 0);
	}

	@Override
	protected Part soap(MechanicalBubblerBlockEntity be, float height, int light) {
		FluidStack fluid = be.tank.getPrimaryTank()
			.getRenderedFluid()
			.copy();
		return (ms, collector) -> FluidRenderHelper.submitFluidBox(collector, fluid, FLUID_MIN, FLUID_MIN, FLUID_MIN,
			FLUID_MAX, height, FLUID_MAX, ms, light, false, false);
	}
}
