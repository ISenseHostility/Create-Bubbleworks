package dev.bubbleworks;

import java.util.function.Function;

import com.zurrtum.create.AllFluidItemInventory;
import com.zurrtum.create.infrastructure.fluids.BucketFluidInventory;
import com.zurrtum.create.infrastructure.fluids.FlowableFluid;
import com.zurrtum.create.infrastructure.fluids.FluidBlock;
import com.zurrtum.create.infrastructure.fluids.FluidEntry;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public class BubbleRegistry {

	// Mechanical Bubbler

	public static final MechanicalBubblerBlock MECHANICAL_BUBBLER =
		block("mechanical_bubbler", MechanicalBubblerBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_ORANGE)
			.strength(1.5f, 6)
			.sound(SoundType.COPPER)
			.noOcclusion()
			.isRedstoneConductor((state, level, pos) -> false));

	public static final BlockItem MECHANICAL_BUBBLER_ITEM = item("mechanical_bubbler",
		properties -> new BlockItem(MECHANICAL_BUBBLER, properties.useBlockDescriptionPrefix()));

	public static final BlockEntityType<MechanicalBubblerBlockEntity> MECHANICAL_BUBBLER_BE =
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Bubbleworks.asResource("mechanical_bubbler"),
			FabricBlockEntityTypeBuilder.create(MechanicalBubblerBlockEntity::new, MECHANICAL_BUBBLER)
				.build());

	// Bubble

	public static final EntityType<BubbleEntity> BUBBLE = bubble();

	// Soap. Create's own class for its fluids ties together the parts, which all need to know each other.

	private static final FluidEntry SOAP_PARTS = SoapParts.create();

	public static final FlowableFluid SOAP =
		Registry.register(BuiltInRegistries.FLUID, Bubbleworks.asResource("soap"), SOAP_PARTS.still);

	public static final FlowableFluid FLOWING_SOAP =
		Registry.register(BuiltInRegistries.FLUID, Bubbleworks.asResource("flowing_soap"), SOAP_PARTS.flowing);

	public static final FluidBlock SOAP_BLOCK = SOAP_PARTS.block =
		block("soap", properties -> new FluidBlock(SOAP, properties), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
			.mapColor(MapColor.COLOR_PINK));

	public static final BucketItem SOAP_BUCKET = SOAP_PARTS.bucket =
		item("soap_bucket", properties -> new BucketItem(SOAP, properties.craftRemainder(Items.BUCKET)
			.stacksTo(1)));

	/** Everything above is registered as soon as this class loads. */
	static void register() {
		// Lets Create's machines empty and fill the bucket
		AllFluidItemInventory.ALL.put(SOAP_BUCKET, new AllFluidItemInventory.Entry(BucketFluidInventory::new));
	}

	private static <T extends Block> T block(String name, Function<BlockBehaviour.Properties, T> factory,
		BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Bubbleworks.asResource(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	private static <T extends Item> T item(String name, Function<Item.Properties, T> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Bubbleworks.asResource(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
	}

	private static EntityType<BubbleEntity> bubble() {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Bubbleworks.asResource("bubble"));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
			EntityType.Builder.<BubbleEntity>of(BubbleEntity::new, MobCategory.MISC)
				.sized(BubbleEntity.ITEM_BUBBLE_SIZE, BubbleEntity.ITEM_BUBBLE_SIZE)
				.clientTrackingRange(6)
				.updateInterval(2)
				.build(key));
	}

	private BubbleRegistry() {
	}
}
