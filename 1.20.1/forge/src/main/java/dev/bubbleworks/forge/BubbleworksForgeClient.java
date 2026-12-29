package dev.bubbleworks.forge;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;

import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.client.BubbleRenderer;
import dev.bubbleworks.client.BubbleworksClient;
import dev.bubbleworks.client.MechanicalBubblerRenderer;
import net.createmod.catnip.platform.ForgeCatnipServices;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

class BubbleworksForgeClient {

	static void init(IEventBus modBus) {
		BubbleworksClient.registerModels();
		modBus.addListener(BubbleworksForgeClient::registerRenderers);
		modBus.addListener(BubbleworksForgeClient::clientSetup);
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerEntityRenderer(BubbleRegistry.BUBBLE.get(), BubbleRenderer::new);
		event.registerBlockEntityRenderer(BubbleRegistry.MECHANICAL_BUBBLER_BE.get(), BubblerRenderer::new);
	}

	private static void clientSetup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			BubbleworksClient.setup();
			BubbleworksClient.setupRendering();
			ItemBlockRenderTypes.setRenderLayer(BubbleRegistry.SOAP.get(), RenderType.translucent());
			ItemBlockRenderTypes.setRenderLayer(BubbleRegistry.FLOWING_SOAP.get(), RenderType.translucent());
		});
	}

	private static class BubblerRenderer extends MechanicalBubblerRenderer {

		BubblerRenderer(BlockEntityRendererProvider.Context context) {
			super(context);
		}

		@Override
		protected void renderFluid(TankSegment tank, float min, float max, float height, PoseStack ms,
			MultiBufferSource buffer, int light) {
			ForgeCatnipServices.FLUID_RENDERER.renderFluidBox(tank.getRenderedFluid(), min, min, min, max, height, max,
				buffer, ms, light, false, false);
		}
	}
}
