package dev.bubbleworks;

import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Small things with a different name or shape before Minecraft 26.3. */
class VersionSpecific {

	/** Puts a stack into the player's inventory, or drops it if there is no space. */
	static void give(Player player, ItemStack stack) {
		player.getInventory()
			.placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
	}

	private VersionSpecific() {
	}
}
