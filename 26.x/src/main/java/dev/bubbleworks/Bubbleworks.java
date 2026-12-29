package dev.bubbleworks;

import com.zurrtum.create.AllCreativeModeTabs;
import com.zurrtum.create.api.stress.BlockStressValues;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DispensibleContainerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;

public class Bubbleworks implements ModInitializer {

	public static final String ID = "bubbleworks";

	/** Stress units used per RPM. */
	private static final double BUBBLER_STRESS_IMPACT = 2;

	@Override
	public void onInitialize() {
		BubbleRegistry.register();
		BlockStressValues.IMPACTS.register(BubbleRegistry.MECHANICAL_BUBBLER, () -> BUBBLER_STRESS_IMPACT);
		DispenserBlock.registerBehavior(BubbleRegistry.SOAP_BUCKET, EMPTY_BUCKET);
		CreativeModeTabEvents.modifyOutputEvent(AllCreativeModeTabs.BASE_GROUP)
			.register(output -> {
				output.accept(BubbleRegistry.MECHANICAL_BUBBLER_ITEM);
				output.accept(BubbleRegistry.SOAP_BUCKET);
			});
	}

	public static Identifier asResource(String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	/** Same as what vanilla does for its own full buckets. */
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
