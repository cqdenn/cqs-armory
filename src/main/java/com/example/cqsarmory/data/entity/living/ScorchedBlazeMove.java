package com.example.cqsarmory.data.entity.living;

import io.redspace.ironsspellbooks.entity.spells.magma_ball.FireField;
import io.redspace.skillcasting.relation.Allyship;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * An attack that moves the blaze itself.
 */
public abstract class ScorchedBlazeMove implements ScorchedBlazeAttack {
    protected static final Vec3 FALL = new Vec3(0, -1, 0);
    private static final float TOUCH_DAMAGE = 16f;
    private static final float FIRE_DAMAGE = 2f;
    private static final int MAX_HEIGHT_ABOVE_FIRE = 6;

    protected final ScorchedBlaze blaze;
    private final Set<LivingEntity> touched = new HashSet<>();

    protected ScorchedBlazeMove(ScorchedBlaze blaze) {
        this.blaze = blaze;
    }

    protected void move(Vec3 velocity) {
        this.blaze.setDeltaMovement(velocity);
        this.blaze.hasImpulse = true;
        this.blaze.resetFallDistance();
    }

    protected void hurtTouched() {
        for (LivingEntity victim : this.blaze.level().getEntitiesOfClass(LivingEntity.class, this.blaze.getBoundingBox(),
                entity -> entity != this.blaze && Allyship.canHurt(this.blaze, entity))) {
            if (this.touched.add(victim)) {
                victim.hurt(this.blaze.damageSources().mobAttack(this.blaze), TOUCH_DAMAGE);
            }
        }
    }

    protected void forgetTouched() {
        this.touched.clear();
    }

    protected void leaveFire(FireField fire, float radius, int durationTicks) {
        Vec3 position = this.blaze.position();
        BlockHitResult ground = this.blaze.level().clip(new ClipContext(position.add(0, 0.1, 0), position.subtract(0, MAX_HEIGHT_ABOVE_FIRE, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.blaze));
        if (ground.getType() == HitResult.Type.MISS) {
            return;
        }
        fire.setOwner(this.blaze);
        fire.setDamage(FIRE_DAMAGE);
        fire.setRadius(radius);
        fire.setDuration(durationTicks);
        fire.setPos(ground.getLocation());
        this.blaze.level().addFreshEntity(fire);
    }
}
