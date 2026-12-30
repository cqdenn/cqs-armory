package com.example.cqsarmory.data.entity.living;

import com.example.cqsarmory.registry.EntityRegistry;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.entity.spells.magma_ball.FireField;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;

public class ScorchedBlazeFireTrail extends FireField {
    private static final EntityDataAccessor<Boolean> DATA_WALL = SynchedEntityData.defineId(ScorchedBlazeFireTrail.class, EntityDataSerializers.BOOLEAN);
    private static final float WALL_HEIGHT = 3f;
    private static final float WALL_DAMAGE = 6f;
    private static final int WALL_DURATION = 80;
    private static final int WALL_PARTICLES_PER_TICK = 5;

    public ScorchedBlazeFireTrail(EntityType<? extends Projectile> entityType, Level level) {
        super(entityType, level);
    }

    public ScorchedBlazeFireTrail(Level level, ScorchedBlaze owner) {
        this(EntityRegistry.SCORCHED_BLAZE_FIRE_TRAIL.get(), level);
        this.setOwner(owner);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WALL, false);
    }

    public boolean isWall() {
        return this.entityData.get(DATA_WALL);
    }

    public void becomeWall() {
        this.entityData.set(DATA_WALL, true);
        this.setDamage(WALL_DAMAGE);
        this.setDuration(this.tickCount + WALL_DURATION);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_WALL.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        EntityDimensions dimensions = super.getDimensions(pose);
        return this.isWall() ? EntityDimensions.scalable(dimensions.width(), WALL_HEIGHT) : dimensions;
    }

    @Override
    protected boolean canHitTargetForGroundContext(LivingEntity target) {
        return this.isWall() || super.canHitTargetForGroundContext(target);
    }

    @Override
    public void ambientParticles() {
        super.ambientParticles();
        if (this.isWall()) {
            for (int i = 0; i < WALL_PARTICLES_PER_TICK; i++) {
                this.level().addParticle(ParticleHelper.FIRE, this.getRandomX(0.5), this.getY() + Utils.random.nextDouble() * WALL_HEIGHT, this.getRandomZ(0.5), 0, 0.05, 0);
            }
        }
    }
}
