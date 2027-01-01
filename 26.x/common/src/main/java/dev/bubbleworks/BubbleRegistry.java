package dev.bubbleworks;

import java.util.function.Supplier;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;

public class BubbleRegistry {

	// The order matters on Fabric, where everything is created on the spot

	// Mechanical Bubbler

	public static final Supplier<MechanicalBubblerBlock> MECHANICAL_BUBBLER =
		Platform.INSTANCE.register(BuiltInRegistries.BLOCK, "mechanical_bubbler",
			key -> Platform.INSTANCE.createBubblerBlock(BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_ORANGE)
				.strength(1.5f, 6)
				.sound(SoundType.COPPER)
				.noOcclusion()
				.isRedstoneConductor((state, level, pos) -> false)
				.setId(key)));

	public static final Supplier<BlockItem> MECHANICAL_BUBBLER_ITEM =
		Platform.INSTANCE.register(BuiltInRegistries.ITEM, "mechanical_bubbler",
			key -> new BlockItem(MECHANICAL_BUBBLER.get(), new Item.Properties()
				.setId(key)
				.useBlockDescriptionPrefix()));

	public static final Supplier<BlockEntityType<MechanicalBubblerBlockEntity>> MECHANICAL_BUBBLER_BE =
		Platform.INSTANCE.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, "mechanical_bubbler",
			key -> Platform.INSTANCE.createType(Platform.INSTANCE::createBubbler, MECHANICAL_BUBBLER.get()));

	// Bubble

	public static final Supplier<EntityType<BubbleEntity>> BUBBLE =
		Platform.INSTANCE.register(BuiltInRegistries.ENTITY_TYPE, "bubble",
			key -> EntityType.Builder.<BubbleEntity>of(BubbleEntity::new, MobCategory.MISC)
				.sized(BubbleEntity.ITEM_BUBBLE_SIZE, BubbleEntity.ITEM_BUBBLE_SIZE)
				.clientTrackingRange(6)
				.updateInterval(2)
				.build(key));

	// Soap

	public static final Supplier<FlowingFluid> SOAP =
		Platform.INSTANCE.register(BuiltInRegistries.FLUID, "soap", key -> Platform.INSTANCE.createSoap(true));

	public static final Supplier<FlowingFluid> FLOWING_SOAP =
		Platform.INSTANCE.register(BuiltInRegistries.FLUID, "flowing_soap", key -> Platform.INSTANCE.createSoap(false));

	public static final Supplier<LiquidBlock> SOAP_BLOCK =
		Platform.INSTANCE.register(BuiltInRegistries.BLOCK, "soap",
			key -> Platform.INSTANCE.createSoapBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
				.mapColor(MapColor.COLOR_PINK)
				.setId(key)));

	public static final Supplier<BucketItem> SOAP_BUCKET =
		Platform.INSTANCE.register(BuiltInRegistries.ITEM, "soap_bucket",
			key -> new BucketItem(SOAP.get(), new Item.Properties()
				.craftRemainder(Items.BUCKET)
				.stacksTo(1)
				.setId(key)));

	// Bubble Catcher. New things go last, so that Forge can give everything in older worlds the same number as before

	public static final Supplier<BubbleCatcherBlock> BUBBLE_CATCHER =
		Platform.INSTANCE.register(BuiltInRegistries.BLOCK, "bubble_catcher",
			key -> new BubbleCatcherBlock(BlockBehaviour.Properties.of()
				.mapColor(MapColor.COLOR_ORANGE)
				.strength(1.5f, 6)
				.sound(SoundType.COPPER)
				.noOcclusion()
				.isRedstoneConductor((state, level, pos) -> false)
				.setId(key)));

	public static final Supplier<BlockItem> BUBBLE_CATCHER_ITEM =
		Platform.INSTANCE.register(BuiltInRegistries.ITEM, "bubble_catcher",
			key -> new BlockItem(BUBBLE_CATCHER.get(), new Item.Properties()
				.setId(key)
				.useBlockDescriptionPrefix()));

	public static final Supplier<BlockEntityType<BubbleCatcherBlockEntity>> BUBBLE_CATCHER_BE =
		Platform.INSTANCE.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, "bubble_catcher",
			key -> Platform.INSTANCE.createType(Platform.INSTANCE::createCatcher, BUBBLE_CATCHER.get()));

	/** Loads this class, and so registers everything above. */
	static void register() {
	}

	private BubbleRegistry() {
	}
}
