package dev.bubbleworks.client;

import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;

import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.Bubbleworks;
import dev.bubbleworks.client.ponder.BubblePonderPlugin;
import net.createmod.catnip.lang.FontHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** The client's side of setting up the mod, as far as both loaders share it. */
public class BubbleworksClient {

	public static final ResourceLocation SOAP_STILL = Bubbleworks.asResource("block/soap_still");
	public static final ResourceLocation SOAP_FLOW = Bubbleworks.asResource("block/soap_flow");

	/** To be called before the game loads its models. */
	public static void registerModels() {
		BubblePartialModels.init();
	}

	/** To be called once everything is registered. */
	public static void setup() {
		Item bubbler = BubbleRegistry.MECHANICAL_BUBBLER_ITEM.get();
		TooltipModifier.REGISTRY.register(bubbler,
			new ItemDescription.Modifier(bubbler, FontHelper.Palette.STANDARD_CREATE)
				.andThen(TooltipModifier.mapNull(KineticStats.create(bubbler))));
		Item catcher = BubbleRegistry.BUBBLE_CATCHER_ITEM.get();
		TooltipModifier.REGISTRY.register(catcher,
			new ItemDescription.Modifier(catcher, FontHelper.Palette.STANDARD_CREATE));

		PonderIndex.addPlugin(new BubblePonderPlugin());
	}

	/** To be called once the game has set up its rendering. */
	public static void setupRendering() {
		BubbleRenderer.drawFilmLast();
	}
}
