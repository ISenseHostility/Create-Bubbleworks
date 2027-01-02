package dev.bubbleworks;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A soap bubble carrying either an item stack or a single mob. Rises slowly, gets carried by
 * Encased Fans, slides along bubble-safe blocks and pops on everything else. Bubble Catchers
 * empty it without letting go of what doesn't fit.
 */
public class BubbleEntity extends Entity {

	public static final float ITEM_BUBBLE_SIZE = 0.75f;
	/** Mobs wider or taller than this do not fit into a bubble. */
	public static final float MAX_MOB_SIZE = 1.5f;

	private static final float MOB_PADDING = 0.2f;
	/** Heads and tails stick out of the hitbox of most animals. */
	private static final float MOB_LENGTH = 1.6f;
	private static final float MAX_SIZE = MAX_MOB_SIZE * MOB_LENGTH + MOB_PADDING;
	private static final int LIFETIME = 20 * 60;
	private static final double RISE_SPEED = 0.06;
	private static final double DRAG = 0.92;
	/** How often a bubble that waits at a Bubble Catcher tries again. */
	private static final int CATCHER_INTERVAL = 5;
	private static final Direction.Axis[] AXES = Direction.Axis.values();

	private static final EntityDataAccessor<ItemStack> ITEM =
		SynchedEntityData.defineId(BubbleEntity.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<Float> SIZE =
		SynchedEntityData.defineId(BubbleEntity.class, EntityDataSerializers.FLOAT);
	/** The ID of a dye, or {@link #NO_COLOR}. */
	private static final EntityDataAccessor<Integer> COLOR =
		SynchedEntityData.defineId(BubbleEntity.class, EntityDataSerializers.INT);
	private static final int NO_COLOR = -1;

	private int age;
	/** Where the Bubble Catcher is that holds on to this bubble, because it has no space for the items yet. */
	private @Nullable Direction heldTo;

	private int lerpSteps;
	private double lerpX;
	private double lerpY;
	private double lerpZ;

	public BubbleEntity(EntityType<? extends BubbleEntity> type, Level level) {
		super(type, level);
	}

	/** Creates a bubble around an item stack. The caller still has to add it to the level. */
	public static BubbleEntity withItem(Level level, Vec3 pos, ItemStack stack) {
		BubbleEntity bubble = new BubbleEntity(BubbleRegistry.BUBBLE.get(), level);
		bubble.entityData.set(ITEM, stack);
		bubble.moveTo(pos);
		return bubble;
	}

	/** Creates an empty bubble that is large enough for the mob, which still has to start riding it. */
	public static BubbleEntity forMob(Level level, Vec3 pos, Mob mob) {
		BubbleEntity bubble = new BubbleEntity(BubbleRegistry.BUBBLE.get(), level);
		bubble.entityData.set(SIZE, sizeFor(mob));
		bubble.refreshDimensions();
		bubble.moveTo(pos);
		return bubble;
	}

	public static float sizeFor(Mob mob) {
		return Math.max(mob.getBbWidth() * MOB_LENGTH, mob.getBbHeight()) + MOB_PADDING;
	}

	public static boolean canCarry(Mob mob) {
		return mob.isAlive() && !mob.isPassenger() && !mob.isVehicle()
			&& Math.max(mob.getBbWidth(), mob.getBbHeight()) <= MAX_MOB_SIZE && !mob.getType()
				.is(BubbleTags.BUBBLE_IMMUNE);
	}

	public ItemStack getItem() {
		return entityData.get(ITEM);
	}

	/** The dye that the Bubbler was colored with, or null for ordinary soap. */
	public @Nullable DyeColor getColor() {
		int color = entityData.get(COLOR);
		return color == NO_COLOR ? null : DyeColor.byId(color);
	}

	public void setColor(@Nullable DyeColor color) {
		entityData.set(COLOR, color == null ? NO_COLOR : color.getId());
	}

	@Override
	public void tick() {
		super.tick();

		if (level().isClientSide) {
			if (lerpSteps > 0) {
				lerpPositionAndRotationStep(lerpSteps, lerpX, lerpY, lerpZ, getYRot(), getXRot());
				lerpSteps--;
			}
			return;
		}

		if (isRemoved())
			return;

		boolean lostPassenger = getItem().isEmpty() && getPassengers().isEmpty();
		if (++age > LIFETIME || lostPassenger) {
			pop();
			return;
		}

		floatAlong();
	}

	private void floatAlong() {
		Vec3 motion = getDeltaMovement();
		motion = heldTo != null ? pullTo(heldTo)
			: new Vec3(motion.x * DRAG, Mth.lerp(1 - DRAG, motion.y, RISE_SPEED), motion.z * DRAG);
		setDeltaMovement(motion);

		Vec3 before = position();
		move(MoverType.SELF, motion);
		if (isRemoved())
			return;

		boolean wasHeld = heldTo != null;
		heldTo = null;
		Vec3 moved = position().subtract(before);
		boolean pops = false;
		for (Direction.Axis axis : AXES) {
			double intended = motion.get(axis);
			if (intended == 0 || Mth.equal(intended, moved.get(axis)))
				continue;
			Direction side = Direction.fromAxisAndDirection(axis,
				intended > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
			BlockPos touched = findSharpBlock(side);
			if (touched == null)
				continue;
			if (isCatcher(level().getBlockState(touched))) {
				enterCatcher(touched, side, wasHeld);
				return;
			}
			pops = true;
		}
		if (pops)
			pop();
	}

	/** The block that stopped the bubble on this side and would pop it, or the Bubble Catcher if it touches one. */
	private @Nullable BlockPos findSharpBlock(Direction side) {
		AABB probe = getBoundingBox().deflate(1.0E-4)
			.expandTowards(side.getStepX() * 0.05, side.getStepY() * 0.05, side.getStepZ() * 0.05);
		VoxelShape probeShape = Shapes.create(probe);
		CollisionContext context = CollisionContext.of(this);
		BlockPos sharp = null;

		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(probe.minX, probe.minY, probe.minZ),
			BlockPos.containing(probe.maxX, probe.maxY, probe.maxZ))) {
			BlockState state = level().getBlockState(pos);
			if (state.is(BubbleTags.BUBBLE_SAFE))
				continue;
			VoxelShape shape = state.getCollisionShape(level(), pos, context);
			if (shape.isEmpty() || !Shapes.joinIsNotEmpty(shape.move(pos.getX(), pos.getY(), pos.getZ()), probeShape,
				BooleanOp.AND))
				continue;
			sharp = pos.immutable();
			if (isCatcher(state))
				return sharp;
		}
		return sharp;
	}

	// Bubble Catchers

	/** Mobs can't go into a chest, so for them it is a block like any other. */
	private boolean isCatcher(BlockState state) {
		return state.getBlock() instanceof BubbleCatcherBlock && !getItem().isEmpty();
	}

	private void enterCatcher(BlockPos pos, Direction side, boolean wasHeld) {
		heldTo = side;
		// Also gets saved, so that it still touches the net when it is loaded again
		setDeltaMovement(pullTo(side));
		if (wasHeld && age % CATCHER_INTERVAL != 0
			|| !(level().getBlockEntity(pos) instanceof BubbleCatcherBlockEntity catcher))
			return;
		ItemStack stack = getItem();
		int stored = catcher.store(stack);
		if (stored == 0)
			return;
		entityData.set(ITEM, stack.copyWithCount(stack.getCount() - stored));
		if (getItem().isEmpty())
			pop();
	}

	private static Vec3 pullTo(Direction side) {
		return new Vec3(side.getStepX(), side.getStepY(), side.getStepZ()).scale(RISE_SPEED);
	}

	/** Bursts the bubble and lets go of whatever is inside. */
	public void pop() {
		if (!(level() instanceof ServerLevel level) || isRemoved())
			return;

		Vec3 center = getBoundingBox().getCenter();
		ItemStack stack = getItem();
		if (!stack.isEmpty()) {
			ItemEntity drop = new ItemEntity(level, center.x, center.y - 0.125, center.z, stack.copy(), 0, 0, 0);
			drop.setDefaultPickUpDelay();
			level.addFreshEntity(drop);
		}
		ejectPassengers();

		double spread = getBbWidth() / 4;
		level.sendParticles(ParticleTypes.BUBBLE_POP, center.x, center.y, center.z, 12, spread, spread, spread, 0.02);
		level.playSound(null, center.x, center.y, center.z, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.NEUTRAL,
			1, Mth.nextFloat(random, 0.9f, 1.3f));
		discard();
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (level().isClientSide || isRemoved() || isInvulnerableTo(source))
			return false;
		pop();
		return true;
	}

	// Riding

	@Override
	protected void positionRider(Entity passenger, MoveFunction callback) {
		if (hasPassenger(passenger))
			callback.accept(passenger, getX(), getY() + (getBbHeight() - passenger.getBbHeight()) / 2, getZ());
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return passenger.position();
	}

	/** Not a part of the game itself, but of NeoForge and of the library that Create Refabricated uses. */
	public boolean shouldRiderSit() {
		return false;
	}

	// Physics

	@Override
	public EntityDimensions getDimensions(Pose pose) {
		float size = entityData.get(SIZE);
		return EntityDimensions.fixed(size, size);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (SIZE.equals(key))
			refreshDimensions();
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		lerpX = x;
		lerpY = y;
		lerpZ = z;
		lerpSteps = steps;
	}

	@Override
	public double lerpTargetX() {
		return lerpSteps > 0 ? lerpX : getX();
	}

	@Override
	public double lerpTargetY() {
		return lerpSteps > 0 ? lerpY : getY();
	}

	@Override
	public double lerpTargetZ() {
		return lerpSteps > 0 ? lerpZ : getZ();
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean isIgnoringBlockTriggers() {
		return true;
	}

	@Override
	protected MovementEmission getMovementEmission() {
		return MovementEmission.NONE;
	}

	// Data

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(ITEM, ItemStack.EMPTY);
		builder.define(SIZE, ITEM_BUBBLE_SIZE);
		builder.define(COLOR, NO_COLOR);
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.putInt("Age", age);
		tag.putFloat("Size", entityData.get(SIZE));
		if (getColor() != null)
			tag.putString("Color", getColor().getName());
		if (!getItem().isEmpty())
			tag.put("Item", getItem().save(registryAccess()));
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		age = tag.getInt("Age");
		setColor(DyeColor.byName(tag.getString("Color"), null));
		if (tag.contains("Size"))
			entityData.set(SIZE, Mth.clamp(tag.getFloat("Size"), 0.25f, MAX_SIZE));
		entityData.set(ITEM, ItemStack.parseOptional(registryAccess(), tag.getCompound("Item")));
	}
}
