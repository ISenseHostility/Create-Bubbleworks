package dev.bubbleworks;

import com.simibubi.create.AllCreativeModeTabs;
import com.simibubi.create.api.stress.BlockStressValues;

import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DispensibleContainerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@Mod(Bubbleworks.ID)
public class Bubbleworks {

	public static final String ID = "bubbleworks";

	/** Stress units used per RPM. */
	private static final double BUBBLER_STRESS_IMPACT = 2;

	public Bubbleworks(IEventBus modBus) {
		BubbleRegistry.register(modBus);
		modBus.addListener(Bubbleworks::commonSetup);
		modBus.addListener(Bubbleworks::registerCapabilities);
		modBus.addListener(Bubbleworks::fillCreativeTab);
	}

	public static ResourceLocation asResource(String path) {
		return ResourceLocation.fromNamespaceAndPath(ID, path);
	}

	private static void commonSetup(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> {
			BlockStressValues.IMPACTS.register(BubbleRegistry.MECHANICAL_BUBBLER.get(), () -> BUBBLER_STRESS_IMPACT);
			DispenserBlock.registerBehavior(BubbleRegistry.SOAP_BUCKET.get(), EMPTY_BUCKET);
		});
	}

	private static void registerCapabilities(RegisterCapabilitiesEvent event) {
		MechanicalBubblerBlockEntity.registerCapabilities(event);
	}

	private static void fillCreativeTab(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() != AllCreativeModeTabs.BASE_CREATIVE_TAB.getKey())
			return;
		event.accept(BubbleRegistry.MECHANICAL_BUBBLER_ITEM);
		event.accept(BubbleRegistry.SOAP_BUCKET);
	}

	/** Lets dispensers place soap, like they do for water and lava buckets. */
	private static final DispenseItemBehavior EMPTY_BUCKET = new DefaultDispenseItemBehavior() {
		@Override
		protected ItemStack execute(BlockSource source, ItemStack stack) {
			var target = source.pos()
				.relative(source.state()
					.getValue(DispenserBlock.FACING));
			var bucket = (DispensibleContainerItem) stack.getItem();
			if (!bucket.emptyContents(null, source.level(), target, null, stack))
				return super.execute(source, stack);
			bucket.checkExtraContent(null, source.level(), stack, target);
			return consumeWithRemainder(source, stack, new ItemStack(Items.BUCKET));
		}
	};
}
