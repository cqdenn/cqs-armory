package com.example.cqsarmory.data.entity.living;

import com.example.cqsarmory.utils.CQtils;
import com.example.cqsarmory.registry.EntityRegistry;
import io.redspace.ironsspellbooks.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import io.redspace.ironsspellbooks.entity.spells.fireball.SmallMagicFireball;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

public class ScorchedBlaze extends Blaze implements GeoEntity {
    public static final int ROD_COUNT = 4;
    public static final float ROD_MAX_HEALTH = 250f;
    public static final double RING_RADIUS = 8.0;
    public static final int ROD_FLIGHT_TICKS = 30;
    public static final int NORMAL_STRETCH_TICKS = 150;

    private static final List<EntityDataAccessor<Float>> DATA_ROD_HEALTH = List.of(
            SynchedEntityData.defineId(ScorchedBlaze.class, EntityDataSerializers.FLOAT),
            SynchedEntityData.defineId(ScorchedBlaze.class, EntityDataSerializers.FLOAT),
            SynchedEntityData.defineId(ScorchedBlaze.class, EntityDataSerializers.FLOAT),
            SynchedEntityData.defineId(ScorchedBlaze.class, EntityDataSerializers.FLOAT));
    private static final EntityDataAccessor<BlockPos> DATA_SPECIAL_CENTER = SynchedEntityData.defineId(ScorchedBlaze.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Byte> DATA_SPECIAL_RODS = SynchedEntityData.defineId(ScorchedBlaze.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> DATA_SPECIAL_START = SynchedEntityData.defineId(ScorchedBlaze.class, EntityDataSerializers.LONG);
    private static final List<EntityDataAccessor<BlockPos>> DATA_ROD_SPOTS = List.of(
            SynchedEntityData.defineId(ScorchedBlaze.class, EntityDataSerializers.BLOCK_POS),
            SynchedEntityData.defineId(ScorchedBlaze.class, EntityDataSerializers.BLOCK_POS),
            SynchedEntityData.defineId(ScorchedBlaze.class, EntityDataSerializers.BLOCK_POS),
            SynchedEntityData.defineId(ScorchedBlaze.class, EntityDataSerializers.BLOCK_POS));
    private static final int GROUND_SEARCH_UP = 2;
    private static final int GROUND_SEARCH_DOWN = 8;
    private static final EntityDataAccessor<Integer> DATA_SPECIAL = SynchedEntityData.defineId(ScorchedBlaze.class, EntityDataSerializers.INT);
    private static final Set<ScorchedBlazeSpecialType> NEVER_PICKED = EnumSet.of(ScorchedBlazeSpecialType.FIRE_WALL, ScorchedBlazeSpecialType.FIRE_FOUNTAIN);
    private static final byte ALL_RODS = (1 << ROD_COUNT) - 1;
    private static final double ROD_DOCK_HEIGHT = 1.0;
    private static final float DAMAGE_REDUCTION_PER_ROD = 0.15f;
    private static final float DAMAGE_LIMIT = 0.025f;
    private static final float DAMAGE_MULTIPLIER_ABOVE_LIMIT = 0.3f;
    private static final float SPIN_DEGREES_PER_TICK = 4.5f;
    private static final int TICKS_PER_TURN = 80;
    // The charging fireball is drawn this far above the hitbox.
    private static final double CULLING_MARGIN = 5.0;

    private static final Vec3[] DOCKED_OFFSETS = {
            new Vec3(-1.125, ROD_DOCK_HEIGHT, 1.125),
            new Vec3(1.125, ROD_DOCK_HEIGHT, 1.125),
            new Vec3(-1.125, ROD_DOCK_HEIGHT, -1.125),
            new Vec3(1.125, ROD_DOCK_HEIGHT, -1.125)
    };

    private static final Vec3 MOUTH_OFFSET = new Vec3(0, 1.875, 0.75);

    private final ServerBossEvent bossEvent;
    @Nullable
    private ScorchedBlazeSpecial activeSpecial;
    @Nullable
    private ScorchedBlazeAttack activeAttack;
    private int normalTicksLeft = NORMAL_STRETCH_TICKS;

    public ScorchedBlaze(EntityType<? extends Blaze> entityType, Level level) {
        super(entityType, level);
        this.count = 0;
        this.bossEvent = new ServerBossEvent(this.bossBarTitle(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    }

    public static AttributeSupplier.Builder prepareAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.5)
                .add(Attributes.MAX_HEALTH, 1000.0)
                .add(Attributes.ARMOR, 20)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.MOVEMENT_SPEED, .4)
                .add(Attributes.ENTITY_INTERACTION_RANGE, 3);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        for (EntityDataAccessor<Float> health : DATA_ROD_HEALTH) {
            builder.define(health, ROD_MAX_HEALTH);
        }
        builder.define(DATA_SPECIAL_CENTER, BlockPos.ZERO);
        builder.define(DATA_SPECIAL_RODS, ALL_RODS);
        builder.define(DATA_SPECIAL_START, 0L);
        for (EntityDataAccessor<BlockPos> spot : DATA_ROD_SPOTS) {
            builder.define(spot, BlockPos.ZERO);
        }
        builder.define(DATA_SPECIAL, -1);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new ScorchedBlazeSpecialGoal());
        this.goalSelector.addGoal(2, new ScorchedBlazeAttackGoal());
        this.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1.0));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0, 0.0F));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_SPECIAL.equals(key)) {
            int special = this.entityData.get(DATA_SPECIAL);
            this.activeSpecial = special < 0 ? null : ScorchedBlazeSpecialType.values()[special].create(this);
        }
    }

    int count;

    @Override
    public void tick() {
        super.tick();

        /*if (this.tickCount % 100 == 0) {
            this.count +=1;
            if (count == 4) count = 0;

            if (!this.level().isClientSide) {
                switch (count) {
                    case 0:
                        this.triggerAnim("attack", "attack_rods");
                        break;
                    case 1:
                        this.triggerAnim("attack", "spell_raise");
                        break;
                    case 2:
                        this.triggerAnim("attack", "spell_charge");
                        break;
                    case 3:
                        this.triggerAnim("attack", "spell_burst");
                        break;
                }
            }

        }*/

        if (this.activeSpecial != null) {
            this.tickSpecial();
        }
    }

    public int specialAttackTicks() {
        return (int) (this.level().getGameTime() - this.entityData.get(DATA_SPECIAL_START)) - ROD_FLIGHT_TICKS;
    }

    private void tickSpecial() {
        int attackTicks = this.specialAttackTicks();
        if (!this.level().isClientSide && ROD_FLIGHT_TICKS + attackTicks + 1 >= this.activeSpecialType().durationTicks) {
            this.endSpecial();
        } else if (attackTicks >= 0) {
            this.activeSpecial.tickAttack(attackTicks);
        }
    }

    void endSpecial() {
        this.activeSpecial.stop();
        this.entityData.set(DATA_SPECIAL, -1);
        this.normalTicksLeft = NORMAL_STRETCH_TICKS;
    }

    private ScorchedBlazeSpecialType activeSpecialType() {
        return ScorchedBlazeSpecialType.values()[this.entityData.get(DATA_SPECIAL)];
    }

    public void startSpecial(ScorchedBlazeSpecialType type) {
        this.entityData.set(DATA_SPECIAL_CENTER, this.blockPosition());
        List<Integer> liveRods = this.liveRods();
        this.entityData.set(DATA_SPECIAL_RODS, (byte) liveRods.stream().mapToInt(rod -> 1 << rod).sum());
        this.entityData.set(DATA_SPECIAL_START, this.level().getGameTime());
        for (int slot = 0; slot < liveRods.size(); slot++) {
            double angle = 2 * Math.PI * slot / liveRods.size();
            this.entityData.set(DATA_ROD_SPOTS.get(liveRods.get(slot)), this.groundSpot(new Vec3(Math.sin(angle), 0, Math.cos(angle))));
        }
        this.entityData.set(DATA_SPECIAL, type.ordinal());
        List<Integer> returningRods = this.rodEntities().stream().map(ScorchedBlazeRod::getIndex).toList();
        for (int rod : liveRods) {
            if (!returningRods.contains(rod)) {
                this.level().addFreshEntity(new ScorchedBlazeRod(this, rod));
            }
        }
        this.triggerAnim("attack", "spell_raise");
    }

    @Nullable
    public ScorchedBlazeSpecial activeSpecial() {
        return this.activeSpecial;
    }

    public void startAttack(ScorchedBlazeAttack attack) {
        this.activeAttack = attack;
    }

    @Nullable
    public ScorchedBlazeAttack activeAttack() {
        return this.activeAttack;
    }

    public boolean rodsOut() {
        return this.activeSpecial != null;
    }

    public List<ScorchedBlazeSpecialType> castableSpecials() {
        int rods = this.liveRodCount();
        return Arrays.stream(ScorchedBlazeSpecialType.values())
                .filter(type -> !NEVER_PICKED.contains(type) && type.minRods <= rods && rods <= type.maxRods)
                .toList();
    }

    private boolean isSpecialDue() {
        return this.activeSpecial == null && this.getTarget() != null && this.normalTicksLeft <= 0 && !this.castableSpecials().isEmpty();
    }

    public Vec3 specialCenter() {
        return Vec3.atBottomCenterOf(this.entityData.get(DATA_SPECIAL_CENTER));
    }

    public List<Integer> specialRods() {
        int specialRods = this.entityData.get(DATA_SPECIAL_RODS);
        return IntStream.range(0, ROD_COUNT).filter(rod -> (specialRods & (1 << rod)) != 0).boxed().toList();
    }

    public Vec3 ringPosition(int rod) {
        return Vec3.atBottomCenterOf(this.entityData.get(DATA_ROD_SPOTS.get(rod)));
    }

    private BlockPos groundSpot(Vec3 direction) {
        EntityDimensions rodSize = EntityRegistry.SCORCHED_BLAZE_ROD.get().getDimensions();
        Vec3 center = this.position();
        for (int distance = (int) RING_RADIUS; distance > 0; distance--) {
            BlockPos column = BlockPos.containing(center.add(direction.scale(distance)));
            for (int dy = GROUND_SEARCH_UP; dy >= -GROUND_SEARCH_DOWN; dy--) {
                BlockPos spot = column.above(dy);
                if (this.isGroundSpot(rodSize, spot) && this.hasClearPath(rodSize, center, spot)) {
                    return spot;
                }
            }
        }
        return this.blockPosition();
    }

    private boolean isGroundSpot(EntityDimensions rodSize, BlockPos spot) {
        BlockPos below = spot.below();
        return this.level().getBlockState(below).isFaceSturdy(this.level(), below, Direction.UP)
                && this.level().noCollision(rodSize.makeBoundingBox(Vec3.atBottomCenterOf(spot)));
    }

    private boolean hasClearPath(EntityDimensions rodSize, Vec3 center, BlockPos spot) {
        Vec3 halfHeight = new Vec3(0, rodSize.height() / 2, 0);
        ClipContext path = new ClipContext(center.add(halfHeight), Vec3.atBottomCenterOf(spot).add(halfHeight), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this);
        return this.level().clip(path).getType() == HitResult.Type.MISS;
    }

    public List<Integer> liveRods() {
        return IntStream.range(0, ROD_COUNT).filter(this::isRodAlive).boxed().toList();
    }

    public List<ScorchedBlazeRod> rodEntities() {
        return this.level().getEntitiesOfClass(ScorchedBlazeRod.class, this.getBoundingBox().inflate(2 * RING_RADIUS), rod -> rod.isAlive() && rod.getOwner() == this);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(CULLING_MARGIN);
    }

    Vec3 dockedPosition(int rod) {
        return this.position().add(DOCKED_OFFSETS[rod].yRot(-this.dockedYaw() * Mth.DEG_TO_RAD));
    }

    float dockedYaw() {
        return this.yBodyRot - this.rodSpin(1) * Mth.RAD_TO_DEG;
    }

    public float rodSpin(float partialTick) {
        return -(this.level().getGameTime() % TICKS_PER_TURN + partialTick - 1) * SPIN_DEGREES_PER_TICK * Mth.DEG_TO_RAD;
    }

    public float getRodHealth(int index) {
        return this.entityData.get(DATA_ROD_HEALTH.get(index));
    }

    public boolean isRodAlive(int index) {
        return this.getRodHealth(index) > 0;
    }

    public int liveRodCount() {
        return this.liveRods().size();
    }

    public float damageReduction() {
        return DAMAGE_REDUCTION_PER_ROD * this.liveRodCount();
    }

    public void setRodHealth(int index, float health) {
        this.entityData.set(DATA_ROD_HEALTH.get(index), health);
        this.bossEvent.setName(this.bossBarTitle());
        if (health <= 0 && this.activeSpecial != null) {
            this.activeSpecial.onRodDestroyed();
        }
    }

    void takeRodDamage(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player player) {
            this.setLastHurtByPlayer(player);
        }
        this.setHealth(this.getHealth() - amount);
        if (this.isDeadOrDying()) {
            this.die(source);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() == this) {
            return false;
        }
        amount *= 1 - this.damageReduction();
        float limit = this.getMaxHealth() * DAMAGE_LIMIT;
        if (!this.rodsOut() && amount > limit) {
            amount = limit + (amount - limit) * DAMAGE_MULTIPLIER_ABOVE_LIMIT;
        }
        return super.hurt(source, amount);
    }

    public Component bossBarTitle() {
        return Component.translatable("entity.cqs_armory.scorched_blaze.boss_bar", Math.round(this.damageReduction() * 100));
    }

    @Override
    public float maxUpStep() {
        return this.activeAttack instanceof ScorchedBlazeDash ? 1 : super.maxUpStep();
    }

    @Override
    protected void customServerAiStep() {
        Vec3 movement = this.getDeltaMovement();
        super.customServerAiStep();
        if (this.activeAttack instanceof ScorchedBlazeMove) {
            // Blazes rise toward a target above them.
            this.setDeltaMovement(movement);
        }
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (this.activeSpecial == null && this.getTarget() != null && this.normalTicksLeft > 0) {
            this.normalTicksLeft--;
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide && this.activeSpecial != null) {
            this.endSpecial();
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (!this.level().isClientSide && this.activeSpecial != null) {
            this.activeSpecial.stop();
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag health = new ListTag();
        for (int i = 0; i < ROD_COUNT; i++) {
            health.add(FloatTag.valueOf(this.getRodHealth(i)));
        }
        tag.put("RodHealth", health);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ListTag health = tag.getList("RodHealth", Tag.TAG_FLOAT);
        if (health.size() == ROD_COUNT) {
            for (int i = 0; i < ROD_COUNT; i++) {
                this.entityData.set(DATA_ROD_HEALTH.get(i), health.getFloat(i));
            }
        }
        this.bossEvent.setName(this.bossBarTitle());
    }

    @Override
    public boolean isOnFire() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            if (this.isDeadOrDying()) {
                return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation.scorched_blaze.death"));
            }
            if (state.isMoving()) {
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation.scorched_blaze.move"));
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.scorched_blaze.idle"));
        }));

        controllers.add(new AnimationController<>(this, "attack", 0, state -> PlayState.STOP)
                .triggerableAnim("attack", RawAnimation.begin().then("animation.scorched_blaze.attack", Animation.LoopType.PLAY_ONCE))
                .triggerableAnim("attack_bite", RawAnimation.begin().then("animation.scorched_blaze.attack_bite", Animation.LoopType.PLAY_ONCE))
                .triggerableAnim("attack_rods", RawAnimation.begin().then("animation.scorched_blaze.attack_rods", Animation.LoopType.PLAY_ONCE))
                .triggerableAnim("spell_raise", RawAnimation.begin().then("animation.scorched_blaze.spell_raise", Animation.LoopType.PLAY_ONCE))
                .triggerableAnim("spell_charge", RawAnimation.begin().then("animation.scorched_blaze.spell_charge", Animation.LoopType.PLAY_ONCE))
                .triggerableAnim("spell_burst", RawAnimation.begin().then("animation.scorched_blaze.spell_burst", Animation.LoopType.PLAY_ONCE)));
    }

    class ScorchedBlazeSpecialGoal extends Goal {
        ScorchedBlazeSpecialGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return ScorchedBlaze.this.isSpecialDue() && ScorchedBlaze.this.activeAttack == null;
        }

        @Override
        public boolean canContinueToUse() {
            return ScorchedBlaze.this.rodsOut();
        }

        @Override
        public void start() {
            List<ScorchedBlazeSpecialType> castable = ScorchedBlaze.this.castableSpecials();
            ScorchedBlaze.this.startSpecial(castable.get(Utils.random.nextInt(castable.size())));
        }
    }

    private enum Attack {
        BITE("attack_bite", 20, 8),
        SPIN("attack_rods", 22, 9),
        BURST("attack", 20, 8, 14, 20);

        final String animation;
        final int lastTick;
        final Set<Integer> hitTicks;

        Attack(String animation, int lastTick, Integer... hitTicks) {
            this.animation = animation;
            this.lastTick = lastTick;
            this.hitTicks = Set.of(hitTicks);
        }
    }

    class ScorchedBlazeAttackGoal extends Goal {
        private static final double MOVE_CLOSER_THAN = 4.0;
        private static final double BITE_REACH = 3.0;
        private static final int BITE_COOLDOWN = 30;
        private static final double SPIN_REACH = 5.0;
        private static final double SPIN_RADIUS = 4.0;
        private static final int SPIN_COOLDOWN = 100;
        private static final float SPIN_DAMAGE = 12f;
        private static final double SPIN_KNOCKBACK = 1.5;
        private static final int BURST_COOLDOWN = 60;
        private static final float FIREBALL_DAMAGE = 8f;
        private static final float FIREBALL_SPEED = 0.8f;

        private static final int TICKS_BEFORE_FIRST_MOVE = 60;
        private static final int MOVE_COOLDOWN = 150;

        private int moveCooldown;
        private int biteCooldown;
        private int spinCooldown;
        private int burstCooldown;

        ScorchedBlazeAttackGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = ScorchedBlaze.this.getTarget();
            return target != null && target.isAlive() && !ScorchedBlaze.this.rodsOut();
        }

        @Override
        public void start() {
            this.moveCooldown = TICKS_BEFORE_FIRST_MOVE;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ScorchedBlaze blaze = ScorchedBlaze.this;
            LivingEntity target = blaze.getTarget();
            if (target == null) {
                return;
            }
            this.moveCooldown = Math.max(0, this.moveCooldown - 1);
            this.biteCooldown = Math.max(0, this.biteCooldown - 1);
            this.spinCooldown = Math.max(0, this.spinCooldown - 1);
            this.burstCooldown = Math.max(0, this.burstCooldown - 1);

            if (blaze.activeAttack == null) {
                this.approach(target);
                if (!blaze.isSpecialDue()) {
                    this.pickAttack(target);
                }
            } else if (blaze.activeAttack.tick(target)) {
                blaze.activeAttack = null;
            }
        }

        @Override
        public void stop() {
            ScorchedBlaze.this.activeAttack = null;
        }

        private void approach(LivingEntity target) {
            ScorchedBlaze blaze = ScorchedBlaze.this;
            blaze.getLookControl().setLookAt(target, 10f, 10f);
            if (blaze.distanceTo(target) > MOVE_CLOSER_THAN) {
                blaze.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
            }
        }

        private void pickAttack(LivingEntity target) {
            double distance = ScorchedBlaze.this.distanceTo(target);
            if (this.moveCooldown == 0) {
                ScorchedBlaze.this.startAttack(Utils.random.nextBoolean() ? new ScorchedBlazeDash(ScorchedBlaze.this) : new ScorchedBlazeBounce(ScorchedBlaze.this));
                this.moveCooldown = MOVE_COOLDOWN;
            } else if (distance <= SPIN_REACH && this.spinCooldown == 0) {
                this.startTimedAttack(Attack.SPIN);
                this.spinCooldown = SPIN_COOLDOWN;
            } else if (distance <= BITE_REACH && this.biteCooldown == 0) {
                this.startTimedAttack(Attack.BITE);
                this.biteCooldown = BITE_COOLDOWN;
            } else if (this.burstCooldown == 0 && ScorchedBlaze.this.hasLineOfSight(target)) {
                this.startTimedAttack(Attack.BURST);
                this.burstCooldown = BURST_COOLDOWN;
            }
        }

        private void startTimedAttack(Attack attack) {
            ScorchedBlaze.this.triggerAnim("attack", attack.animation);
            ScorchedBlaze.this.startAttack(new TimedAttack(attack));
        }

        private class TimedAttack implements ScorchedBlazeAttack {
            private final Attack attack;
            private int ticks;

            TimedAttack(Attack attack) {
                this.attack = attack;
            }

            @Override
            public boolean tick(LivingEntity target) {
                approach(target);
                this.ticks++;
                if (this.attack.hitTicks.contains(this.ticks)) {
                    hit(this.attack, target);
                }
                return this.ticks >= this.attack.lastTick;
            }
        }

        private void hit(Attack attack, LivingEntity target) {
            switch (attack) {
                case BITE -> {
                    if (ScorchedBlaze.this.distanceTo(target) <= BITE_REACH) {
                        ScorchedBlaze.this.doHurtTarget(target);
                    }
                }
                case SPIN -> this.spin();
                case BURST -> this.shoot(target);
            }
        }

        private void spin() {
            ScorchedBlaze blaze = ScorchedBlaze.this;
            for (Entity victim : CQtils.getAttackTargets(blaze.level(), blaze, blaze.getBoundingBox().inflate(SPIN_RADIUS), entity -> blaze.distanceTo(entity) <= SPIN_RADIUS)) {
                if (victim.hurt(blaze.damageSources().mobAttack(blaze), SPIN_DAMAGE) && CQtils.getWholeEntity(victim) instanceof LivingEntity living) {
                    living.knockback(SPIN_KNOCKBACK, blaze.getX() - living.getX(), blaze.getZ() - living.getZ());
                }
            }
        }

        private void shoot(LivingEntity target) {
            ScorchedBlaze blaze = ScorchedBlaze.this;
            Vec3 mouth = blaze.position().add(MOUTH_OFFSET.yRot(-blaze.yBodyRot * Mth.DEG_TO_RAD));
            SmallMagicFireball fireball = new SmallMagicFireball(blaze.level(), blaze);
            fireball.setPos(mouth.subtract(0, fireball.getBbHeight() / 2, 0));
            fireball.setDamage(FIREBALL_DAMAGE);
            fireball.shoot(target.getEyePosition().subtract(mouth).normalize(), FIREBALL_SPEED);
            blaze.level().addFreshEntity(fireball);
        }
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
