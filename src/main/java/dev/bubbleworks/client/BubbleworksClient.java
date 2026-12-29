package dev.bubbleworks.client;

import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;

import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.Bubbleworks;
import dev.bubbleworks.client.ponder.BubblePonderPlugin;
import net.createmod.catnip.lang.FontHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@Mod(value = Bubbleworks.ID, dist = Dist.CLIENT)
public class BubbleworksClient {

	private static final ResourceLocation SOAP_STILL = Bubbleworks.asResource("block/soap_still");
	private static final ResourceLocation SOAP_FLOW = Bubbleworks.asResource("block/soap_flow");

	public BubbleworksClient(IEventBus modBus) {
		BubblePartialModels.init();
		modBus.addListener(BubbleworksClient::clientSetup);
		modBus.addListener(BubbleworksClient::registerRenderers);
		modBus.addListener(BubbleworksClient::registerRenderBuffers);
		modBus.addListener(BubbleworksClient::registerExtensions);
	}

	private static void clientSetup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			ItemBlockRenderTypes.setRenderLayer(BubbleRegistry.SOAP.get(), RenderType.translucent());
			ItemBlockRenderTypes.setRenderLayer(BubbleRegistry.FLOWING_SOAP.get(), RenderType.translucent());

			Item bubbler = BubbleRegistry.MECHANICAL_BUBBLER_ITEM.get();
			TooltipModifier.REGISTRY.register(bubbler,
				new ItemDescription.Modifier(bubbler, FontHelper.Palette.STANDARD_CREATE)
					.andThen(TooltipModifier.mapNull(KineticStats.create(bubbler))));

			PonderIndex.addPlugin(new BubblePonderPlugin());
		});
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(BubbleRegistry.MECHANICAL_BUBBLER_BE.get(), MechanicalBubblerRenderer::new);
		event.registerEntityRenderer(BubbleRegistry.BUBBLE.get(), BubbleRenderer::new);
	}

	private static void registerRenderBuffers(RegisterRenderBuffersEvent event) {
		event.registerRenderBuffer(BubbleRenderer.FILM);
	}

	private static void registerExtensions(RegisterClientExtensionsEvent event) {
		event.registerFluidType(new IClientFluidTypeExtensions() {
			@Override
			public ResourceLocation getStillTexture() {
				return SOAP_STILL;
			}

			@Override
			public ResourceLocation getFlowingTexture() {
				return SOAP_FLOW;
			}
		}, BubbleRegistry.SOAP_TYPE.get());
	}
}
