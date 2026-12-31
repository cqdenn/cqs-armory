package com.example.cqsarmory.data.entity.living;

import com.example.cqsarmory.registry.EntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class WitherBeastBonePile extends WitherBeastBones {
    // the mech health percent whose pieces these are
    private static final EntityDataAccessor<Integer> DATA_MARK = SynchedEntityData.defineId(WitherBeastBonePile.class, EntityDataSerializers.INT);

    public WitherBeastBonePile(EntityType<? extends WitherBeastBonePile> entityType, Level level) {
        super(entityType, level);
    }

    public WitherBeastBonePile(WitherBeast owner, int mark, Vec3 spot) {
        this(EntityRegistry.WITHER_BEAST_BONE_PILE.get(), owner.level());
        this.setOwner(owner);
        this.entityData.set(DATA_MARK, mark);
        this.setPos(spot);
    }

    public static AttributeSupplier.Builder prepareAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 100)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MARK, 0);
    }

    public int getMark() {
        return this.entityData.get(DATA_MARK);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            this.fall();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Mark", this.getMark());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_MARK, tag.getInt("Mark"));
    }
}
