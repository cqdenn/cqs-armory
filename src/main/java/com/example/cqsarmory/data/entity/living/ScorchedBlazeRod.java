package com.example.cqsarmory.data.entity.living;

import com.example.cqsarmory.registry.EntityRegistry;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.fluids.FluidType;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.List;

public class ScorchedBlazeRod extends LivingEntity implements GeoEntity, TraceableEntity {
    private static final EntityDataAccessor<Integer> DATA_OWNER_ID = SynchedEntityData.defineId(ScorchedBlazeRod.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_INDEX = SynchedEntityData.defineId(ScorchedBlazeRod.class, EntityDataSerializers.INT);
    private static final double SPEED = 0.4;
    private static final float DAMAGE_SHARED_WITH_BLAZE = 0.5f;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private float lastHealthLost;

    public ScorchedBlazeRod(EntityType<? extends ScorchedBlazeRod> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
    }

    public ScorchedBlazeRod(ScorchedBlaze owner, int index) {
        this(EntityRegistry.SCORCHED_BLAZE_ROD.get(), owner.level());
        this.entityData.set(DATA_OWNER_ID, owner.getId());
        this.entityData.set(DATA_INDEX, index);
        this.setHealth(owner.getRodHealth(index));
        this.setPos(owner.dockedPosition(index));
        this.setYHeadRot(owner.dockedYaw());
    }

    public static AttributeSupplier.Builder prepareAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, ScorchedBlaze.ROD_MAX_HEALTH)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_OWNER_ID, -1);
        builder.define(DATA_INDEX, 0);
    }

    @Override
    @Nullable
    public ScorchedBlaze getOwner() {
        return this.level().getEntity(this.entityData.get(DATA_OWNER_ID)) instanceof ScorchedBlaze blaze ? blaze : null;
    }

    public int getIndex() {
        return this.entityData.get(DATA_INDEX);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        ScorchedBlaze blaze = this.getOwner();
        if (blaze == null || !blaze.rodEntities().contains(this)) {
            this.discard();
        } else if (blaze.rodsOut()) {
            Vec3 spot = blaze.ringPosition(this.getIndex());
            if (blaze.specialAttackTicks() < 0) {
                this.flyTowards(spot);
            } else {
                this.setPos(spot);
            }
        } else {
            Vec3 dock = blaze.dockedPosition(this.getIndex());
            this.flyTowards(dock);
            if (this.position().equals(dock)) {
                this.discard();
            }
        }
    }

    private void flyTowards(Vec3 target) {
        Vec3 offset = target.subtract(this.position());
        if (offset.length() <= SPEED) {
            this.setPos(target);
        } else {
            this.setPos(this.position().add(offset.normalize().scale(SPEED)));
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        ScorchedBlaze blaze = this.getOwner();
        if (blaze != null && !blaze.rodsOut()) {
            return blaze.hurt(source, amount);
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.getEntity() instanceof ScorchedBlaze blaze && blaze == this.getOwner() || super.isInvulnerableTo(source);
    }

    @Override
    public void setHealth(float health) {
        float healthBefore = this.getHealth();
        super.setHealth(health);
        this.lastHealthLost = healthBefore - this.getHealth();
        ScorchedBlaze blaze = this.getOwner();
        if (blaze != null && !this.level().isClientSide) {
            blaze.setRodHealth(this.getIndex(), this.getHealth());
        }
    }

    @Override
    public void onDamageTaken(DamageContainer damage) {
        ScorchedBlaze blaze = this.getOwner();
        if (blaze != null) {
            blaze.takeRodDamage(damage.getSource(), this.lastHealthLost * DAMAGE_SHARED_WITH_BLAZE);
        }
    }

    @Override
    public void heal(float amount) {
    }

    // LivingEntity kills with a hit, which a returning rod would pass to the blaze.
    @Override
    public void kill() {
        this.setHealth(0);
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
    @Nullable
    protected SoundEvent getHurtSound(DamageSource source) {
        return null;
    }

    @Override
    @Nullable
    protected SoundEvent getDeathSound() {
        return null;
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
