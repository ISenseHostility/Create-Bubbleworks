package dev.bubbleworks;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.Fluid;

public class BubbleRegistry {

	private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Bubbleworks.ID);
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Bubbleworks.ID);
	private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
		DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Bubbleworks.ID);
	private static final DeferredRegister<EntityType<?>> ENTITIES =
		DeferredRegister.create(Registries.ENTITY_TYPE, Bubbleworks.ID);
	private static final DeferredRegister<FluidType> FLUID_TYPES =
		DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Bubbleworks.ID);
	private static final DeferredRegister<Fluid> FLUIDS =
		DeferredRegister.create(BuiltInRegistries.FLUID, Bubbleworks.ID);

	// Mechanical Bubbler

	public static final DeferredBlock<MechanicalBubblerBlock> MECHANICAL_BUBBLER =
		BLOCKS.register("mechanical_bubbler", () -> new MechanicalBubblerBlock(BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_ORANGE)
			.strength(1.5f, 6)
			.sound(SoundType.COPPER)
			.noOcclusion()
			.isRedstoneConductor((state, level, pos) -> false)));

	public static final DeferredItem<BlockItem> MECHANICAL_BUBBLER_ITEM =
		ITEMS.registerSimpleBlockItem(MECHANICAL_BUBBLER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MechanicalBubblerBlockEntity>> MECHANICAL_BUBBLER_BE =
		BLOCK_ENTITIES.register("mechanical_bubbler",
			() -> BlockEntityType.Builder.of(MechanicalBubblerBlockEntity::new, MECHANICAL_BUBBLER.get())
				.build(null));

	// Bubble

	public static final DeferredHolder<EntityType<?>, EntityType<BubbleEntity>> BUBBLE =
		ENTITIES.register("bubble", () -> EntityType.Builder.<BubbleEntity>of(BubbleEntity::new, MobCategory.MISC)
			.sized(BubbleEntity.ITEM_BUBBLE_SIZE, BubbleEntity.ITEM_BUBBLE_SIZE)
			.clientTrackingRange(6)
			.updateInterval(2)
			.build("bubble"));

	// Soap

	public static final DeferredHolder<FluidType, FluidType> SOAP_TYPE =
		FLUID_TYPES.register("soap", () -> new FluidType(FluidType.Properties.create()
			.density(1050)
			.viscosity(1400)
			.canSwim(true)
			.canDrown(true)
			.canExtinguish(true)
			.supportsBoating(true)
			.fallDistanceModifier(0)
			.sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
			.sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));

	public static final DeferredHolder<Fluid, FlowingFluid> SOAP =
		FLUIDS.register("soap", () -> new BaseFlowingFluid.Source(soapProperties()));

	public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_SOAP =
		FLUIDS.register("flowing_soap", () -> new BaseFlowingFluid.Flowing(soapProperties()));

	public static final DeferredBlock<LiquidBlock> SOAP_BLOCK =
		BLOCKS.register("soap", () -> new LiquidBlock(SOAP.get(), BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_PINK)
			.replaceable()
			.noCollission()
			.strength(100)
			.pushReaction(PushReaction.DESTROY)
			.noLootTable()
			.liquid()
			.sound(SoundType.EMPTY)));

	public static final DeferredItem<BucketItem> SOAP_BUCKET =
		ITEMS.register("soap_bucket", () -> new BucketItem(SOAP.get(), new Item.Properties()
			.craftRemainder(Items.BUCKET)
			.stacksTo(1)));

	private static BaseFlowingFluid.Properties soapProperties() {
		return new BaseFlowingFluid.Properties(SOAP_TYPE, SOAP, FLOWING_SOAP).bucket(SOAP_BUCKET)
			.block(SOAP_BLOCK);
	}

	public static void register(IEventBus modBus) {
		BLOCKS.register(modBus);
		ITEMS.register(modBus);
		BLOCK_ENTITIES.register(modBus);
		ENTITIES.register(modBus);
		FLUID_TYPES.register(modBus);
		FLUIDS.register(modBus);
	}

	private BubbleRegistry() {
	}
}
