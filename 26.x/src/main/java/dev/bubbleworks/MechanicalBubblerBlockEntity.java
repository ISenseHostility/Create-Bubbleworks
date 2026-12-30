package dev.bubbleworks;

import java.util.List;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.InternalFluidHandler;
import com.zurrtum.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import com.zurrtum.create.infrastructure.fluids.FluidStack;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class MechanicalBubblerBlockEntity extends KineticBlockEntity implements Clearable {

	/** Fluids are counted in droplets here, 81000 of which make a bucket. */
	public static final int DROPLETS_PER_MB = 81;
	public static final int TANK_CAPACITY = 2000 * DROPLETS_PER_MB;
	public static final int SOAP_PER_ITEM_BUBBLE = 50 * DROPLETS_PER_MB;
	public static final int SOAP_PER_MOB_BUBBLE = 200 * DROPLETS_PER_MB;

	/** Every tick adds the current RPM; a bubble is ready at this value. 20 ticks at 64 RPM. */
	private static final float WORK_PER_BUBBLE = 1280;

	public final BubblerInventory inventory = new BubblerInventory(this::notifyUpdate);
	public SmartFluidTankBehaviour tank;
	private float work;

	public MechanicalBubblerBlockEntity(BlockPos pos, BlockState state) {
		super(BubbleRegistry.MECHANICAL_BUBBLER_BE, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
		super.addBehaviours(behaviours);
		behaviours.add(new DirectBeltInputBehaviour(this));
		tank = SmartFluidTankBehaviour.single(this, TANK_CAPACITY,
			(tank, enforceVariety, capacity) -> new InternalFluidHandler(tank, enforceVariety, capacity) {
				@Override
				public boolean canInsert(int slot, FluidStack stack, Direction side) {
					return stack.isIn(BubbleTags.SOAP) && super.canInsert(slot, stack, side);
				}
			});
		behaviours.add(tank);
	}

	@Override
	public void tick() {
		super.tick();
		if (level.isClientSide() || getSpeed() == 0)
			return;

		work = Math.min(work + Math.abs(getSpeed()), WORK_PER_BUBBLE);
		if (work < WORK_PER_BUBBLE)
			return;

		if (blowMobBubble() || blowItemBubble()) {
			work = 0;
			setChanged();
			level.playSound(null, worldPosition, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, .4f,
				Mth.nextFloat(level.getRandom(), 1.4f, 1.8f));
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
			mob.startRiding(bubble, true, false);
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
		return tank.getPrimaryHandler()
			.getFluid()
			.getAmount() >= amount;
	}

	/** What a comparator reads: 0 without enough soap for another bubble, and from 1 to 15 as the tank gets fuller. */
	int getComparatorSignal() {
		int soap = tank.getPrimaryHandler()
			.getFluid()
			.getAmount();
		return soap < SOAP_PER_ITEM_BUBBLE ? 0 : 1 + 14 * soap / TANK_CAPACITY;
	}

	private void useSoap(int amount) {
		TankSegment segment = tank.getPrimaryHandler();
		int left = segment.getFluid()
			.getAmount() - amount;
		segment.setFluid(left > 0 ? segment.getFluid()
			.copyWithAmount(left) : FluidStack.EMPTY);
		segment.markDirty();
	}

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
	protected void write(ValueOutput output, boolean clientPacket) {
		super.write(output, clientPacket);
		output.store("Item", ItemStack.OPTIONAL_CODEC, inventory.getItem());
		output.putFloat("Work", work);
	}

	@Override
	protected void read(ValueInput input, boolean clientPacket) {
		super.read(input, clientPacket);
		inventory.load(input.read("Item", ItemStack.OPTIONAL_CODEC)
			.orElse(ItemStack.EMPTY));
		work = input.getFloatOr("Work", 0);
	}
}
