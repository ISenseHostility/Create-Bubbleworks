package dev.bubbleworks.forge;

import dev.bubbleworks.Bubbleworks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(Bubbleworks.ID)
public class BubbleworksForge {

	public BubbleworksForge() {
		IEventBus modBus = FMLJavaModLoadingContext.get()
			.getModEventBus();
		Bubbleworks.register();
		ForgePlatform.init(modBus);
		modBus.addListener(BubbleworksForge::commonSetup);
		modBus.addListener(BubbleworksForge::fillCreativeTab);
		if (FMLEnvironment.dist == Dist.CLIENT)
			BubbleworksForgeClient.init(modBus);
	}

	private static void commonSetup(FMLCommonSetupEvent event) {
		event.enqueueWork(Bubbleworks::setup);
	}

	private static void fillCreativeTab(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey()
			.equals(Bubbleworks.CREATIVE_TAB))
			Bubbleworks.fillCreativeTab(event::accept);
	}
}
