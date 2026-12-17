package com.example.cqsarmory.data.entity.living;

import com.example.cqsarmory.utils.CQtils;
import io.redspace.ironsspellbooks.api.util.Utils;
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
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import io.redspace.ironsspellbooks.entity.spells.fireball.SmallMagicFireball;
import io.redspace.skillcasting.relation.Allyship;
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

public class ScorchedBlaze extends Blaze implements GeoEntity {
    public static final int ROD_COUNT = 4;
    public static final float ROD_MAX_HEALTH = 200f;
    public static final double ROD_SPEED = 0.4;
    public static final double RING_RADIUS = 8.0;
    public static final int ROD_FLIGHT_TICKS = 30;
    public static final int NORMAL_STRETCH_TICKS = 300;

    private static final EntityDataAccessor<Byte> DATA_LIVE_RODS = SynchedEntityData.defineId(ScorchedBlaze.class, EntityDataSerializers.BYTE);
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
    private static final byte ALL_RODS = (1 << ROD_COUNT) - 1;
    public static final double ROD_DOCK_HEIGHT = 1.0;

    private static final Vec3[] DOCKED_OFFSETS = {
            new Vec3(-1.125, ROD_DOCK_HEIGHT, 1.125),
            new Vec3(1.125, ROD_DOCK_HEIGHT, 1.125),
            new Vec3(-1.125, ROD_DOCK_HEIGHT, -1.125),
            new Vec3(1.125, ROD_DOCK_HEIGHT, -1.125)
    };

    private final ScorchedBlazeRod[] rods = new ScorchedBlazeRod[ROD_COUNT];
    private final float[] rodHealth = new float[ROD_COUNT];
    private final ServerBossEvent bossEvent;
    @Nullable
    private ScorchedBlazeSpecial activeSpecial;
    private int normalTicksLeft = NORMAL_STRETCH_TICKS;

    public ScorchedBlaze(EntityType<? extends Blaze> entityType, Level level) {
        super(entityType, level);
        this.count = 0;
        for (int i = 0; i < ROD_COUNT; i++) {
            this.rods[i] = new ScorchedBlazeRod(this, i);
            this.rodHealth[i] = ROD_MAX_HEALTH;
        }
        this.setId(ENTITY_COUNTER.getAndAdd(ROD_COUNT + 1) + 1);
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
        builder.define(DATA_LIVE_RODS, ALL_RODS);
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
            if (this.activeSpecial != null) {
                for (ScorchedBlazeRod rod : this.rods) {
                    rod.docked = false;
                }
            }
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
        for (ScorchedBlazeRod rod : this.rods) {
            if (rod.invulnerableTime > 0) {
                rod.invulnerableTime--;
            }
            if (this.activeSpecial == null) {
                Vec3 dock = this.dockedPosition(rod);
                if (rod.docked) {
                    rod.setOldPosAndRot();
                    rod.setPos(dock);
                } else {
                    rod.moveTowards(dock);
                    rod.docked = rod.position().equals(dock);
                }
            }
        }
    }

    private void tickSpecial() {
        int ticks = (int) (this.level().getGameTime() - this.entityData.get(DATA_SPECIAL_START));
        for (ScorchedBlazeRod rod : this.liveRods()) {
            if (ticks < ROD_FLIGHT_TICKS) {
                rod.moveTowards(this.ringPosition(rod));
            } else {
                rod.setOldPosAndRot();
                rod.setPos(this.ringPosition(rod));
            }
        }
        if (ticks >= ROD_FLIGHT_TICKS) {
            this.activeSpecial.tickAttack(ticks - ROD_FLIGHT_TICKS);
        }
        if (!this.level().isClientSide && ticks + 1 >= this.activeSpecialType().durationTicks) {
            this.endSpecial();
        }
    }

    private void endSpecial() {
        this.activeSpecial.stop();
        this.entityData.set(DATA_SPECIAL, -1);
        this.normalTicksLeft = NORMAL_STRETCH_TICKS;
    }

    private ScorchedBlazeSpecialType activeSpecialType() {
        return ScorchedBlazeSpecialType.values()[this.entityData.get(DATA_SPECIAL)];
    }

    public void startSpecial(ScorchedBlazeSpecialType type) {
        this.entityData.set(DATA_SPECIAL_CENTER, this.blockPosition());
        this.entityData.set(DATA_SPECIAL_RODS, this.entityData.get(DATA_LIVE_RODS));
        this.entityData.set(DATA_SPECIAL_START, this.level().getGameTime());
        List<ScorchedBlazeRod> liveRods = this.liveRods();
        for (int slot = 0; slot < liveRods.size(); slot++) {
            double angle = 2 * Math.PI * slot / liveRods.size();
            ScorchedBlazeRod rod = liveRods.get(slot);
            this.entityData.set(DATA_ROD_SPOTS.get(rod.index), this.groundSpot(rod, new Vec3(Math.sin(angle), 0, Math.cos(angle))));
        }
        this.entityData.set(DATA_SPECIAL, type.ordinal());
        this.triggerAnim("attack", "spell_raise");
    }

    @Nullable
    public ScorchedBlazeSpecial activeSpecial() {
        return this.activeSpecial;
    }

    public boolean rodsOut() {
        return this.activeSpecial != null;
    }

    public List<ScorchedBlazeSpecialType> castableSpecials() {
        return Arrays.stream(ScorchedBlazeSpecialType.values()).filter(type -> type.minRods <= this.liveRodCount()).toList();
    }

    public Vec3 specialCenter() {
        return Vec3.atBottomCenterOf(this.entityData.get(DATA_SPECIAL_CENTER));
    }

    public List<ScorchedBlazeRod> specialRods() {
        int specialRods = this.entityData.get(DATA_SPECIAL_RODS);
        return Arrays.stream(this.rods).filter(rod -> (specialRods & (1 << rod.index)) != 0).toList();
    }

    public Vec3 ringPosition(ScorchedBlazeRod rod) {
        return Vec3.atBottomCenterOf(this.entityData.get(DATA_ROD_SPOTS.get(rod.index)));
    }

    private BlockPos groundSpot(ScorchedBlazeRod rod, Vec3 direction) {
        Vec3 center = this.position();
        for (int distance = (int) RING_RADIUS; distance > 0; distance--) {
            BlockPos column = BlockPos.containing(center.add(direction.scale(distance)));
            for (int dy = GROUND_SEARCH_UP; dy >= -GROUND_SEARCH_DOWN; dy--) {
                BlockPos spot = column.above(dy);
                if (this.isGroundSpot(rod, spot) && this.hasClearPath(rod, center, spot)) {
                    return spot;
                }
            }
        }
        return this.blockPosition();
    }

    private boolean isGroundSpot(ScorchedBlazeRod rod, BlockPos spot) {
        BlockPos below = spot.below();
        return this.level().getBlockState(below).isFaceSturdy(this.level(), below, Direction.UP)
                && this.level().noCollision(rod.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(spot)));
    }

    private boolean hasClearPath(ScorchedBlazeRod rod, Vec3 center, BlockPos spot) {
        Vec3 halfHeight = new Vec3(0, rod.getBbHeight() / 2, 0);
        ClipContext path = new ClipContext(center.add(halfHeight), Vec3.atBottomCenterOf(spot).add(halfHeight), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this);
        return this.level().clip(path).getType() == HitResult.Type.MISS;
    }

    public List<ScorchedBlazeRod> liveRods() {
        return Arrays.stream(this.rods).filter(rod -> this.isRodAlive(rod.index)).toList();
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        for (ScorchedBlazeRod rod : this.rods) {
            rod.setPos(this.dockedPosition(rod));
            rod.setOldPosAndRot();
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(RING_RADIUS + 2);
    }

    private Vec3 dockedPosition(ScorchedBlazeRod rod) {
        return this.position().add(DOCKED_OFFSETS[rod.index].yRot(-this.yBodyRot * ((float) Math.PI / 180f)));
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public ScorchedBlazeRod[] getParts() {
        return this.rods;
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; i < ROD_COUNT; i++) {
            this.rods[i].setId(id + i + 1);
        }
    }

    public float getRodHealth(int index) {
        return this.rodHealth[index];
    }

    public boolean isRodAlive(int index) {
        return (this.entityData.get(DATA_LIVE_RODS) & (1 << index)) != 0;
    }

    public int liveRodCount() {
        return Integer.bitCount(this.entityData.get(DATA_LIVE_RODS));
    }

    public float damageReduction() {
        return 0.2f * this.liveRodCount();
    }

    public void destroyRod(int index) {
        this.rodHealth[index] = 0;
        this.entityData.set(DATA_LIVE_RODS, (byte) (this.entityData.get(DATA_LIVE_RODS) & ~(1 << index)));
        this.bossEvent.setName(this.bossBarTitle());
        if (this.activeSpecial != null) {
            this.activeSpecial.onRodDestroyed(this.rods[index]);
        }
    }

    public boolean hurtRod(ScorchedBlazeRod rod, DamageSource source, float amount) {
        if (this.level().isClientSide || !this.isRodAlive(rod.index) || source.getEntity() == this) {
            return false;
        }
        if (!this.rodsOut()) {
            return this.hurt(source, amount);
        }
        if (rod.invulnerableTime > 0) {
            return false;
        }
        if (!CQtils.hasNoInvulnerabilityTicks(source)) {
            rod.invulnerableTime = ScorchedBlazeRod.INVULNERABILITY_TICKS;
        }
        this.rodHealth[rod.index] -= amount;
        if (this.rodHealth[rod.index] <= 0) {
            this.destroyRod(rod.index);
        }
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() == this) {
            return false;
        }
        return super.hurt(source, amount * (1 - this.damageReduction()));
    }

    public Component bossBarTitle() {
        return Component.translatable("entity.cqs_armory.scorched_blaze.boss_bar", Math.round(this.damageReduction() * 100));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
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
        for (float value : this.rodHealth) {
            health.add(FloatTag.valueOf(value));
        }
        tag.put("RodHealth", health);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ListTag health = tag.getList("RodHealth", Tag.TAG_FLOAT);
        if (health.size() == ROD_COUNT) {
            byte liveRods = 0;
            for (int i = 0; i < ROD_COUNT; i++) {
                this.rodHealth[i] = health.getFloat(i);
                if (this.rodHealth[i] > 0) {
                    liveRods |= (byte) (1 << i);
                }
            }
            this.entityData.set(DATA_LIVE_RODS, liveRods);
        }
        this.bossEvent.setName(this.bossBarTitle());
    }

    @Override
    public boolean isOnFire() {
        return false;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && !this.level().isClientSide) {
            this.triggerAnim("attack", "attack_bite");
        }
        return hit;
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
            return ScorchedBlaze.this.activeSpecial == null
                    && ScorchedBlaze.this.getTarget() != null
                    && ScorchedBlaze.this.normalTicksLeft <= 0
                    && !ScorchedBlaze.this.castableSpecials().isEmpty();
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

    class ScorchedBlazeAttackGoal extends Goal {
        private static final double MOVE_CLOSER_THAN = 4.0;
        private static final double BITE_REACH = 3.0;
        private static final int BITE_COOLDOWN = 30;
        private static final double SPIN_REACH = 5.0;
        private static final double SPIN_RADIUS = 4.0;
        private static final int SPIN_COOLDOWN = 100;
        private static final int SPIN_HIT_DELAY = 10;
        private static final float SPIN_DAMAGE = 12f;
        private static final double SPIN_KNOCKBACK = 1.5;
        private static final int BURST_COOLDOWN = 60;
        private static final int BURST_SHOTS = 3;
        private static final int SHOT_DELAY = 6;
        private static final float FIREBALL_DAMAGE = 8f;
        private static final float FIREBALL_SPEED = 0.8f;

        private int biteCooldown;
        private int spinCooldown;
        private int spinHitIn;
        private int burstCooldown;
        private int shotsLeft;
        private int shotDelay;

        ScorchedBlazeAttackGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = ScorchedBlaze.this.getTarget();
            return target != null && target.isAlive() && !ScorchedBlaze.this.rodsOut();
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
            blaze.getLookControl().setLookAt(target, 10f, 10f);
            double distance = blaze.distanceTo(target);
            if (distance > MOVE_CLOSER_THAN) {
                blaze.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
            }
            this.biteCooldown = Math.max(0, this.biteCooldown - 1);
            this.spinCooldown = Math.max(0, this.spinCooldown - 1);
            this.burstCooldown = Math.max(0, this.burstCooldown - 1);
            this.shotDelay = Math.max(0, this.shotDelay - 1);

            if (distance <= BITE_REACH && this.biteCooldown == 0) {
                blaze.doHurtTarget(target);
                this.biteCooldown = BITE_COOLDOWN;
            }
            if (distance <= SPIN_REACH && this.spinCooldown == 0) {
                blaze.triggerAnim("attack", "attack_rods");
                this.spinHitIn = SPIN_HIT_DELAY;
                this.spinCooldown = SPIN_COOLDOWN;
            }
            if (this.spinHitIn > 0 && --this.spinHitIn == 0) {
                this.spin();
            }
            if (distance > MOVE_CLOSER_THAN && this.burstCooldown == 0 && blaze.hasLineOfSight(target)) {
                this.shotsLeft = BURST_SHOTS;
                this.burstCooldown = BURST_COOLDOWN;
            }
            if (this.shotsLeft > 0 && this.shotDelay == 0) {
                this.shoot(target);
                this.shotsLeft--;
                this.shotDelay = SHOT_DELAY;
            }
        }

        private void spin() {
            ScorchedBlaze blaze = ScorchedBlaze.this;
            for (LivingEntity victim : blaze.level().getEntitiesOfClass(LivingEntity.class, blaze.getBoundingBox().inflate(SPIN_RADIUS),
                    entity -> entity != blaze && blaze.distanceTo(entity) <= SPIN_RADIUS && Allyship.canHurt(blaze, entity))) {
                if (victim.hurt(blaze.damageSources().mobAttack(blaze), SPIN_DAMAGE)) {
                    victim.knockback(SPIN_KNOCKBACK, blaze.getX() - victim.getX(), blaze.getZ() - victim.getZ());
                }
            }
        }

        private void shoot(LivingEntity target) {
            ScorchedBlaze blaze = ScorchedBlaze.this;
            Vec3 start = blaze.getEyePosition();
            SmallMagicFireball fireball = new SmallMagicFireball(blaze.level(), blaze);
            fireball.setPos(start);
            fireball.setDamage(FIREBALL_DAMAGE);
            fireball.shoot(target.getEyePosition().subtract(start).normalize(), FIREBALL_SPEED);
            blaze.level().addFreshEntity(fireball);
        }
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
