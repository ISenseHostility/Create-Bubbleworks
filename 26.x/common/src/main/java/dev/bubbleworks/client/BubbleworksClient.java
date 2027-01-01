package dev.bubbleworks.client;

import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;

import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.client.ponder.BubblePonderPlugin;
import net.createmod.catnip.api.client.lang.FontHelper;
import net.createmod.ponder.api.client.PonderIndex;
import net.minecraft.world.item.Item;

/** The client's side of setting up the mod, as far as both loaders share it. */
public class BubbleworksClient {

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

	private BubbleworksClient() {
	}
}
