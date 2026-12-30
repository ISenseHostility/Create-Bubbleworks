package dev.bubbleworks.fabric;

import dev.bubbleworks.Bubbleworks;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;

public class BubbleworksFabric implements ModInitializer {

	@Override
	public void onInitialize() {
		Bubbleworks.register();
		Bubbleworks.setup();
		ItemGroupEvents.modifyEntriesEvent(Bubbleworks.CREATIVE_TAB)
			.register(entries -> Bubbleworks.fillCreativeTab(entries::accept));
	}
}
