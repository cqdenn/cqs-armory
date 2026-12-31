package com.example.cqsarmory.data.entity.living;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

// what the Withered Beast breaks off his mech and leaves on the ground
public abstract class WitherBeastBones extends LivingEntity implements GeoEntity, TraceableEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private UUID ownerId;
    private double fallSpeed;

    protected WitherBeastBones(EntityType<? extends WitherBeastBones> entityType, Level level) {
        super(entityType, level);
    }

    protected void setOwner(WitherBeast owner) {
        this.ownerId = owner.getUUID();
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
        return WitherBeast.areOnOneSide(this, source.getEntity()) || super.isInvulnerableTo(source);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.ownerId != null) {
            tag.putUUID("Owner", this.ownerId);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            this.ownerId = tag.getUUID("Owner");
        }
    }

    // vanilla's gravity goes through setDeltaMovement, which bones ignore to stay unpushed
    protected void fall() {
        this.fallSpeed += this.getGravity();
        this.move(MoverType.SELF, new Vec3(0, -this.fallSpeed, 0));
        if (this.onGround()) {
            this.fallSpeed = 0;
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel level) {
            sendBoneFragments(level, new Vec3(this.getX(), this.getY(0.5), this.getZ()), 0.4);
        }
    }

    static void sendBoneFragments(ServerLevel level, Vec3 spot, double spread) {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BONE)),
                spot.x, spot.y, spot.z, 20, spread, spread / 2, spread, 0.1);
    }

    @Override
    public void heal(float amount) {
    }

    @Override
    protected void tickDeath() {
        if (!this.level().isClientSide) {
            this.discard();
        }
    }

    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        return false;
    }

    @Override
    public void setDeltaMovement(Vec3 deltaMovement) {
    }

    @Override
    protected float tickHeadTurn(float yRot, float animStep) {
        return animStep;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean canDrownInFluidType(FluidType type) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BONE_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BONE_BLOCK_BREAK;
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return List.of();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
