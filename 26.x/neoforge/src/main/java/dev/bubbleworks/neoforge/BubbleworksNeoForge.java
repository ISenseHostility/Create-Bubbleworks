package dev.bubbleworks.neoforge;

import dev.bubbleworks.BubbleRegistry;
import dev.bubbleworks.Bubbleworks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@Mod(Bubbleworks.ID)
public class BubbleworksNeoForge {

	public BubbleworksNeoForge(IEventBus modBus) {
		Bubbleworks.register();
		NeoForgePlatform.init(modBus);
		modBus.addListener(BubbleworksNeoForge::commonSetup);
		modBus.addListener(BubbleworksNeoForge::registerCapabilities);
		modBus.addListener(BubbleworksNeoForge::fillCreativeTab);
	}

	private static void commonSetup(FMLCommonSetupEvent event) {
		event.enqueueWork(Bubbleworks::setup);
	}

	private static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.Item.BLOCK, BubbleRegistry.MECHANICAL_BUBBLER_BE.get(),
			(be, side) -> ((NeoForgeBubblerBlockEntity) be).itemInput);
		event.registerBlockEntity(Capabilities.Fluid.BLOCK, BubbleRegistry.MECHANICAL_BUBBLER_BE.get(),
			(be, side) -> ((NeoForgeBubblerBlockEntity) be).soapTank);
	}

	private static void fillCreativeTab(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey()
			.equals(Bubbleworks.CREATIVE_TAB))
			Bubbleworks.fillCreativeTab(event::accept);
	}
}
