package com.example.cqsarmory.data.entity.living;

import io.redspace.ironsspellbooks.entity.mobs.ice_spider.ICritablePartEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

public class ScorchedBlazeRod extends PartEntity<ScorchedBlaze> implements TraceableEntity, ICritablePartEntity {
    public static final int INVULNERABILITY_TICKS = 10;
    static final int HURT_DURATION = 10;
    private static final EntityDimensions DIMENSIONS = EntityDimensions.scalable(0.75f, 1.5f);

    public final int index;
    public int hurtTime;
    boolean docked = true;

    public ScorchedBlazeRod(ScorchedBlaze parent, int index) {
        super(parent);
        this.index = index;
        this.refreshDimensions();
    }

    public boolean isDocked() {
        return this.docked;
    }

    public void moveTowards(Vec3 target) {
        this.setOldPosAndRot();
        Vec3 offset = target.subtract(this.position());
        if (offset.length() <= ScorchedBlaze.ROD_SPEED) {
            this.setPos(target);
        } else {
            this.setPos(this.position().add(offset.normalize().scale(ScorchedBlaze.ROD_SPEED)));
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return this.getParent().hurtRod(this, source, amount);
    }

    @Override
    public ScorchedBlaze getOwner() {
        return this.getParent();
    }

    @Override
    public boolean isPickable() {
        return this.getParent().isRodAlive(this.index);
    }

    @Override
    public boolean is(Entity entity) {
        return entity == this || entity == this.getParent();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return DIMENSIONS;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
