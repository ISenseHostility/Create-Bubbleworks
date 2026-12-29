package dev.bubbleworks;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

public class BubbleTags {

	/** Fluids the Mechanical Bubbler accepts. */
	public static final TagKey<Fluid> SOAP = TagKey.create(Registries.FLUID, Bubbleworks.asResource("soap"));

	/** Blocks that bubbles slide along instead of popping. */
	public static final TagKey<Block> BUBBLE_SAFE =
		TagKey.create(Registries.BLOCK, Bubbleworks.asResource("bubble_safe"));

	/** Mobs that can never be bubbled, whatever their size. */
	public static final TagKey<EntityType<?>> BUBBLE_IMMUNE =
		TagKey.create(Registries.ENTITY_TYPE, Bubbleworks.asResource("bubble_immune"));

	private BubbleTags() {
	}
}
