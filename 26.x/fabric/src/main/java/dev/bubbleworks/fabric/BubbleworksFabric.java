package dev.bubbleworks.fabric;

import com.zurrtum.create.AllFluidItemInventory;
import com.zurrtum.create.infrastructure.fluids.BucketFluidInventory;

import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.Bubbleworks;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

public class BubbleworksFabric implements ModInitializer {

	@Override
	public void onInitialize() {
		Bubbleworks.register();
		Bubbleworks.setup();
		// Lets Create's machines empty and fill the bucket
		AllFluidItemInventory.ALL.put(BubbleRegistry.SOAP_BUCKET.get(),
			new AllFluidItemInventory.Entry(BucketFluidInventory::new));
		CreativeModeTabEvents.modifyOutputEvent(Bubbleworks.CREATIVE_TAB)
			.register(output -> Bubbleworks.fillCreativeTab(output::accept));
	}
}
