package dev.bubbleworks.neoforge;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;

import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.Bubbleworks;
import dev.bubbleworks.client.BubbleRenderer;
import dev.bubbleworks.client.BubbleworksClient;
import dev.bubbleworks.client.MechanicalBubblerRenderer;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@Mod(value = Bubbleworks.ID, dist = Dist.CLIENT)
public class BubbleworksNeoForgeClient {

	public BubbleworksNeoForgeClient(IEventBus modBus) {
		BubbleworksClient.registerModels();
		modBus.addListener(BubbleworksNeoForgeClient::clientSetup);
		modBus.addListener(BubbleworksNeoForgeClient::registerRenderers);
		modBus.addListener(BubbleworksNeoForgeClient::registerRenderBuffers);
		modBus.addListener(BubbleworksNeoForgeClient::registerExtensions);
	}

	private static void clientSetup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			BubbleworksClient.setup();
			ItemBlockRenderTypes.setRenderLayer(BubbleRegistry.SOAP.get(), RenderType.translucent());
			ItemBlockRenderTypes.setRenderLayer(BubbleRegistry.FLOWING_SOAP.get(), RenderType.translucent());
		});
	}

	private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(BubbleRegistry.MECHANICAL_BUBBLER_BE.get(), BubblerRenderer::new);
		event.registerEntityRenderer(BubbleRegistry.BUBBLE.get(), BubbleRenderer::new);
	}

	private static void registerRenderBuffers(RegisterRenderBuffersEvent event) {
		event.registerRenderBuffer(BubbleRenderer.FILM);
	}

	private static void registerExtensions(RegisterClientExtensionsEvent event) {
		event.registerFluidType(new IClientFluidTypeExtensions() {
			@Override
			public ResourceLocation getStillTexture() {
				return BubbleworksClient.SOAP_STILL;
			}

			@Override
			public ResourceLocation getFlowingTexture() {
				return BubbleworksClient.SOAP_FLOW;
			}
		}, NeoForgePlatform.SOAP_TYPE.get());
	}

	private static class BubblerRenderer extends MechanicalBubblerRenderer {

		BubblerRenderer(BlockEntityRendererProvider.Context context) {
			super(context);
		}

		@Override
		protected void renderFluid(TankSegment tank, float min, float max, float height, PoseStack ms,
			MultiBufferSource buffer, int light) {
			NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(tank.getRenderedFluid(), min, min, min, max, height, max,
				buffer, ms, light, false, false);
		}
	}
}
