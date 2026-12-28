package dev.bubbleworks;

import net.minecraft.core.BlockPos;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * A soap bubble carrying either an item stack or a single mob. Rises slowly, gets carried by
 * Encased Fans, slides along bubble-safe blocks and pops on everything else.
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

	private static final EntityDataAccessor<ItemStack> ITEM =
		SynchedEntityData.defineId(BubbleEntity.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<Float> SIZE =
		SynchedEntityData.defineId(BubbleEntity.class, EntityDataSerializers.FLOAT);

	private int age;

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
		motion = new Vec3(motion.x * DRAG, Mth.lerp(1 - DRAG, motion.y, RISE_SPEED), motion.z * DRAG);
		setDeltaMovement(motion);

		Vec3 before = position();
		move(MoverType.SELF, motion);
		if (isRemoved())
			return;

		Vec3 moved = position().subtract(before);
		if (hitsSharpBlock(motion, moved))
			pop();
	}

	/** Looks at the blocks which stopped the bubble this tick, and whether any of them would pop it. */
	private boolean hitsSharpBlock(Vec3 intended, Vec3 moved) {
		return hitsSharpBlock(blockedDistance(intended.x, moved.x), 0, 0)
			|| hitsSharpBlock(0, blockedDistance(intended.y, moved.y), 0)
			|| hitsSharpBlock(0, 0, blockedDistance(intended.z, moved.z));
	}

	private static double blockedDistance(double intended, double moved) {
		return Mth.equal(intended, moved) ? 0 : Math.signum(intended) * 0.05;
	}

	private boolean hitsSharpBlock(double x, double y, double z) {
		if (x == 0 && y == 0 && z == 0)
			return false;

		AABB probe = getBoundingBox().deflate(1.0E-4)
			.expandTowards(x, y, z);
		VoxelShape probeShape = Shapes.create(probe);
		CollisionContext context = CollisionContext.of(this);

		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(probe.getMinPosition()),
			BlockPos.containing(probe.getMaxPosition()))) {
			BlockState state = level().getBlockState(pos);
			if (state.is(BubbleTags.BUBBLE_SAFE))
				continue;
			VoxelShape shape = state.getCollisionShape(level(), pos, context);
			if (!shape.isEmpty() && Shapes.joinIsNotEmpty(shape.move(pos.getX(), pos.getY(), pos.getZ()), probeShape,
				BooleanOp.AND))
				return true;
		}
		return false;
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

	@Override
	public boolean shouldRiderSit() {
		return false;
	}

	@Override
	public boolean canBeRiddenUnderFluidType(FluidType type, Entity rider) {
		return true;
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
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.putInt("Age", age);
		tag.putFloat("Size", entityData.get(SIZE));
		if (!getItem().isEmpty())
			tag.put("Item", getItem().save(registryAccess()));
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		age = tag.getInt("Age");
		if (tag.contains("Size"))
			entityData.set(SIZE, Mth.clamp(tag.getFloat("Size"), 0.25f, MAX_SIZE));
		entityData.set(ITEM, ItemStack.parseOptional(registryAccess(), tag.getCompound("Item")));
	}
}
