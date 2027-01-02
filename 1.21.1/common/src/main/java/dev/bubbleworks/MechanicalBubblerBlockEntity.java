package dev.bubbleworks;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;

import net.minecraft.ChatFormatting;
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
import net.minecraft.world.item.DyeColor;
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
	/** What its bubbles are dyed with, or null if they aren't. */
	private @Nullable DyeColor color;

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

		BubbleEntity bubble = BubbleEntity.withItem(level, pos, stack.copy());
		bubble.setColor(color);
		level.addFreshEntity(bubble);
		inventory.setItem(ItemStack.EMPTY);
		useSoap(SOAP_PER_ITEM_BUBBLE);
		return true;
	}

	private boolean blowMobBubble() {
		if (!hasSoap(SOAP_PER_MOB_BUBBLE))
			return false;

		for (Mob mob : getMobsOnTop()) {
			Vec3 pos = new Vec3(mob.getX(), worldPosition.getY() + 1, mob.getZ());
			if (!hasRoom(pos, BubbleEntity.sizeFor(mob)))
				pos = Vec3.atBottomCenterOf(worldPosition.above());
			if (!hasRoom(pos, BubbleEntity.sizeFor(mob)))
				continue;

			BubbleEntity bubble = BubbleEntity.forMob(level, pos, mob);
			bubble.setColor(color);
			level.addFreshEntity(bubble);
			mob.startRiding(bubble, true);
			useSoap(SOAP_PER_MOB_BUBBLE);
			return true;
		}
		return false;
	}

	public @Nullable DyeColor getColor() {
		return color;
	}

	public void setColor(@Nullable DyeColor color) {
		this.color = color;
		notifyUpdate();
	}

	/**
	 * What goggles tell about the next bubble: a title, what waits for it, what is still missing, and its color. Empty
	 * if nothing waits and the bubbles aren't dyed. Works on the client too, which knows everything that this needs.
	 */
	public List<Component> describeNextBubble() {
		List<Component> lines = new ArrayList<>();
		Component content = getNextContent();
		if (content == null && color == null)
			return lines;
		lines.add(Component.translatable("bubbleworks.gui.goggles.next_bubble"));
		if (content != null)
			lines.add(content);
		String missing = getMissing();
		if (missing != null)
			lines.add(Component.translatable("bubbleworks.gui.goggles." + missing)
				.withStyle(ChatFormatting.GOLD));
		if (color != null)
			lines.add(Component.translatable("bubbleworks.gui.goggles.color",
				Component.translatable("color.minecraft." + color.getName())
					.withStyle(ChatFormatting.WHITE))
				.withStyle(ChatFormatting.GRAY));
		return lines;
	}

	/** The stack or the mob that waits for a bubble, or null if there is nothing to wrap. */
	private @Nullable Component getNextContent() {
		Mob mob = getWaitingMob();
		if (mob != null)
			return mob.getDisplayName()
				.copy()
				.withStyle(ChatFormatting.GRAY);
		ItemStack stack = inventory.getItem();
		if (stack.isEmpty())
			return null;
		return Component.empty()
			.append(stack.getHoverName()
				.copy()
				.withStyle(ChatFormatting.GRAY))
			.append(Component.literal(" x" + stack.getCount())
				.withStyle(ChatFormatting.GREEN));
	}

	/** Why the next bubble isn't coming, as the end of a translation key. Null if nothing is wrong. */
	public @Nullable String getMissing() {
		Mob mob = getWaitingMob();
		if (mob == null && inventory.getItem()
			.isEmpty())
			return null;
		if (getSpeed() == 0)
			return "needs_rotation";
		if (!hasSoap(mob == null ? SOAP_PER_ITEM_BUBBLE : SOAP_PER_MOB_BUBBLE))
			return mob == null ? "needs_soap_for_items" : "needs_soap_for_mob";
		Vec3 top = Vec3.atBottomCenterOf(worldPosition.above());
		if (!hasRoom(top, mob == null ? BubbleEntity.ITEM_BUBBLE_SIZE : BubbleEntity.sizeFor(mob))
			&& (mob == null || !hasRoom(new Vec3(mob.getX(), top.y, mob.getZ()), BubbleEntity.sizeFor(mob))))
			return "needs_room";
		return null;
	}

	/** The mob on the grate. Items go first if there is only enough soap for those. */
	private @Nullable Mob getWaitingMob() {
		if (!inventory.getItem()
			.isEmpty() && !hasSoap(SOAP_PER_MOB_BUBBLE))
			return null;
		return getMobsOnTop().stream()
			.findFirst()
			.orElse(null);
	}

	private List<Mob> getMobsOnTop() {
		AABB grate = new AABB(worldPosition.above()).setMaxY(worldPosition.getY() + 1.25);
		return level.getEntitiesOfClass(Mob.class, grate, BubbleEntity::canCarry);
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
		List<Component> bubble = describeNextBubble();
		for (int line = 0; line < bubble.size(); line++)
			CreateLang.builder()
				.add(bubble.get(line))
				.forGoggles(tooltip, line == 0 ? 0 : 1);
		return addedStress || addedSoap || !bubble.isEmpty();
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
		if (color != null)
			tag.putString("Color", color.getName());
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		inventory.load(registries, tag.getCompound("Inventory"));
		work = tag.getFloat("Work");
		color = DyeColor.byName(tag.getString("Color"), null);
	}
}
