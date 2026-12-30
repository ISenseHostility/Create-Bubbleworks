package dev.bubbleworks;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Each loader has its own version of this, with what other blocks need to put in items and soap. */
public abstract class MechanicalBubblerBlockEntity extends KineticBlockEntity implements Clearable {

	public static final int TANK_CAPACITY = 2000;
	public static final int SOAP_PER_ITEM_BUBBLE = 50;
	public static final int SOAP_PER_MOB_BUBBLE = 200;

	/** Every tick adds the current RPM; a bubble is ready at this value. 20 ticks at 64 RPM. */
	private static final float WORK_PER_BUBBLE = 1280;

	public final BubblerInventory inventory = new BubblerInventory(this::notifyUpdate);
	public SmartFluidTankBehaviour tank;
	private float work;

	public MechanicalBubblerBlockEntity(BlockPos pos, BlockState state) {
		super(BubbleRegistry.MECHANICAL_BUBBLER_BE.get(), pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		behaviours.add(new DirectBeltInputBehaviour(this));
		tank = Platform.INSTANCE.createSoapTank(this, TANK_CAPACITY);
		behaviours.add(tank);
	}

	@Override
	public void tick() {
		super.tick();
		if (level.isClientSide || getSpeed() == 0)
			return;

		work = Math.min(work + Math.abs(getSpeed()), WORK_PER_BUBBLE);
		if (work < WORK_PER_BUBBLE)
			return;

		if (blowMobBubble() || blowItemBubble()) {
			work = 0;
			setChanged();
			level.playSound(null, worldPosition, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, .4f,
				Mth.nextFloat(level.random, 1.4f, 1.8f));
		}
	}

	private boolean blowItemBubble() {
		ItemStack stack = inventory.getItem();
		if (stack.isEmpty() || !hasSoap(SOAP_PER_ITEM_BUBBLE))
			return false;

		Vec3 pos = Vec3.atBottomCenterOf(worldPosition.above());
		if (!hasRoom(pos, BubbleEntity.ITEM_BUBBLE_SIZE))
			return false;

		level.addFreshEntity(BubbleEntity.withItem(level, pos, stack.copy()));
		inventory.setItem(ItemStack.EMPTY);
		useSoap(SOAP_PER_ITEM_BUBBLE);
		return true;
	}

	private boolean blowMobBubble() {
		if (!hasSoap(SOAP_PER_MOB_BUBBLE))
			return false;

		AABB grate = new AABB(worldPosition.above()).setMaxY(worldPosition.getY() + 1.25);
		for (Mob mob : level.getEntitiesOfClass(Mob.class, grate, BubbleEntity::canCarry)) {
			Vec3 pos = new Vec3(mob.getX(), worldPosition.getY() + 1, mob.getZ());
			if (!hasRoom(pos, BubbleEntity.sizeFor(mob)))
				pos = Vec3.atBottomCenterOf(worldPosition.above());
			if (!hasRoom(pos, BubbleEntity.sizeFor(mob)))
				continue;

			BubbleEntity bubble = BubbleEntity.forMob(level, pos, mob);
			level.addFreshEntity(bubble);
			mob.startRiding(bubble, true);
			useSoap(SOAP_PER_MOB_BUBBLE);
			return true;
		}
		return false;
	}

	private boolean hasRoom(Vec3 bottomCenter, float size) {
		return level.noCollision(AABB.ofSize(bottomCenter.add(0, size / 2, 0), size, size, size)
			.deflate(1.0E-4));
	}

	private boolean hasSoap(int amount) {
		return Platform.INSTANCE.getSoap(tank) >= amount;
	}

	/** What a comparator reads: 0 without enough soap for another bubble, and from 1 to 15 as the tank gets fuller. */
	int getComparatorSignal() {
		int soap = Platform.INSTANCE.getSoap(tank);
		return soap < SOAP_PER_ITEM_BUBBLE ? 0 : 1 + 14 * soap / TANK_CAPACITY;
	}

	private void useSoap(int amount) {
		Platform.INSTANCE.addSoap(tank, -amount);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		boolean addedStress = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		boolean addedSoap = addSoapTooltip(tooltip, isPlayerSneaking);
		return addedStress || addedSoap;
	}

	protected abstract boolean addSoapTooltip(List<Component> tooltip, boolean isPlayerSneaking);

	@Override
	public void destroy() {
		super.destroy();
		Containers.dropContents(level, worldPosition, inventory);
	}

	@Override
	public void clearContent() {
		inventory.setItem(ItemStack.EMPTY);
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.put("Inventory", inventory.save(registries));
		tag.putFloat("Work", work);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		inventory.load(registries, tag.getCompound("Inventory"));
		work = tag.getFloat("Work");
	}
}
