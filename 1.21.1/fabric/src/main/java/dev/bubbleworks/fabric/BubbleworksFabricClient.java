package dev.bubbleworks.fabric;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import com.simibubi.create.foundation.fluid.FluidRenderer;
import com.simibubi.create.infrastructure.fabric.transfer.fluid.FluidStack;

import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.client.BubbleRenderer;
import dev.bubbleworks.client.BubbleworksClient;
import dev.bubbleworks.client.MechanicalBubblerRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class BubbleworksFabricClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		BubbleworksClient.registerModels();
		BubbleworksClient.setup();
		ClientLifecycleEvents.CLIENT_STARTED.register(BubbleworksFabricClient::drawFilmLast);
		EntityRendererRegistry.register(BubbleRegistry.BUBBLE.get(), BubbleRenderer::new);
		BlockEntityRenderers.register(BubbleRegistry.MECHANICAL_BUBBLER_BE.get(), BubblerRenderer::new);
		FluidRenderHandlerRegistry.INSTANCE.register(BubbleRegistry.SOAP.get(), BubbleRegistry.FLOWING_SOAP.get(),
			new SimpleFluidRenderHandler(BubbleworksClient.SOAP_STILL, BubbleworksClient.SOAP_FLOW));
		BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), BubbleRegistry.SOAP.get(),
			BubbleRegistry.FLOWING_SOAP.get());
	}

	/** Gives the film the fixed buffer that {@link BubbleRenderer#FILM} asks for. */
	private static void drawFilmLast(Minecraft game) {
		game.renderBuffers()
			.bufferSource().fixedBuffers.put(BubbleRenderer.FILM, new ByteBufferBuilder(BubbleRenderer.FILM.bufferSize()));
	}

	private static class BubblerRenderer extends MechanicalBubblerRenderer {

		BubblerRenderer(BlockEntityRendererProvider.Context context) {
			super(context);
		}

		@Override
		protected void renderFluid(TankSegment tank, float min, float max, float height, PoseStack ms,
			MultiBufferSource buffer, int light) {
			FluidStack fluid = tank.getRenderedFluid();
			FluidRenderer.renderFluidBox(fluid.getFluid(), fluid.getAmount(), min, min, min, max, height, max, buffer, ms,
				light, false, false, fluid.getComponentsPatch());
		}
	}
}
