package dev.bubbleworks.neoforge;

import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.Bubbleworks;
import dev.bubbleworks.client.BubbleRenderer;
import dev.bubbleworks.client.BubbleworksClient;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;

@Mod(value = Bubbleworks.ID, dist = Dist.CLIENT)
public class BubbleworksNeoForgeClient {

	public BubbleworksNeoForgeClient(IEventBus modBus) {
		modBus.addListener(NeoForgeBubblerRenderer::registerModel);
		modBus.addListener(BubbleworksNeoForgeClient::clientSetup);
		modBus.addListener(BubbleworksNeoForgeClient::registerRenderers);
		modBus.addListener(BubbleworksNeoForgeClient::registerFluidModels);
	}

	private static void clientSetup(FMLClientSetupEvent event) {
		event.enqueueWork(BubbleworksClient::setup);
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(BubbleRegistry.MECHANICAL_BUBBLER_BE.get(), NeoForgeBubblerRenderer::new);
		event.registerEntityRenderer(BubbleRegistry.BUBBLE.get(), BubbleRenderer::new);
	}

	private static void registerFluidModels(RegisterFluidModelsEvent event) {
		event.register(new FluidModel.Unbaked(new Material(Bubbleworks.asResource("block/soap_still")),
			new Material(Bubbleworks.asResource("block/soap_flow")), null, null), BubbleRegistry.SOAP.get(),
			BubbleRegistry.FLOWING_SOAP.get());
	}
}
