package dev.bubbleworks;

import net.minecraft.core.Direction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;

/** The single slot of the machine. Other blocks can put items in, but not take them out. */
public class BubblerInventory extends SimpleContainer implements WorldlyContainer {

	private static final int[] SLOTS = { 0 };

	private final Runnable onChange;
	private boolean loading;

	public BubblerInventory(Runnable onChange) {
		super(1);
		this.onChange = onChange;
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (!loading)
			onChange.run();
	}

	public ItemStack getItem() {
		return getItem(0);
	}

	public void setItem(ItemStack stack) {
		setItem(0, stack);
	}

	/** Like {@link #setItem(ItemStack)}, but without telling the block entity, which is the one doing this. */
	public void load(ItemStack stack) {
		loading = true;
		setItem(stack);
		loading = false;
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return SLOTS;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
		return true;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return false;
	}
}
