package dev.bubbleworks.fabric;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.AllFluidConfigs;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.audio.KineticAudioBehaviour;

import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.client.BubbleRenderer;
import dev.bubbleworks.client.BubbleworksClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class BubbleworksFabricClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		BubblePartialModels.init();
		BubbleworksClient.setup();
		BlockEntityRendererRegistry.register(BubbleRegistry.MECHANICAL_BUBBLER_BE.get(), FabricBubblerRenderer::new);
		EntityRenderers.register(BubbleRegistry.BUBBLE.get(), BubbleRenderer::new);

		// In this port of Create, these parts of a block entity exist on the client only
		BlockEntityBehaviour.addClient(BubbleRegistry.MECHANICAL_BUBBLER_BE.get(), KineticAudioBehaviour::new);
		BlockEntityBehaviour.addClient(BubbleRegistry.MECHANICAL_BUBBLER_BE.get(), MechanicalBubblerTooltip::new);
		BlockEntityBehaviour.addClient(BubbleRegistry.BUBBLE_CATCHER_BE.get(), BubbleCatcherTooltip::new);

		// Uses the textures block/soap_still and block/soap_flow
		AllFluidConfigs.model(BubbleRegistry.SOAP.get());
	}
}
