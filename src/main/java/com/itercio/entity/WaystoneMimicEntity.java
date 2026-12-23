package com.itercio.entity;

import java.lang.reflect.Method;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import net.blay09.mods.waystones.api.IWaystone;
import net.blay09.mods.waystones.core.WaystoneManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class WaystoneMimicEntity extends Monster {

    public static final double MAX_RADIUS = 10.0D;

    private static final double LEAP_MAX_RANGE = 5.5D;
    private static final double LEAP_HIT_RADIUS_SQR = 4.0D;
    private static final double LEAP_MAX_HEIGHT = 3.0D;

    private static final int DEATH_ANIM_TICKS = 36;

    private static final int PHASE_ALIVE = 0;
    private static final int PHASE_RETURNING = 1;
    private static final int PHASE_COLLAPSING = 2;

    private int leapCooldown = 0;
    private boolean isLeaping = false;
    private boolean isClimbing = false;
    private LivingEntity leapTarget = null;

    private int collapseTicks = 0;

    private DamageSource pendingDeathSource = null;

    private boolean hasHomePos = false;
    private ResourceKey<Level> homeDimension = null;
    private boolean waystoneRestored = false;

    private CompoundTag savedWaystoneData = null;
    private String savedWaystoneName = "";

    private int climbAttemptTicks = 0;

    private static final EntityDataAccessor<String> VARIANT = SynchedEntityData.defineId(
            WaystoneMimicEntity.class,
            EntityDataSerializers.STRING);

    private static final EntityDataAccessor<BlockPos> HOME_POS = SynchedEntityData.defineId(
            WaystoneMimicEntity.class,
            EntityDataSerializers.BLOCK_POS);

    private static final EntityDataAccessor<String> WAYSTONE_BLOCK = SynchedEntityData.defineId(
            WaystoneMimicEntity.class,
            EntityDataSerializers.STRING);

    private static final EntityDataAccessor<Boolean> LEAPING = SynchedEntityData.defineId(
            WaystoneMimicEntity.class,
            EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> DEATH_PHASE = SynchedEntityData.defineId(
            WaystoneMimicEntity.class,
            EntityDataSerializers.INT);

    public final AnimationState jumpAnimationState = new AnimationState();
    public final AnimationState wakeAnimationState = new AnimationState();
    public final AnimationState deathAnimationState = new AnimationState();

    public WaystoneMimicEntity(
            EntityType<? extends Monster> type,
            Level level) {
        super(type, level);
        this.xpReward = 15;
        this.setPersistenceRequired();
        this.setMaxUpStep(1.0F);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(VARIANT, "waystone");
        this.entityData.define(HOME_POS, BlockPos.ZERO);
        this.entityData.define(WAYSTONE_BLOCK, "");
        this.entityData.define(LEAPING, false);
        this.entityData.define(DEATH_PHASE, PHASE_ALIVE);
    }

    public int getDeathPhase() {
        return this.entityData.get(DEATH_PHASE);
    }

    public boolean isPlayingDeathAnimation() {
        return getDeathPhase() == PHASE_COLLAPSING || this.isDeadOrDying();
    }

    public boolean isLeapingClient() {
        return this.entityData.get(LEAPING);
    }

    public String getVariant() {
        return this.entityData.get(VARIANT);
    }

    public void setVariant(String variant) {
        this.entityData.set(VARIANT, variant == null ? "waystone" : variant);
    }

    public BlockPos getHomePos() {
        return this.entityData.get(HOME_POS);
    }

    public void setHomePos(BlockPos pos) {
        this.hasHomePos = true;
        if (this.homeDimension == null) {
            this.homeDimension = this.level().dimension();
        }
        this.entityData.set(HOME_POS, pos.immutable());
    }

    public void setWaystoneBlock(ResourceLocation blockId) {
        this.entityData.set(WAYSTONE_BLOCK, blockId == null ? "" : blockId.toString());
    }

    public void setWaystoneBlockState(BlockState state) {
        if (state != null && !state.isAir()) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            setWaystoneBlock(id);
        }
    }

    public void setSavedWaystoneData(CompoundTag tag) {
        this.savedWaystoneData = tag == null || tag.isEmpty() ? null : tag.copy();
    }

    public CompoundTag getSavedWaystoneData() {
        return this.savedWaystoneData;
    }

    public void setSavedWaystoneName(String name) {
        this.savedWaystoneName = name == null ? "" : name;
    }

    public String getSavedWaystoneName() {
        return this.savedWaystoneName;
    }

    private void lockYawZero() {
        this.setYRot(0.0F);
        this.yRotO = 0.0F;
        this.setYBodyRot(0.0F);
        this.yBodyRotO = 0.0F;
        this.setYHeadRot(0.0F);
        this.yHeadRotO = 0.0F;
        this.setXRot(0.0F);
        this.xRotO = 0.0F;
    }

    private Vec3 getHomeCenter() {
        if (this.homeDimension != null && !this.homeDimension.equals(this.level().dimension())) {
            return this.position();
        }
        return Vec3.atCenterOf(getHomePos());
    }

    private void spawnTeleportBurst(ServerLevel level, Vec3 pos) {
        level.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y + 0.9D, pos.z, 36, 0.45D, 0.85D, 0.45D, 0.08D);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y + 0.9D, pos.z, 18, 0.35D, 0.7D, 0.35D, 0.04D);
        level.playSound(null, pos.x, pos.y + 0.5D, pos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.9F);
    }

    private boolean isBoundingBoxInsideSphere(AABB box) {
        Vec3 center = getHomeCenter();
        double radiusSqr = MAX_RADIUS * MAX_RADIUS;
        return horizontalCornerInside(box.minX, box.minZ, center, radiusSqr)
                && horizontalCornerInside(box.minX, box.maxZ, center, radiusSqr)
                && horizontalCornerInside(box.maxX, box.minZ, center, radiusSqr)
                && horizontalCornerInside(box.maxX, box.maxZ, center, radiusSqr);
    }

    private static boolean horizontalCornerInside(double x, double z, Vec3 center, double radiusSqr) {
        double dx = x - center.x;
        double dz = z - center.z;
        return dx * dx + dz * dz <= radiusSqr + 1.0E-7D;
    }

    public boolean isMimicInsideTerritory() {
        return hasHomePos && isBoundingBoxInsideSphere(this.getBoundingBox());
    }

    public boolean isPlayerInsideHomeRadius(Player player) {
        return player != null && hasHomePos && isBoundingBoxInsideSphere(player.getBoundingBox());
    }

    public boolean isWithinRadius(Entity entity) {
        return entity != null && hasHomePos && isBoundingBoxInsideSphere(entity.getBoundingBox());
    }

    private boolean areBothInHomeRadius(Player player) {
        return player != null && player.isAlive() && !player.isSpectator() && !player.isCreative()
                && isPlayerInsideHomeRadius(player) && isMimicInsideTerritory();
    }

    private boolean canTarget(LivingEntity target) {
        if (target == null || target == this || !target.isAlive() || !isMimicInsideTerritory()) {
            return false;
        }
        if (target instanceof Player player) {
            return areBothInHomeRadius(player);
        }
        return target instanceof Mob && isWithinRadius(target);
    }

    public boolean canFight(LivingEntity attacker) {
        return canTarget(attacker) && distanceBetweenBoxesSqr(getBoundingBox(), attacker.getBoundingBox()) <= 9.0D;
    }

    public boolean canBeDamagedBy(LivingEntity attacker, DamageSource source) {
        if (!canTarget(attacker)) {
            return false;
        }
        boolean isDirectMelee = source.getDirectEntity() == attacker;
        return !isDirectMelee || canFight(attacker);
    }

    public static LivingEntity getLivingAttacker(DamageSource source) {
        Entity attacker = source.getEntity();
        if (attacker instanceof LivingEntity living) return living;
        Entity direct = source.getDirectEntity();
        if (direct instanceof LivingEntity living) return living;
        if (direct instanceof Projectile projectile && projectile.getOwner() instanceof LivingEntity living) return living;
        return null;
    }

    public static Player getPlayerAttacker(DamageSource source) {
        LivingEntity attacker = getLivingAttacker(source);
        return attacker instanceof Player player ? player : null;
    }

    private void enforceTerritoryBoundary() {
        if (!hasHomePos || isMimicInsideTerritory()) {
            return;
        }
        Vec3 current = this.position();
        Vec3 center = getHomeCenter();
        AABB currentBox = this.getBoundingBox();
        double dx = current.x - center.x;
        double dz = current.z - center.z;
        double low = 0.0D;
        double high = 1.0D;
        for (int i = 0; i < 32; i++) {
            double mid = (low + high) * 0.5D;
            Vec3 candidate = new Vec3(center.x + dx * mid, current.y, center.z + dz * mid);
            AABB candidateBox = currentBox.move(candidate.x - current.x, 0.0D, candidate.z - current.z);
            if (isBoundingBoxInsideSphere(candidateBox)) {
                low = mid;
            } else {
                high = mid;
            }
        }
        Vec3 corrected = new Vec3(center.x + dx * low, current.y, center.z + dz * low);
        this.setPos(corrected.x, corrected.y, corrected.z);
        Vec3 outward = new Vec3(dx, 0.0D, dz);
        if (outward.lengthSqr() > 1.0E-8D) {
            outward = outward.normalize();
            Vec3 motion = this.getDeltaMovement();
            double outwardSpeed = motion.dot(outward);
            if (outwardSpeed > 0.0D) {
                this.setDeltaMovement(motion.subtract(outward.scale(outwardSpeed)));
            }
        }
        this.getNavigation().stop();
        this.hasImpulse = true;
    }

    private static double distanceBetweenBoxesSqr(AABB first, AABB second) {
        double x = Math.max(0.0D, Math.max(first.minX - second.maxX, second.minX - first.maxX));
        double y = Math.max(0.0D, Math.max(first.minY - second.maxY, second.minY - first.maxY));
        double z = Math.max(0.0D, Math.max(first.minZ - second.maxZ, second.minZ - first.maxZ));
        return x * x + y * y + z * z;
    }

    public boolean isWithinFairCombatDistance(Player player) {
        return distanceBetweenBoxesSqr(getBoundingBox(), player.getBoundingBox()) <= 9.0D;
    }

    public boolean canFight(Player player) {
        return areBothInHomeRadius(player) && isWithinFairCombatDistance(player);
    }

    public boolean canBeDamagedBy(Player player) {
        return areBothInHomeRadius(player);
    }

    private void spawnSlamShockwave() {
        if (!(this.level() instanceof ServerLevel serverLevel)) return;
        BlockState ground = serverLevel.getBlockState(this.getOnPos());
        if (ground.isAir()) return;
        BlockParticleOption debris = new BlockParticleOption(ParticleTypes.BLOCK, ground);
        double reach = this.getBbWidth() * 0.5D + Math.sqrt(LEAP_HIT_RADIUS_SQR);
        for (double radius : new double[] { reach * 0.5D, reach }) {
            for (int i = 0; i < 32; i++) {
                double angle = 2.0D * Math.PI * i / 32;
                serverLevel.sendParticles(debris, this.getX() + Math.cos(angle) * radius, this.getY() + 0.1D, this.getZ() + Math.sin(angle) * radius, 4, 0.1D, 0.05D, 0.1D, 0.15D);
            }
        }
        serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.6F, 1.4F);
    }

    private DamageSource slamDamageSource() {
        return new DamageSource(this.damageSources().mobAttack(this).typeHolder(), this) {
            @Override
            public Component getLocalizedDeathMessage(LivingEntity victim) {
                return Component.translatableWithFallback("death.thelivingwaystones.fast_travel", "%s tried to fast travel", victim.getDisplayName());
            }
        };
    }

    private void applySlamDamage(LivingEntity victim) {
        if (!canTarget(victim)) return;
        if (distanceBetweenBoxesSqr(this.getBoundingBox(), victim.getBoundingBox()) > LEAP_HIT_RADIUS_SQR) return;
        float slamDamage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        boolean damaged = victim.hurt(slamDamageSource(), slamDamage);
        if (damaged) {
            victim.knockback(0.85D, this.getX() - victim.getX(), this.getZ() - victim.getZ());
        }
    }

    private boolean shouldDropBlockAsItem(BlockPos pos, BlockState state) {
        if (state.isAir() || state.canBeReplaced() || state.liquid() || state.getBlock() instanceof LiquidBlock) return false;
        if (state.getDestroySpeed(this.level(), pos) < 0.0F) return false;
        Block block = state.getBlock();
        if (block == Blocks.BEDROCK || block == Blocks.BARRIER || block == Blocks.END_PORTAL || block == Blocks.END_PORTAL_FRAME
                || block == Blocks.END_GATEWAY || block == Blocks.NETHER_PORTAL || block == Blocks.COMMAND_BLOCK
                || block == Blocks.CHAIN_COMMAND_BLOCK || block == Blocks.REPEATING_COMMAND_BLOCK || block == Blocks.STRUCTURE_BLOCK
                || block == Blocks.JIGSAW || block == Blocks.BUBBLE_COLUMN || block == Blocks.WATER || block == Blocks.LAVA
                || block == Blocks.FIRE || block == Blocks.SOUL_FIRE) return false;
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        return id == null || !id.getNamespace().equals("waystones");
    }

    private boolean isHomeObscured(BlockPos home) {
        BlockState bottom = this.level().getBlockState(home);
        BlockState top = this.level().getBlockState(home.above());
        boolean bottomBlocked = !bottom.isAir() && !bottom.canBeReplaced();
        boolean topBlocked = !top.isAir() && !top.canBeReplaced();
        return bottomBlocked || topBlocked;
    }

    private void forceClearBlock(BlockPos pos) {
        if (this.level().isClientSide()) return;
        BlockState state = this.level().getBlockState(pos);
        if (state.isAir()) return;
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id != null && id.getNamespace().equals("waystones")) return;
        if (shouldDropBlockAsItem(pos, state)) {
            BlockEntity be = this.level().getBlockEntity(pos);
            if (this.level() instanceof ServerLevel serverLevel) {
                Block.dropResources(state, serverLevel, pos, be, this, this.getMainHandItem());
                serverLevel.levelEvent(2001, pos, Block.getId(state));
            }
        } else if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 12, 0.3D, 0.3D, 0.3D, 0.02D);
        }
        this.level().removeBlockEntity(pos);
        this.level().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    private void clearHomeSpaceForRestore(BlockPos home) {
        forceClearBlock(home);
        forceClearBlock(home.above());
    }

    private void teleportHomeForCollapse() {
        BlockPos home = getHomePos();
        double hx = home.getX() + 0.5D;
        double hy = home.getY();
        double hz = home.getZ() + 0.5D;
        if (this.level() instanceof ServerLevel serverLevel) {
            spawnTeleportBurst(serverLevel, this.position());
        }
        clearHomeSpaceForRestore(home);
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.teleportTo(hx, hy, hz);
        lockYawZero();
        if (this.level() instanceof ServerLevel serverLevel) {
            spawnTeleportBurst(serverLevel, new Vec3(hx, hy, hz));
        }
        beginCollapse(hx, hy, hz);
    }

    private void beginCollapse(double x, double y, double z) {
        BlockPos home = this.hasHomePos ? getHomePos() : BlockPos.containing(x, y, z);
        clearHomeSpaceForRestore(home);
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.moveTo(x, y, z, 0.0F, 0.0F);
        lockYawZero();
        this.setNoAi(true);
        this.collapseTicks = 0;
        this.entityData.set(DEATH_PHASE, PHASE_COLLAPSING);
    }

    private void finishDeath() {
        lockYawZero();
        DamageSource src = this.pendingDeathSource != null ? this.pendingDeathSource : this.damageSources().generic();
        if (src.getEntity() instanceof Player killer) {
            this.lastHurtByPlayer = killer;
            this.lastHurtByPlayerTime = 100;
        }
        this.setHealth(0.0F);
        super.die(src);
        restoreHomeWaystone();
        this.level().broadcastEntityEvent(this, (byte) 60);
        this.remove(Entity.RemovalReason.KILLED);
    }

    private BlockState getWaystoneBlockStateToRestore() {
        String raw = this.entityData.get(WAYSTONE_BLOCK);
        if (raw != null && !raw.isEmpty()) {
            ResourceLocation id = ResourceLocation.tryParse(raw);
            if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
                Block block = BuiltInRegistries.BLOCK.get(id);
                if (block != Blocks.AIR) {
                    return block.defaultBlockState();
                }
            }
        }
        ResourceLocation fallback = new ResourceLocation("waystones", getVariant());
        if (BuiltInRegistries.BLOCK.containsKey(fallback)) {
            return BuiltInRegistries.BLOCK.get(fallback).defaultBlockState();
        }
        return null;
    }

    private void restoreHomeWaystone() {
        if (!this.hasHomePos || this.waystoneRestored) return;
        BlockState state = getWaystoneBlockStateToRestore();
        if (state != null) {
            restoreTwoBlockWaystone(getHomePos(), state);
        }
    }

    private void restoreTwoBlockWaystone(BlockPos home, BlockState baseState) {
        if (this.waystoneRestored) return;
        clearHomeSpaceForRestore(home);
        BlockPos top = home.above();
        if (baseState.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            BlockState lowerState = baseState.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER);
            BlockState upperState = baseState.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
            this.level().setBlock(home, lowerState, Block.UPDATE_ALL);
            this.level().setBlock(top, upperState, Block.UPDATE_ALL);
        } else {
            this.level().setBlock(home, baseState, Block.UPDATE_ALL);
            this.level().setBlock(top, baseState, Block.UPDATE_ALL);
        }
        if (this.savedWaystoneData != null && !this.savedWaystoneData.isEmpty()) {
            BlockEntity be = this.level().getBlockEntity(home);
            if (be != null) {
                CompoundTag copy = this.savedWaystoneData.copy();
                copy.putInt("x", home.getX());
                copy.putInt("y", home.getY());
                copy.putInt("z", home.getZ());
                be.load(copy);
                be.setChanged();
                this.level().sendBlockUpdated(home, baseState, this.level().getBlockState(home), Block.UPDATE_ALL);
            }
        }
        if (!this.savedWaystoneName.isEmpty() && this.level() instanceof ServerLevel serverLevel) {
            WaystoneManager manager = WaystoneManager.get(serverLevel.getServer());
            Optional<IWaystone> existingOpt = manager.getWaystoneAt(serverLevel, home);
            existingOpt.ifPresent(waystone -> tryApplyWaystoneName(manager, waystone, this.savedWaystoneName));
        }
        this.waystoneRestored = true;
    }

    private static void tryApplyWaystoneName(WaystoneManager manager, IWaystone waystone, String name) {
        try {
            Method setNameMethod = waystone.getClass().getMethod("setName", String.class);
            setNameMethod.invoke(waystone, name);
            try {
                Method updateMethod = manager.getClass().getMethod("updateWaystone", IWaystone.class);
                updateMethod.invoke(manager, waystone);
            } catch (NoSuchMethodException ignored) {}
        } catch (ReflectiveOperationException ignored) {}
    }

    private boolean hasClearLeapPath(LivingEntity target) {
        if (!this.getSensing().hasLineOfSight(target)) return false;
        Vec3 start = this.position().add(0.0D, this.getBbHeight() * 0.55D, 0.0D);
        Vec3 end = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
        ClipContext ctx = new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this);
        return this.level().clip(ctx).getType() == HitResult.Type.MISS;
    }

    // STRICT climb detection: ONLY returns true if physically against a wall AND target is higher.
    // This prevents the infinite "I must climb" loop once it reaches the top of the block the player stands at.
    private boolean needsClimb(LivingEntity target) {
        if (target == null) return false;
        double heightDiff = target.getY() - this.getY();
        
        if (this.horizontalCollision && heightDiff > 0.2D) {
            return true;
        }
        return false;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    public boolean onClimbable() {
        return this.isClimbing || super.onClimbable();
    }

    @Override
    public void makeStuckInBlock(BlockState blockState, Vec3 vec3) {
        if (blockState.is(Blocks.COBWEB)) return;
        super.makeStuckInBlock(blockState, vec3);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new ReturnToWaystoneGoal(this));
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LeapOntoTargetGoal(this));
        this.goalSelector.addGoal(2, new ChaseToLeapRangeGoal(this, 1.22D));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, (float) MAX_RADIUS));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new PlayerRadiusTargetGoal(this));
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this));
    }

    @Override
    public void checkDespawn() {}

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_FREEZING) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        return false;
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide() && !this.hasHomePos) {
            setHomePos(this.blockPosition());
        }

        super.tick();

        LivingEntity climbTarget = this.getTarget();
        boolean leapingNow = this.level().isClientSide() ? this.isLeapingClient() : this.isLeaping;

        this.isClimbing = !leapingNow && needsClimb(climbTarget);

        if (this.isClimbing) {
            this.fallDistance = 0.0F;
            this.climbAttemptTicks++;
            
            // CRITICAL FIX: ONLY force upward velocity if we are actively colliding with a wall.
            // If pushed off a ledge, horizontalCollision becomes false, preventing the floating bug.
            if (this.horizontalCollision) {
                Vec3 motion = this.getDeltaMovement();
                if (motion.y < 0.22D) {
                    this.setDeltaMovement(motion.x, 0.22D, motion.z);
                    this.hasImpulse = true;
                }
            }
        } else {
            this.climbAttemptTicks = 0;
        }

        if (this.level().isClientSide()) {
            if (this.isPlayingDeathAnimation()) {
                this.jumpAnimationState.stop();
                this.wakeAnimationState.stop();
                this.deathAnimationState.startIfStopped(this.tickCount);
            } else {
                if (this.tickCount <= 1) {
                    this.wakeAnimationState.startIfStopped(this.tickCount);
                }
                if (isLeapingClient()) {
                    this.jumpAnimationState.startIfStopped(this.tickCount);
                } else {
                    this.jumpAnimationState.stop();
                }
            }
        }

        if (this.level().isClientSide() || this.isDeadOrDying()) {
            return;
        }

        renderHomeSphereDebug();

        int phase = getDeathPhase();

        if (phase != PHASE_COLLAPSING && !this.isClimbing) {
            enforceTerritoryBoundary();
        }

        if (phase == PHASE_COLLAPSING) {
            lockYawZero();
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
            if (++this.collapseTicks >= DEATH_ANIM_TICKS) {
                finishDeath();
            }
            return;
        }

        if (phase == PHASE_RETURNING) {
            this.setTarget(null);
        }

        if (this.leapCooldown > 0) {
            this.leapCooldown--;
        }

        LivingEntity target = this.getTarget();

        if (target != null && !canTarget(target)) {
            this.setTarget(null);
            this.isLeaping = false;
            target = null;
        }

        if (this.isLeaping && this.horizontalCollision && this.fallDistance > 0.5F) {
            this.isLeaping = false;
            this.leapCooldown = Math.max(this.leapCooldown, 14);
        }

        if (this.isLeaping && !this.onGround()) {
            Vec3 motion = this.getDeltaMovement();
            if (motion.y < 0.0D) {
                double slammedY = Math.max(motion.y - 0.14D, -1.85D);
                this.setDeltaMovement(motion.x, slammedY, motion.z);
                this.hasImpulse = true;
            }
        }

        if (this.isLeaping && this.onGround()) {
            this.isLeaping = false;
            LivingEntity victim = this.leapTarget;
            this.leapTarget = null;
            spawnSlamShockwave();
            if (canTarget(victim)) {
                applySlamDamage(victim);
            }
        }

        this.entityData.set(LEAPING, this.isLeaping);
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide() && this.hasHomePos && getDeathPhase() == PHASE_ALIVE && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.pendingDeathSource = source;
            this.setHealth(1.0F);
            this.setTarget(null);
            this.entityData.set(DEATH_PHASE, PHASE_RETURNING);
            return;
        }
        super.die(source);
    }

    @Override
    protected void tickDeath() {
        lockYawZero();
        this.deathTime++;
        if (this.deathTime >= DEATH_ANIM_TICKS && !this.level().isClientSide() && !this.isRemoved()) {
            restoreHomeWaystone();
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(Entity.RemovalReason.KILLED);
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (getDeathPhase() != PHASE_ALIVE && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        LivingEntity attacker = getLivingAttacker(source);
        if (attacker != null && !canBeDamagedBy(attacker, source)) {
            return false;
        }
        boolean accepted = super.hurt(source, amount);
        if (accepted && this.isAlive() && getDeathPhase() == PHASE_ALIVE && attacker != null && canTarget(attacker)) {
            if (attacker instanceof Player) {
                this.setTarget(attacker);
            } else if (attacker instanceof Mob) {
                Player player = findNearestPlayerInTerritory();
                this.setTarget(player != null ? player : attacker);
            }
        }
        return accepted;
    }

    private Player findNearestPlayerInTerritory() {
        Vec3 center = getHomeCenter();
        double searchRadius = MAX_RADIUS + 2.0D;
        AABB box = new AABB(center.x - searchRadius, -3.0E7D, center.z - searchRadius, center.x + searchRadius, 3.0E7D, center.z + searchRadius);
        return this.level().getEntitiesOfClass(Player.class, box, this::canTarget).stream()
                .min(Comparator.comparingDouble(player -> this.distanceToSqr(player)))
                .orElse(null);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("MimicVariant", getVariant());
        tag.putString("WaystoneBlock", this.entityData.get(WAYSTONE_BLOCK));
        tag.putString("SavedWaystoneName", this.savedWaystoneName);
        tag.putBoolean("WaystoneRestored", this.waystoneRestored);
        if (this.savedWaystoneData != null && !this.savedWaystoneData.isEmpty()) {
            tag.put("SavedWaystoneData", this.savedWaystoneData.copy());
        }
        BlockPos home = getHomePos();
        tag.putInt("HomeX", home.getX());
        tag.putInt("HomeY", home.getY());
        tag.putInt("HomeZ", home.getZ());
        tag.putBoolean("HasHomePos", this.hasHomePos);
        if (this.homeDimension != null) {
            tag.putString("HomeDimension", this.homeDimension.location().toString());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("MimicVariant")) {
            setVariant(tag.getString("MimicVariant"));
        }
        if (tag.contains("WaystoneBlock")) {
            this.entityData.set(WAYSTONE_BLOCK, tag.getString("WaystoneBlock"));
        }
        if (tag.contains("SavedWaystoneName")) {
            this.savedWaystoneName = tag.getString("SavedWaystoneName");
        }
        this.waystoneRestored = tag.getBoolean("WaystoneRestored");
        if (tag.contains("SavedWaystoneData", CompoundTag.TAG_COMPOUND)) {
            this.savedWaystoneData = tag.getCompound("SavedWaystoneData").copy();
        }
        if (tag.contains("HomeDimension")) {
            ResourceLocation dimensionId = ResourceLocation.tryParse(tag.getString("HomeDimension"));
            if (dimensionId != null) {
                this.homeDimension = ResourceKey.create(Registries.DIMENSION, dimensionId);
            }
        }
        if (tag.getBoolean("HasHomePos")) {
            if (this.homeDimension == null) {
                this.homeDimension = this.level().dimension();
            }
            setHomePos(new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ")));
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 55.0D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.FOLLOW_RANGE, MAX_RADIUS);
    }

    private static class PlayerRadiusTargetGoal extends Goal {
        private final WaystoneMimicEntity mimic;

        public PlayerRadiusTargetGoal(WaystoneMimicEntity mimic) {
            this.mimic = mimic;
            this.setFlags(EnumSet.of(Flag.TARGET));
        }

        private Player findNearestPlayer() {
            return mimic.findNearestPlayerInTerritory();
        }

        @Override
        public boolean canUse() {
            return mimic.getDeathPhase() == PHASE_ALIVE && mimic.isMimicInsideTerritory() && findNearestPlayer() != null;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = mimic.getTarget();
            return mimic.getDeathPhase() == PHASE_ALIVE && target instanceof Player && mimic.canTarget(target);
        }

        @Override
        public void start() {
            Player player = findNearestPlayer();
            if (player != null) {
                mimic.setTarget(player);
            }
        }

        @Override
        public void tick() {
            Player player = findNearestPlayer();
            if (player != null && player != mimic.getTarget()) {
                mimic.setTarget(player);
            }
        }
    }

    private static class ChaseToLeapRangeGoal extends Goal {
        private final WaystoneMimicEntity mimic;
        private final double speedModifier;
        private int repathTimer = 0;
        private int stuckTicks = 0;
        private Vec3 lastPos = Vec3.ZERO;
        private BlockPos lastClimbTargetPos = BlockPos.ZERO;
        private int noGainTicks = 0;
        private double lastClimbY = 0.0D;

        public ChaseToLeapRangeGoal(WaystoneMimicEntity mimic, double speedModifier) {
            this.mimic = mimic;
            this.speedModifier = speedModifier;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = mimic.getTarget();
            return mimic.getDeathPhase() == PHASE_ALIVE && !mimic.isLeaping && mimic.canTarget(target);
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            this.repathTimer = 0;
            this.stuckTicks = 0;
            this.lastPos = mimic.position();
        }

        @Override
        public void stop() {
            mimic.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = mimic.getTarget();
            if (!mimic.canTarget(target)) {
                mimic.getNavigation().stop();
                return;
            }

            mimic.getLookControl().setLookAt(target, 30.0F, 30.0F);

            if (mimic.needsClimb(target)) {
                mimic.getNavigation().stop();
                
                BlockPos targetBlock = target.blockPosition();
                if (!targetBlock.equals(this.lastClimbTargetPos) || this.repathTimer <= 0) {
                    this.lastClimbTargetPos = targetBlock;
                    this.repathTimer = 8;
                    mimic.getMoveControl().setWantedPosition(
                            target.getX(),
                            target.getY(),
                            target.getZ(),
                            this.speedModifier);
                }

                if (mimic.getY() - this.lastClimbY < 0.15D && mimic.horizontalCollision) {
                    this.noGainTicks++;
                } else {
                    this.noGainTicks = 0;
                    this.lastClimbY = mimic.getY();
                }

                if (this.noGainTicks > 40 && mimic.onGround()) {
                    mimic.getJumpControl().jump();
                    this.noGainTicks = 20;
                }

                return;
            }

            if (--this.repathTimer <= 0) {
                this.repathTimer = 6;
                mimic.getNavigation().moveTo(target, this.speedModifier);
            }

            if (mimic.position().distanceToSqr(this.lastPos) < 0.01D) {
                this.stuckTicks++;

                if (this.stuckTicks >= 10 && mimic.onGround()) {
                    mimic.getJumpControl().jump();

                    Vec3 dir = new Vec3(
                            target.getX() - mimic.getX(),
                            0.0D,
                            target.getZ() - mimic.getZ()).normalize();

                    mimic.push(dir.x * 0.16D, 0.0D, dir.z * 0.16D);

                    this.repathTimer = 0;
                    this.stuckTicks = 0;
                }
            } else {
                this.stuckTicks = 0;
                this.lastPos = mimic.position();
            }
        }
    }

    private static class LeapOntoTargetGoal extends Goal {
        private final WaystoneMimicEntity mimic;

        public LeapOntoTargetGoal(WaystoneMimicEntity mimic) {
            this.mimic = mimic;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (mimic.getDeathPhase() != PHASE_ALIVE || mimic.leapCooldown > 0 || !mimic.onGround() || mimic.isInWaterOrBubble() || !mimic.isMimicInsideTerritory()) {
                return false;
            }
            LivingEntity target = mimic.getTarget();
            if (!mimic.canTarget(target)) return false;
            
            double dy = target.getY() - mimic.getY();
            double horizDistSqr = (target.getX() - mimic.getX()) * (target.getX() - mimic.getX()) + (target.getZ() - mimic.getZ()) * (target.getZ() - mimic.getZ());
            
            if (dy > LEAP_MAX_HEIGHT) return false;
            
            // Allow leaping up onto the block the player is standing on if very close
            boolean isCloseRangeLeap = horizDistSqr <= 3.0D && dy >= -1.0D && dy <= 2.0D;
            
            if (!isCloseRangeLeap) {
                if (mimic.isClimbing || mimic.needsClimb(target)) return false;
                if (!mimic.hasClearLeapPath(target)) return false;
            }
            
            double distSqr = mimic.distanceToSqr(target);
            return distSqr <= LEAP_MAX_RANGE * LEAP_MAX_RANGE;
        }

        @Override
        public void start() {
            LivingEntity target = mimic.getTarget();
            if (!mimic.canTarget(target)) return;
            mimic.getNavigation().stop();
            mimic.getLookControl().setLookAt(target, 30.0F, 30.0F);
            
            double dx = target.getX() - mimic.getX();
            double dz = target.getZ() - mimic.getZ();
            double horizDist = Math.sqrt(dx * dx + dz * dz);
            
            double vy = 0.85D;
            double launchSpeed;
            
            // CRITICAL FIX: Close-range leaps need a fixed horizontal burst to actually reach the player's block.
            // The old math made it jump straight up and fall back down at close range.
            if (horizDist < 1.5D) {
                launchSpeed = 0.45D; 
            } else {
                double desiredSpeed = horizDist / 12.0D;
                launchSpeed = Math.max(0.3D, Math.min(desiredSpeed, 1.1D));
            }
            
            double vx = (dx / Math.max(horizDist, 0.01D)) * launchSpeed;
            double vz = (dz / Math.max(horizDist, 0.01D)) * launchSpeed;
            
            mimic.setDeltaMovement(vx, vy, vz);
            mimic.leapTarget = target;
            mimic.hasImpulse = true;
            mimic.isLeaping = true;
            mimic.leapCooldown = 32;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }

    private static class ReturnToWaystoneGoal extends Goal {
        private final WaystoneMimicEntity mimic;
        private int airTicks = 0;
        private int landedSettleTicks = 0;
        private boolean pendingTeleport = false;
        private int repathTimer = 0;
        private int stuckTicks = 0;
        private int totalWalkTicks = 0;
        private Vec3 lastPos = Vec3.ZERO;

        public ReturnToWaystoneGoal(WaystoneMimicEntity mimic) {
            this.mimic = mimic;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mimic.getDeathPhase() == PHASE_RETURNING;
        }

        @Override
        public boolean canContinueToUse() {
            return mimic.getDeathPhase() == PHASE_RETURNING;
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }

        @Override
        public void start() {
            this.airTicks = 0;
            this.landedSettleTicks = 0;
            this.pendingTeleport = false;
            this.repathTimer = 0;
            this.stuckTicks = 0;
            this.totalWalkTicks = 0;
            this.lastPos = mimic.position();
            mimic.getNavigation().stop();
        }

        private void queueFallThenTeleport() {
            this.pendingTeleport = true;
            mimic.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (mimic.isLeaping || !mimic.onGround()) {
                mimic.getNavigation().stop();
                this.airTicks++;
                if (this.airTicks < 100) return;
                mimic.teleportHomeForCollapse();
                return;
            }
            if (this.pendingTeleport) {
                if (++this.landedSettleTicks < 8) return;
                mimic.teleportHomeForCollapse();
                return;
            }
            BlockPos home = mimic.getHomePos();
            double hx = home.getX() + 0.5D;
            double hy = home.getY();
            double hz = home.getZ() + 0.5D;
            double dx = hx - mimic.getX();
            double dz = hz - mimic.getZ();
            double dy = Math.abs(hy - mimic.getY());
            double distSqr = dx * dx + dz * dz;
            this.totalWalkTicks++;
            if (mimic.isHomeObscured(home)) {
                queueFallThenTeleport();
                return;
            }
            if (dy > 4.5D || this.totalWalkTicks > 240) {
                queueFallThenTeleport();
                return;
            }
            if (distSqr <= 0.64D && dy <= 1.5D) {
                mimic.beginCollapse(hx, hy, hz);
                return;
            }
            if (--this.repathTimer <= 0) {
                this.repathTimer = 10;
                Path path = mimic.getNavigation().createPath(home, 1);
                if (path == null || !path.canReach()) {
                    queueFallThenTeleport();
                    return;
                }
                mimic.getNavigation().moveTo(path, 1.08D);
            }
            if (mimic.position().distanceToSqr(this.lastPos) < 0.015D) {
                this.stuckTicks++;
                if (this.stuckTicks == 8) {
                    mimic.getJumpControl().jump();
                    Vec3 dir = new Vec3(hx - mimic.getX(), 0.0D, hz - mimic.getZ());
                    if (dir.lengthSqr() > 1.0E-4D) {
                        dir = dir.normalize();
                        mimic.push(dir.x * 0.14D, 0.0D, dir.z * 0.14D);
                    }
                    this.repathTimer = 0;
                } else if (this.stuckTicks >= 26) {
                    queueFallThenTeleport();
                }
            } else {
                this.stuckTicks = 0;
                this.lastPos = mimic.position();
            }
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (getTarget() != null && !canTarget(getTarget())) {
            setTarget(null);
            getNavigation().stop();
        }
    }

    private static final boolean DEBUG_HOME_SPHERE = false;

    private void renderHomeSphereDebug() {
        if (!DEBUG_HOME_SPHERE || !(this.level() instanceof ServerLevel serverLevel) || !this.hasHomePos || this.tickCount % 10 != 0) {
            return;
        }
        Vec3 center = getHomeCenter();
        int segments = 24;
        int minY = serverLevel.getMinBuildHeight();
        int maxY = serverLevel.getMaxBuildHeight();
        for (int i = 0; i < segments; i++) {
            double angle = 2.0D * Math.PI * i / segments;
            double x = MAX_RADIUS * Math.cos(angle);
            double z = MAX_RADIUS * Math.sin(angle);
            for (int y = minY; y < maxY; y += 8) {
                serverLevel.sendParticles(ParticleTypes.END_ROD, center.x + x, y, center.z + z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        for (int y = minY; y < maxY; y += 16) {
            for (int i = 0; i < segments; i++) {
                double angle = 2.0D * Math.PI * i / segments;
                double x = MAX_RADIUS * Math.cos(angle);
                double z = MAX_RADIUS * Math.sin(angle);
                serverLevel.sendParticles(ParticleTypes.END_ROD, center.x + x, y, center.z + z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }
}