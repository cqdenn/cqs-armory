package com.example.cqsarmory.data.entity.living;

import com.example.cqsarmory.utils.CQtils;
import com.example.cqsarmory.registry.EntityRegistry;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

public class WitherBeastRib extends WitherBeastBones {
    public static final float PLANTED_PITCH = 70;

    private static final EntityDataAccessor<Boolean> DATA_SOUL = SynchedEntityData.defineId(WitherBeastRib.class, EntityDataSerializers.BOOLEAN);

    // where his left fist is when it lets go, seen from his feet
    private static final Vec3 FIST = new Vec3(1, 4.5, 2.75);
    private static final double SPEED = 1.6;
    private static final double MAX_THROW = 20;
    private static final float STRAIGHT_DOWN = 90;
    private static final double HIT_RADIUS = 0.3;
    private static final int SKELETON_INTERVAL_TICKS = 300;

    private final Set<Entity> victims = new HashSet<>();
    private double flown;
    private boolean planted;
    private boolean owesSkeleton;
    private int ticksSinceSkeleton;

    public WitherBeastRib(EntityType<? extends WitherBeastRib> entityType, Level level) {
        super(entityType, level);
    }

    public WitherBeastRib(WitherBeast owner, Vec3 spot, boolean soul) {
        this(EntityRegistry.WITHER_BEAST_RIB.get(), owner.level());
        this.setOwner(owner);
        this.entityData.set(DATA_SOUL, soul);
        Vec3 fist = owner.position().add(FIST.yRot(-owner.getYRot() * Mth.DEG_TO_RAD));
        // his fist may be behind a wall that he stands against
        boolean isFistFree = WitherBeast.clipBlocks(owner.level(), owner.getEyePosition(), fist).getType() == HitResult.Type.MISS;
        this.setPos(isFistFree ? fist : owner.getEyePosition());
        this.lookAt(EntityAnchorArgument.Anchor.FEET, spot);
    }

    public static AttributeSupplier.Builder prepareAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 200)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SOUL, false);
    }

    public boolean isSoul() {
        return this.entityData.get(DATA_SOUL);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level) {
            if (!this.isAlive()) {
                return;
            }
            if (this.planted) {
                this.fall();
                this.makeSkeleton(level);
            } else {
                this.fly(level);
            }
        } else if (this.isSoul() && this.random.nextInt(4) == 0) {
            this.level().addParticle(ParticleTypes.SOUL, this.getRandomX(0.5), this.getRandomY(), this.getRandomZ(0.5), 0, 0.03, 0);
        }
    }

    private void fly(ServerLevel level) {
        Vec3 from = this.position();
        BlockHitResult hit = WitherBeast.clipBlocks(level, from, from.add(this.getLookAngle().scale(SPEED)));
        Vec3 to = hit.getLocation();
        this.hurtBetween(from, to);
        if (hit.getType() == HitResult.Type.MISS) {
            this.setPos(to);
            this.flown += SPEED;
            if (this.flown >= MAX_THROW) {
                this.setXRot(STRAIGHT_DOWN);
            }
        } else if (hit.getDirection() == Direction.UP) {
            this.setPos(to);
            this.plant(level);
        } else {
            this.setPos(to.relative(hit.getDirection(), WitherBeast.FACE_GAP));
            this.setXRot(STRAIGHT_DOWN);
        }
    }

    // vanilla spreads each move of a living entity over 3 ticks, so what the rib hits would be hurt before it is seen to arrive
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        super.lerpTo(x, y, z, yRot, xRot, 1);
    }

    private void hurtBetween(Vec3 from, Vec3 to) {
        WitherBeast owner = this.getOwner();
        if (owner == null) {
            return;
        }
        for (Entity entity : CQtils.getAttackTargets(this.level(), owner, new AABB(from, to).inflate(HIT_RADIUS), entity -> isOnPath(entity, from, to))) {
            Entity wholeEntity = CQtils.getWholeEntity(entity);
            if (this.victims.add(wholeEntity)) {
                wholeEntity.invulnerableTime = 0;
                entity.hurt(this.damageSources().mobProjectile(this, owner), (float) owner.getAttributeValue(Attributes.ATTACK_DAMAGE));
            }
        }
    }

    private static boolean isOnPath(Entity entity, Vec3 from, Vec3 to) {
        AABB box = entity.getBoundingBox().inflate(HIT_RADIUS);
        return box.contains(from) || box.clip(from, to).isPresent();
    }

    private void plant(ServerLevel level) {
        this.planted = true;
        this.setXRot(PLANTED_PITCH);
        this.victims.clear();
        this.playSound(SoundEvents.POINTED_DRIPSTONE_LAND, 1, 0.8f);
        if (this.isSoul()) {
            this.playSound(SoundEvents.BREEZE_JUMP, 1, 0.5f);
        }
        this.owesSkeleton = true;
        this.makeSkeleton(level);
    }

    private void makeSkeleton(ServerLevel level) {
        WitherBeast owner = this.getOwner();
        if (owner == null) {
            return;
        }
        if (!this.owesSkeleton && owner.getTarget() != null && ++this.ticksSinceSkeleton >= SKELETON_INTERVAL_TICKS) {
            this.ticksSinceSkeleton = 0;
            this.owesSkeleton = true;
        }
        if (this.owesSkeleton) {
            WitherBeastSkeleton.spawn(level, owner, this.position(), 1, this.isSoul());
            this.owesSkeleton = false;
        }
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Soul", this.isSoul());
        tag.putBoolean("Planted", this.planted);
        tag.putBoolean("OwesSkeleton", this.owesSkeleton);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_SOUL, tag.getBoolean("Soul"));
        this.planted = tag.getBoolean("Planted");
        this.owesSkeleton = tag.getBoolean("OwesSkeleton");
    }
}
