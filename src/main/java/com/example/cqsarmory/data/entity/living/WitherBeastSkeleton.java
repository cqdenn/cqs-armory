package com.example.cqsarmory.data.entity.living;

import com.example.cqsarmory.data.entity.goals.WeaponSkills;
import com.example.cqsarmory.data.entity.goals.WitherBeastSkeletonMeleeGoal;
import com.example.cqsarmory.data.entity.goals.WitherBeastSkeletonRangedGoal;
import com.example.cqsarmory.registry.EntityRegistry;
import com.example.cqsarmory.registry.ItemRegistry;
import com.example.cqsarmory.registry.MobEffectRegistry;
import io.redspace.ironslib.registry.IronsLibRegistries;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import io.redspace.ironsspellbooks.entity.mobs.goals.GenericCopyOwnerTargetGoal;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.skillcasting.animation.IAnimatedAttacker;
import io.redspace.skillcasting.cooldown.CooldownInstance;
import io.redspace.skillcasting.cooldown.CooldownManager;
import io.redspace.skillcasting.data.SkillcastingData;
import io.redspace.skillcasting.data.skill.SkillData;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimMaterials;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredItem;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

public class WitherBeastSkeleton extends AbstractSpellCastingMob implements Enemy, IAnimatedAttacker, TraceableEntity {
    private static final EntityDataAccessor<Boolean> DATA_SOUL = SynchedEntityData.defineId(WitherBeastSkeleton.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_RISING = SynchedEntityData.defineId(WitherBeastSkeleton.class, EntityDataSerializers.BOOLEAN);

    private static final int RISE_TICKS = 80;
    private static final float SOUL_SCALE = 1.3f;
    private static final int SPAWN_REACH = 3;
    private static final int FARTHEST_SPAWN_REACH = 8;
    private static final int WITHER_TICKS = 200;
    private static final int SKILL_COOLDOWN_TICKS = 160;
    private static final int FIRST_SKILL_MIN_TICKS = 40;
    private static final int FIRST_SKILL_MAX_TICKS = 100;

    @Nullable
    private UUID ownerId;
    private int riseTicks;
    // set by every cast, because some skills throw the skeleton as they end
    private boolean awaitingLanding;

    public WitherBeastSkeleton(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public WitherBeastSkeleton(WitherBeast owner, Item weapon, boolean soul) {
        this(EntityRegistry.WITHER_BEAST_SKELETON.get(), owner.level());
        this.ownerId = owner.getUUID();
        this.entityData.set(DATA_RISING, true);
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
        if (soul) {
            this.entityData.set(DATA_SOUL, true);
            this.getAttribute(Attributes.SCALE).setBaseValue(SOUL_SCALE);
            this.refreshDimensions();
            this.setItemSlot(EquipmentSlot.HEAD, this.withDiamondTrim(Items.IRON_HELMET));
            this.setItemSlot(EquipmentSlot.CHEST, this.withDiamondTrim(Items.IRON_CHESTPLATE));
            this.holdFirstSkill();
        }
    }

    private ItemStack withDiamondTrim(Item armor) {
        ItemStack stack = new ItemStack(armor);
        stack.set(DataComponents.TRIM, new ArmorTrim(
                this.registryAccess().registryOrThrow(Registries.TRIM_MATERIAL).getHolderOrThrow(TrimMaterials.DIAMOND),
                this.registryAccess().registryOrThrow(Registries.TRIM_PATTERN).getRandom(this.random).orElseThrow()));
        return stack;
    }

    public static AttributeSupplier.Builder prepareAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.FOLLOW_RANGE, 24)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ENTITY_INTERACTION_RANGE, 3)
                .add(IronsLibRegistries.AttributeRegistry.DODGE_CHANCE, -10);
    }

    public static Item randomWeapon() {
        ItemRegistry.Weaponset set = ItemRegistry.WITHERSTEEL_WEAPONSET;
        List<DeferredItem> weapons = List.of(set.warhammer(), set.greatsword(), set.greataxe(), set.halberd(), set.scythe(), set.mace(),
                set.spear(), set.rapier(), set.shortbow(), set.recurve(), set.longbow(), set.crossbow());
        return Util.getRandom(weapons, Utils.random).asItem();
    }

    public static void spawn(ServerLevel level, WitherBeast owner, Vec3 center, int count, boolean soul) {
        EntityDimensions size = EntityRegistry.WITHER_BEAST_SKELETON.get().getDimensions().scale(soul ? SOUL_SCALE : 1);
        List<Vec3> spots = freeSpots(level, center, SPAWN_REACH, size);
        Util.shuffle(spots, level.random);
        if (spots.isEmpty()) {
            spots = freeSpots(level, center, FARTHEST_SPAWN_REACH, size);
            spots.sort(Comparator.comparingDouble(center::distanceToSqr));
        }
        if (spots.isEmpty()) {
            return;
        }
        level.playSound(null, center.x, center.y, center.z, SoundRegistry.RAISE_DEAD_FINISH.get(), SoundSource.HOSTILE, 1, 1);
        for (int i = 0; i < count; i++) {
            WitherBeastSkeleton skeleton = new WitherBeastSkeleton(owner, randomWeapon(), soul);
            Vec3 spot = spots.get(i % spots.size());
            float yRot = level.random.nextFloat() * 360;
            skeleton.moveTo(spot.x, spot.y, spot.z, yRot, 0);
            skeleton.setYHeadRot(yRot);
            skeleton.setYBodyRot(yRot);
            level.addFreshEntity(skeleton);
        }
    }

    private static List<Vec3> freeSpots(ServerLevel level, Vec3 center, int reach, EntityDimensions size) {
        BlockPos middle = BlockPos.containing(center);
        return BlockPos.betweenClosedStream(middle.offset(-reach, 0, -reach), middle.offset(reach, 0, reach))
                .map(column -> WitherBeast.findStandingSpot(level, center, column.getX() + 0.5, column.getZ() + 0.5, reach, size))
                .flatMap(Optional::stream)
                .filter(spot -> spot.distanceTo(center) <= reach)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SOUL, false);
        builder.define(DATA_RISING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new WitherBeastSkeletonMeleeGoal(this));
        this.goalSelector.addGoal(2, new WitherBeastSkeletonRangedGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new GenericCopyOwnerTargetGoal(this, this::getOwner));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean isSoul() {
        return this.entityData.get(DATA_SOUL);
    }

    public boolean isRising() {
        return this.entityData.get(DATA_RISING) && this.isAlive();
    }

    @Nullable
    UUID getOwnerId() {
        return this.ownerId;
    }

    @Override
    @Nullable
    public WitherBeast getOwner() {
        return this.level() instanceof ServerLevel level && level.getEntity(this.ownerId) instanceof WitherBeast beast ? beast : null;
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        return WitherBeast.areOnOneSide(this, entity) || super.isAlliedTo(entity);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return this.isRising() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || WitherBeast.areOnOneSide(this, source.getEntity())
                || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isPushable() {
        return !this.isRising() && super.isPushable();
    }

    @Override
    public void tick() {
        if (this.level().isClientSide && this.isSoul() && this.random.nextInt(4) == 0) {
            this.level().addParticle(ParticleTypes.SOUL, this.getRandomX(0.5), this.getRandomY(), this.getRandomZ(0.5), 0, 0.03, 0);
        }
        if (this.isRising()) {
            this.rise();
        } else {
            super.tick();
        }
    }

    private void rise() {
        if (this.level().isClientSide) {
            this.throwUpGround();
        } else if (++this.riseTicks >= RISE_TICKS) {
            this.entityData.set(DATA_RISING, false);
        }
    }

    private void holdFirstSkill() {
        int ticks = RISE_TICKS + this.random.nextIntBetweenInclusive(FIRST_SKILL_MIN_TICKS, FIRST_SKILL_MAX_TICKS);
        CooldownManager cooldowns = SkillcastingData.get(this).cooldowns();
        WeaponSkills.of(this).forEach(skill -> cooldowns.addCooldown(skill.getHolder(), CooldownInstance.of(ticks)));
    }

    // without what the weapon adds
    public float meleeRange() {
        return (float) this.getAttributeBaseValue(Attributes.ENTITY_INTERACTION_RANGE) * this.getScale();
    }

    public boolean castSkill(LivingEntity target) {
        if (!this.isSoul() || this.hasEffect(MobEffectRegistry.STUNNED) || !this.getSensing().hasLineOfSight(target)) {
            return false;
        }
        CooldownManager cooldowns = SkillcastingData.get(this).cooldowns();
        Optional<SkillData> ready = WeaponSkills.of(this).stream()
                .filter(skill -> WeaponSkills.isInRange(skill, this.distanceTo(target), this.meleeRange()) && !cooldowns.isOnCooldown(skill.getHolder()))
                .findFirst();
        this.awaitingLanding = ready.isPresent() && WeaponSkills.cast(this, target, ready.get(), SKILL_COOLDOWN_TICKS);
        if (this.awaitingLanding) {
            // walking on would turn the skeleton away from its target
            this.getNavigation().stop();
        }
        return this.awaitingLanding;
    }

    public boolean isAwaitingLanding() {
        return this.awaitingLanding && !this.isCasting();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.isAwaitingLanding() && WeaponSkills.hasLanded(this)) {
            this.awaitingLanding = false;
        }
    }

    private void throwUpGround() {
        BlockState ground = this.getBlockStateOn();
        if (ground.getRenderShape() != RenderShape.INVISIBLE) {
            for (int i = 0; i < 15; i++) {
                this.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), this.getRandomX(0.7), this.getY(), this.getRandomZ(0.7), 0, 0, 0);
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hurt = super.doHurtTarget(target);
        if (hurt && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_TICKS), this);
        }
        return hurt;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.WITHER) && super.canBeAffected(effect);
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.ownerId != null) {
            tag.putUUID("Owner", this.ownerId);
        }
        tag.putBoolean("Soul", this.isSoul());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            this.ownerId = tag.getUUID("Owner");
        }
        this.entityData.set(DATA_SOUL, tag.getBoolean("Soul"));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WITHER_SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WITHER_SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_SKELETON_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        this.playSound(SoundEvents.WITHER_SKELETON_STEP, 0.15f, 1);
    }

    @Nullable
    private RawAnimation animationToPlay;
    private final AnimationController<WitherBeastSkeleton> riseController = new AnimationController<>(this, "rise", 0, this::risePredicate);
    private final AnimationController<WitherBeastSkeleton> meleeController = new AnimationController<>(this, "melee_animations", 0, this::meleePredicate);

    @Override
    public void playAnimation(String animationId) {
        this.animationToPlay = animationId.isEmpty() ? RawAnimation.begin() : RawAnimation.begin().thenPlay(animationId);
    }

    private PlayState risePredicate(AnimationState<WitherBeastSkeleton> state) {
        if (!this.isRising()) {
            return PlayState.STOP;
        }
        if (state.getController().getAnimationState() == AnimationController.State.STOPPED) {
            state.getController().setAnimation(RawAnimation.begin().thenPlayAndHold("rise_from_ground_0" + this.random.nextIntBetweenInclusive(1, 4)));
        }
        return PlayState.CONTINUE;
    }

    private PlayState meleePredicate(AnimationState<WitherBeastSkeleton> state) {
        if (this.animationToPlay != null) {
            state.getController().forceAnimationReset();
            state.getController().setAnimation(this.animationToPlay);
            this.animationToPlay = null;
        }
        return state.getController().getAnimationState() == AnimationController.State.STOPPED ? PlayState.STOP : PlayState.CONTINUE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(this.riseController);
        controllers.add(this.meleeController);
        super.registerControllers(controllers);
    }

    @Override
    public boolean isAnimating() {
        return this.meleeController.getAnimationState() != AnimationController.State.STOPPED || super.isAnimating();
    }

    // Iron's model would move the limbs of a skeleton that is still in the ground
    @Override
    public boolean shouldBeExtraAnimated() {
        return !this.isRising();
    }
}
