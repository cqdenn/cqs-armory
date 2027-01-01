package com.example.cqsarmory.data.entity.living;

import com.example.cqsarmory.data.entity.goals.WitherBeastAbilityGoal;
import com.example.cqsarmory.data.entity.goals.WitherBeastCasterGoal;
import com.example.cqsarmory.data.entity.goals.WitherBeastMechAttackGoal;
import com.example.cqsarmory.registry.EntityRegistry;
import com.example.cqsarmory.registry.MobEffectRegistry;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import io.redspace.skillcasting.animation.AnimationHolder;
import io.redspace.skillcasting.animation.IAnimatedAttacker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class WitherBeast extends AbstractSpellCastingMob implements Enemy, IAnimatedAttacker {
    public static final float MECH_HEALTH = 1000f;
    public static final float CASTER_HEALTH = 400f;
    public static final int COLLAPSE_TICKS = 40;
    public static final double SOUL_RANGE = 50;

    private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(WitherBeast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LOST_PIECES = SynchedEntityData.defineId(WitherBeast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SOUL_CHARGE = SynchedEntityData.defineId(WitherBeast.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_SOUL_CAST = SynchedEntityData.defineId(WitherBeast.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDimensions CASTER_DIMENSIONS = EntityDimensions.scalable(0.6f, 1.4f);
    private static final float MECH_DAMAGE_LIMIT = 0.025f;
    private static final float CASTER_DAMAGE_LIMIT = 0.1f;
    private static final float DAMAGE_MULTIPLIER_ABOVE_LIMIT = 0.3f;
    private static final float FULL_SOUL_CHARGE = 100f;
    private static final float SOUL_POWERED_HEALTH = 0.2f;
    private static final double AIR_DRAG = 0.91;
    private static final double RIB_CAGE_HEIGHT = 3.3;
    private static final int SOUL_FLIGHT_TICKS = 20;
    private static final int FIRST_ABILITY_TICKS = 160;
    private static final int BONE_PILES = 9;
    private static final float BONE_PILE_REACH = 3;
    private static final int BONE_PILE_SPOT_TRIES = 16;
    private static final int BONE_PILE_DROP = 3;
    private static final int SKELETONS_PER_BONE_PILE = 3;
    // a ray that starts on a block's face counts as inside the block
    static final double FACE_GAP = 0.0625;
    private static final double GROUND_SEARCH_HEIGHT = 1 + FACE_GAP;

    // his planted feet go back 5.75 blocks under him in the walk's 40 ticks
    private static final double WALK_BLOCKS_PER_TICK = 5.75 / 40;
    private static final float BLOCKS_PER_STEP = 5.75f / 2;
    // how much vanilla's moveDist grows with each block
    private static final float MOVE_DIST_PER_BLOCK = 0.6f;

    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.wither_beast.walk");
    private static final RawAnimation PILOTING = RawAnimation.begin().thenLoop("animation.wither_beast.piloting");
    private static final RawAnimation COLLAPSE = RawAnimation.begin().thenPlayAndHold("animation.wither_beast.collapse");

    public enum Stage {
        MECH,
        COLLAPSING,
        CASTER
    }

    private final ServerBossEvent bossEvent = new ServerBossEvent(this.getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private int collapseTicks;
    private final List<FlyingSoul> flyingSouls = new ArrayList<>();
    private final Map<WitherBeastAbility, Integer> abilityCooldowns = new EnumMap<>(WitherBeastAbility.class);

    private record FlyingSoul(Vec3 deathSpot, int deathTick) {
    }

    public WitherBeast(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        for (WitherBeastAbility ability : WitherBeastAbility.values()) {
            this.setAbilityCooldown(ability, FIRST_ABILITY_TICKS);
        }
    }

    public static AttributeSupplier.Builder prepareAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.ATTACK_DAMAGE, 40)
                .add(Attributes.MAX_HEALTH, MECH_HEALTH)
                .add(Attributes.ARMOR, 20)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.MOVEMENT_SPEED, 0.272)
                .add(Attributes.STEP_HEIGHT, 1)
                .add(Attributes.ENTITY_INTERACTION_RANGE, 6)
                .add(AttributeRegistry.BLOOD_SPELL_POWER, 1.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STAGE, Stage.MECH.ordinal());
        builder.define(DATA_LOST_PIECES, 0);
        builder.define(DATA_SOUL_CHARGE, 0f);
        builder.define(DATA_SOUL_CAST, false);
    }

    @Override
    protected void registerGoals() {
        WitherBeastMechAttackGoal mechAttackGoal = new WitherBeastMechAttackGoal(this);
        this.goalSelector.addGoal(1, new FloatGoal(this) {
            @Override
            public boolean canUse() {
                return WitherBeast.this.getStage() != Stage.CASTER && !mechAttackGoal.isLeapingOrHeldByAxe() && super.canUse();
            }

            @Override
            public void tick() {
                // the goal selector asks canContinueToUse only every second tick
                if (this.canUse()) {
                    super.tick();
                }
            }
        });
        this.goalSelector.addGoal(2, new WitherBeastAbilityGoal(this));
        this.goalSelector.addGoal(3, mechAttackGoal);
        this.goalSelector.addGoal(3, new WitherBeastCasterGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true).setUnseenMemoryTicks(600));
    }

    // GeckoLib draws him along his body's rotation, which vanilla lets lag behind while a mob stands still
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                WitherBeast.this.yBodyRot = WitherBeast.this.getYRot();
            }
        };
    }

    public Stage getStage() {
        return Stage.values()[this.entityData.get(DATA_STAGE)];
    }

    public void setStage(Stage stage) {
        this.entityData.set(DATA_STAGE, stage.ordinal());
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(stage == Stage.MECH ? MECH_HEALTH : CASTER_HEALTH);
        this.setHealth(this.getMaxHealth());
        this.setNoGravity(stage == Stage.CASTER);
        this.collapseTicks = 0;
        if (stage != Stage.MECH) {
            this.setSoulCharge(0);
        }
        if (stage == Stage.COLLAPSING) {
            this.raiseBonePiles();
        }
        if (stage == Stage.CASTER) {
            this.setArrowCount(0);
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_STAGE.equals(key)) {
            this.refreshDimensions();
            if (this.level().isClientSide && this.getStage() != Stage.MECH) {
                // held, so that the mech does not stand whole again before the stage changes
                this.animationToPlay = this.getStage() == Stage.COLLAPSING ? COLLAPSE : RawAnimation.begin();
            }
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return this.getStage() == Stage.CASTER ? CASTER_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    public boolean canFight(Stage stage) {
        return this.getStage() == stage && !this.hasEffect(MobEffectRegistry.STUNNED);
    }

    public <T extends Entity> List<T> owned(Class<T> type) {
        List<T> owned = new ArrayList<>();
        ((ServerLevel) this.level()).getEntities(EntityTypeTest.forClass(type), entity -> entity != this && areOnOneSide(this, entity), owned);
        return owned;
    }

    @Nullable
    private static UUID ownerIdOf(@Nullable Entity entity) {
        if (entity instanceof WitherBeastBones bones) {
            return bones.getOwnerId();
        }
        if (entity instanceof WitherBeastSkeleton skeleton) {
            return skeleton.getOwnerId();
        }
        return entity instanceof WitherBeast beast ? beast.getUUID() : null;
    }

    static boolean areOnOneSide(Entity entity, @Nullable Entity other) {
        UUID ownerId = ownerIdOf(entity);
        return ownerId != null && ownerId.equals(ownerIdOf(other));
    }

    public int lostPieces() {
        return this.entityData.get(DATA_LOST_PIECES);
    }

    public int lowestLostMark() {
        return 100 - 10 * this.lostPieces();
    }

    public float getSoulCharge() {
        return this.entityData.get(DATA_SOUL_CHARGE);
    }

    public void setSoulCharge(float charge) {
        this.entityData.set(DATA_SOUL_CHARGE, Mth.clamp(charge, 0, FULL_SOUL_CHARGE));
    }

    public void takeSoul(LivingEntity dead) {
        if (this.isAlive() && this.getStage() == Stage.MECH) {
            this.setSoulCharge(this.getSoulCharge() + dead.getMaxHealth());
            this.flyingSouls.add(new FlyingSoul(dead.getBoundingBox().getCenter(), this.tickCount));
            this.playSound(SoundEvents.BREEZE_INHALE, 1, 0.5f);
        }
    }

    private void sendSoulParticles() {
        for (FlyingSoul soul : this.flyingSouls) {
            double wayDone = (double) (this.tickCount - soul.deathTick) / SOUL_FLIGHT_TICKS;
            Vec3 spot = soul.deathSpot.lerp(this.position().add(0, RIB_CAGE_HEIGHT, 0), wayDone);
            ((ServerLevel) this.level()).sendParticles(ParticleTypes.SOUL, spot.x, spot.y, spot.z, 2, 0.15, 0.15, 0.15, 0.02);
        }
        this.flyingSouls.removeIf(soul -> this.tickCount - soul.deathTick >= SOUL_FLIGHT_TICKS);
    }

    public boolean takeSoulPower() {
        boolean soulPowered = this.isSoulPowered();
        if (this.getSoulCharge() >= FULL_SOUL_CHARGE) {
            this.setSoulCharge(0);
        }
        return soulPowered;
    }

    public boolean isSoulCast() {
        return this.entityData.get(DATA_SOUL_CAST);
    }

    public void setSoulCast(boolean soulCast) {
        this.entityData.set(DATA_SOUL_CAST, soulCast);
    }

    public List<WitherBeastAbility> readyAbilities() {
        return Arrays.stream(WitherBeastAbility.values())
                .filter(ability -> this.abilityCooldowns.get(ability) <= 0 && ability.canUse(this))
                .toList();
    }

    public void setAbilityCooldown(WitherBeastAbility ability, int ticks) {
        this.abilityCooldowns.put(ability, ticks);
    }

    public boolean isSoulPowered() {
        return this.isAlive() && this.getStage() == Stage.MECH
                && (this.getSoulCharge() >= FULL_SOUL_CHARGE || this.getHealth() < this.getMaxHealth() * SOUL_POWERED_HEALTH);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        float limit = this.getMaxHealth() * (this.getStage() == Stage.MECH ? MECH_DAMAGE_LIMIT : CASTER_DAMAGE_LIMIT);
        if (amount > limit) {
            amount = limit + (amount - limit) * DAMAGE_MULTIPLIER_ABOVE_LIMIT;
        }
        return super.hurt(source, amount);
    }

    // not in hurt: a lethal hit's piles must fall before die starts the collapse
    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, amount);
        if (this.getStage() == Stage.MECH) {
            this.dropBonePiles();
        }
    }

    private void dropBonePiles() {
        int marksPassed = Math.min(BONE_PILES, (int) (10 * (this.getMaxHealth() - this.getHealth()) / this.getMaxHealth()));
        for (int lost = this.lostPieces() + 1; lost <= marksPassed; lost++) {
            this.entityData.set(DATA_LOST_PIECES, lost);
            WitherBeastBonePile pile = new WitherBeastBonePile(this, this.lowestLostMark(), this.bonePileSpot());
            this.level().addFreshEntity(pile);
            pile.playSound(SoundEvents.SKELETON_DEATH, 1, 0.5f);
        }
    }

    private void raiseBonePiles() {
        ServerLevel level = (ServerLevel) this.level();
        for (WitherBeastBonePile pile : this.owned(WitherBeastBonePile.class)) {
            if (pile.isAlive()) {
                WitherBeastSkeleton.spawn(level, this, pile.position(), SKELETONS_PER_BONE_PILE, false);
                level.sendParticles(ParticleTypes.SOUL, pile.getX(), pile.getY(0.5), pile.getZ(), 20, 0.4, 0.2, 0.4, 0.05);
                pile.discard();
            }
        }
    }

    private Vec3 bonePileSpot() {
        EntityType<WitherBeastBonePile> pile = EntityRegistry.WITHER_BEAST_BONE_PILE.get();
        float nearest = (this.getBbWidth() + pile.getWidth()) / 2;
        EntityDimensions size = pile.getDimensions();
        for (int i = 0; i < BONE_PILE_SPOT_TRIES; i++) {
            float distance = Mth.randomBetween(this.random, nearest, BONE_PILE_REACH);
            Vec3 beside = this.position().add(new Vec3(distance, 0, 0).yRot(this.random.nextFloat() * Mth.TWO_PI));
            Optional<Vec3> spot = findStandingSpot(this.level(), this.position(), beside.x, beside.z, BONE_PILE_DROP, size);
            if (spot.isPresent() && !size.makeBoundingBox(spot.get()).intersects(this.getBoundingBox())) {
                return spot.get();
            }
        }
        return this.position();
    }

    // the ground at x and z, if nothing stands between it and center and a thing of that size fits on it
    static Optional<Vec3> findStandingSpot(Level level, Vec3 center, double x, double z, double drop, EntityDimensions size) {
        double ceiling = clipBlocks(level, center, center.add(0, 2, 0)).getLocation().y;
        Vec3 from = new Vec3(center.x, Math.min(center.y + GROUND_SEARCH_HEIGHT, ceiling - FACE_GAP), center.z);
        Vec3 above = new Vec3(x, from.y, z);
        double lowest = center.y - drop;
        BlockHitResult ground = clipBlocks(level, above, new Vec3(x, lowest - 1, z));
        Vec3 spot = ground.getLocation();
        boolean isFree = clipBlocks(level, from, above).getType() == HitResult.Type.MISS && ground.getType() == HitResult.Type.BLOCK
                && spot.y >= lowest && level.noCollision(size.makeBoundingBox(spot));
        return isFree ? Optional.of(spot) : Optional.empty();
    }

    public static BlockHitResult clipBlocks(Level level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return this.getStage() == Stage.COLLAPSING && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || areOnOneSide(this, source.getEntity())
                || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        return areOnOneSide(this, entity) || super.isAlliedTo(entity);
    }

    @Override
    public void die(DamageSource source) {
        // a client runs die too, when told of the death
        if (!this.level().isClientSide) {
            if (this.getStage() == Stage.MECH && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                this.setStage(Stage.COLLAPSING);
                return;
            }
            this.owned(LivingEntity.class).forEach(LivingEntity::kill);
            this.setSoulCharge(0);
            this.setDeltaMovement(Vec3.ZERO);
            this.setNoGravity(false);
        }
        super.die(source);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.getStage() == Stage.COLLAPSING && ++this.collapseTicks >= COLLAPSE_TICKS) {
            this.setStage(Stage.CASTER);
            this.burstMechBones();
        }
        if (this.getTarget() != null) {
            this.abilityCooldowns.replaceAll((ability, ticks) -> ticks - 1);
        }
        this.sendSoulParticles();
        this.bossEvent.setProgress(this.bossBarProgress());
    }

    private void burstMechBones() {
        this.playSound(SoundEvents.BONE_BLOCK_BREAK);
        for (int blocksAhead = -2; blocksAhead <= 2; blocksAhead++) {
            for (int blocksAside = -2; blocksAside <= 2; blocksAside += 2) {
                Vec3 fromHim = new Vec3(blocksAside, 0.4, blocksAhead).yRot(-this.getYRot() * Mth.DEG_TO_RAD);
                WitherBeastBones.sendBoneFragments((ServerLevel) this.level(), this.position().add(fromHim), 0.6);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            float charge = this.isSoulPowered() ? FULL_SOUL_CHARGE : this.getSoulCharge();
            if (this.random.nextFloat() * FULL_SOUL_CHARGE < charge) {
                this.level().addParticle(ParticleTypes.SOUL, this.getRandomX(0.4), this.getY() + RIB_CAGE_HEIGHT + this.random.nextDouble() - 0.5,
                        this.getRandomZ(0.4), 0, 0.03, 0);
            }
        }
    }

    public float bossBarProgress() {
        return this.getStage() == Stage.COLLAPSING ? 0 : this.getHealth() / this.getMaxHealth();
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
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
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.WITHER) && super.canBeAffected(effect);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void travel(Vec3 input) {
        if (this.getStage() != Stage.CASTER || this.isDeadOrDying()) {
            super.travel(input);
            return;
        }
        // he flies with still legs, but a hit sets them going
        this.updateWalkAnimation(0);
        if (this.isControlledByLocalInstance()) {
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(AIR_DRAG));
        }
    }

    // vanilla spreads each move of a living entity over 3 ticks, so his strike would fall while he is still seen in the air
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        super.lerpTo(x, y, z, yRot, xRot, this.hasPose(Pose.LONG_JUMPING) ? 1 : steps);
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Caster", this.getStage() != Stage.MECH);
        tag.putInt("LostPieces", this.lostPieces());
        tag.putFloat("SoulCharge", this.getSoulCharge());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        float health = this.getHealth();
        this.setStage(tag.getBoolean("Caster") ? Stage.CASTER : Stage.MECH);
        this.setHealth(health);
        this.entityData.set(DATA_LOST_PIECES, tag.getInt("LostPieces"));
        this.setSoulCharge(tag.getFloat("SoulCharge"));
    }

    @Override
    public void playAmbientSound() {
        if (this.getStage() == Stage.MECH) {
            this.playSound(SoundEvents.WITHER_SKELETON_AMBIENT, 1, 0.8f);
        }
    }

    @Override
    protected float nextStep() {
        return this.moveDist + BLOCKS_PER_STEP * MOVE_DIST_PER_BLOCK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (this.getStage() == Stage.MECH) {
            this.playSound(SoundEvents.WITHER_SKELETON_STEP, 1, 0.7f);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WITHER_SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_SKELETON_DEATH;
    }

    @Nullable
    private RawAnimation animationToPlay;
    private final AnimationController<WitherBeast> mechController = new MechController(this);
    private final AnimationController<WitherBeast> meleeController = new AnimationController<>(this, "melee_animations", 0, this::meleePredicate);

    private static class MechController extends AnimationController<WitherBeast> {
        private double ticksPlayed;
        private double lastTick;

        MechController(WitherBeast beast) {
            super(beast, "mech", 0, beast::mechPredicate);
            this.setAnimationSpeedHandler(WitherBeast::mechAnimationSpeed);
        }

        // GeckoLib's own multiplies all the time played by the latest speed, so his legs would jump whenever it changes
        @Override
        protected double adjustTick(double tick) {
            // while the game is paused, GeckoLib gives every beast in view the time of the one drawn last
            double ticksPassed = Math.max(0, tick - this.lastTick);
            this.ticksPlayed = this.shouldResetTick ? 0 : this.ticksPlayed + ticksPassed * this.getAnimationSpeed();
            this.lastTick = tick;
            this.shouldResetTick = false;
            return this.ticksPlayed;
        }
    }

    private double mechAnimationSpeed() {
        if (this.mechController.getCurrentRawAnimation() != WALK) {
            return 1;
        }
        return Mth.length(this.getX() - this.xo, this.getZ() - this.zo) / WALK_BLOCKS_PER_TICK;
    }

    @Override
    public void playAnimation(String animationId) {
        this.animationToPlay = animationId.isEmpty() ? RawAnimation.begin() : RawAnimation.begin().thenPlay(animationId);
    }

    // a spell's own animation would start only as the spell leaves
    @Override
    public void playCastingAnimation(AnimationHolder animation, float speed) {
    }

    private PlayState mechPredicate(AnimationState<WitherBeast> state) {
        if (this.getStage() != Stage.MECH) {
            return PlayState.STOP;
        }
        return state.setAndContinue(state.isMoving() ? WALK : PILOTING);
    }

    private PlayState meleePredicate(AnimationState<WitherBeast> state) {
        if (this.animationToPlay != null) {
            state.getController().forceAnimationReset();
            state.getController().setAnimation(this.animationToPlay);
            this.animationToPlay = null;
        }
        return state.getController().getAnimationState() == AnimationController.State.STOPPED ? PlayState.STOP : PlayState.CONTINUE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(this.mechController);
        controllers.add(this.meleeController);
        super.registerControllers(controllers);
    }

    @Nullable
    public RawAnimation playingClip() {
        boolean isMeleeing = this.meleeController.getAnimationState() != AnimationController.State.STOPPED;
        return (isMeleeing ? this.meleeController : this.mechController).getCurrentRawAnimation();
    }

    // GeckoLib would turn a joint that has come round back the whole way
    @Override
    public double getBoneResetTime() {
        return this.getStage() == Stage.CASTER ? super.getBoneResetTime() : 0;
    }

    @Override
    public boolean isAnimating() {
        return this.meleeController.getAnimationState() != AnimationController.State.STOPPED || super.isAnimating();
    }

    // Iron's model would swing the seated pilot's legs and head.
    @Override
    public boolean shouldBeExtraAnimated() {
        return this.getStage() == Stage.CASTER;
    }
}
