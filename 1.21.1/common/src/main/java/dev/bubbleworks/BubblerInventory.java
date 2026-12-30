package dev.bubbleworks;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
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

	/** As a list of slots, like in 1.2.0, so that worlds from back then keep their items. */
	CompoundTag save(HolderLookup.Provider registries) {
		return ContainerHelper.saveAllItems(new CompoundTag(), getItems(), registries);
	}

	void load(HolderLookup.Provider registries, CompoundTag tag) {
		NonNullList<ItemStack> saved = NonNullList.withSize(1, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, saved, registries);
		loading = true;
		setItem(saved.get(0));
		loading = false;
	}
}
