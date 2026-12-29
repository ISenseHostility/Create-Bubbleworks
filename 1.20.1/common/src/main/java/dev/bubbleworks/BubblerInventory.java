package dev.bubbleworks;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** The single slot of the machine. */
public class BubblerInventory extends SimpleContainer {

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

	CompoundTag save() {
		return getItem().save(new CompoundTag());
	}

	void load(CompoundTag tag) {
		loading = true;
		setItem(ItemStack.of(tag));
		loading = false;
	}
}
