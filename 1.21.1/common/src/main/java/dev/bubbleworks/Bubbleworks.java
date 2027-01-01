package dev.bubbleworks;

import java.util.function.Consumer;

import com.simibubi.create.api.stress.BlockStressValues;

import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DispensibleContainerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.DispenserBlock;

/** The parts of setting up the mod that both loaders share. */
public class Bubbleworks {

	public static final String ID = "bubbleworks";

	/** Create's main tab, by name, because looking it up in Create would load its tabs too early. */
	public static final ResourceKey<CreativeModeTab> CREATIVE_TAB =
		ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.fromNamespaceAndPath("create", "base"));

	/** Stress units used per RPM. */
	private static final double BUBBLER_STRESS_IMPACT = 2;

	public static ResourceLocation asResource(String path) {
		return ResourceLocation.fromNamespaceAndPath(ID, path);
	}

	public static void register() {
		BubbleRegistry.register();
	}

	/** To be called once everything is registered. */
	public static void setup() {
		BlockStressValues.IMPACTS.register(BubbleRegistry.MECHANICAL_BUBBLER.get(), () -> BUBBLER_STRESS_IMPACT);
		DispenserBlock.registerBehavior(BubbleRegistry.SOAP_BUCKET.get(), EMPTY_BUCKET);
	}

	public static void fillCreativeTab(Consumer<ItemLike> tab) {
		tab.accept(BubbleRegistry.MECHANICAL_BUBBLER_ITEM.get());
		tab.accept(BubbleRegistry.BUBBLE_CATCHER_ITEM.get());
		tab.accept(BubbleRegistry.SOAP_BUCKET.get());
	}

	/** Lets dispensers place soap, like they do for water and lava buckets. */
	private static final DispenseItemBehavior EMPTY_BUCKET = new DefaultDispenseItemBehavior() {
		@Override
		protected ItemStack execute(BlockSource source, ItemStack stack) {
			var target = source.pos()
				.relative(source.state()
					.getValue(DispenserBlock.FACING));
			var bucket = (DispensibleContainerItem) stack.getItem();
			if (!bucket.emptyContents(null, source.level(), target, null))
				return super.execute(source, stack);
			bucket.checkExtraContent(null, source.level(), stack, target);
			return consumeWithRemainder(source, stack, new ItemStack(Items.BUCKET));
		}
	};
}
