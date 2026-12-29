package dev.bubbleworks.client;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.AllFluidConfigs;
import com.zurrtum.create.client.catnip.lang.FontHelper;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.audio.KineticAudioBehaviour;
import com.zurrtum.create.client.foundation.item.ItemDescription;
import com.zurrtum.create.client.foundation.item.KineticStats;
import com.zurrtum.create.client.foundation.item.TooltipModifier;
import com.zurrtum.create.client.ponder.foundation.PonderIndex;

import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.client.ponder.BubblePonderPlugin;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.item.Item;

public class BubbleworksClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		BubblePartialModels.init();
		BlockEntityRendererRegistry.register(BubbleRegistry.MECHANICAL_BUBBLER_BE, MechanicalBubblerRenderer::new);
		EntityRenderers.register(BubbleRegistry.BUBBLE, BubbleRenderer::new);

		// In this version of Create, these parts of a block entity exist on the client only
		BlockEntityBehaviour.addClient(BubbleRegistry.MECHANICAL_BUBBLER_BE, KineticAudioBehaviour::new);
		BlockEntityBehaviour.addClient(BubbleRegistry.MECHANICAL_BUBBLER_BE, MechanicalBubblerTooltip::new);

		// Uses the textures block/soap_still and block/soap_flow
		AllFluidConfigs.model(BubbleRegistry.SOAP);

		Item bubbler = BubbleRegistry.MECHANICAL_BUBBLER_ITEM;
		TooltipModifier.REGISTRY.register(bubbler,
			new ItemDescription.Modifier(bubbler, FontHelper.Palette.STANDARD_CREATE)
				.andThen(TooltipModifier.mapNull(KineticStats.create(bubbler))));

		PonderIndex.addPlugin(new BubblePonderPlugin());
	}
}
