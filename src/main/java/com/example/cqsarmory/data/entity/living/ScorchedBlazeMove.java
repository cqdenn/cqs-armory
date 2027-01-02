package com.example.cqsarmory.data.entity.living;

import com.example.cqsarmory.utils.CQtils;
import io.redspace.ironsspellbooks.entity.spells.magma_ball.FireField;
import net.minecraft.world.entity.Entity;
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
    private static final float FIRE_DAMAGE = 2f;
    private static final int MAX_HEIGHT_ABOVE_FIRE = 6;

    protected final ScorchedBlaze blaze;
    private final Set<Entity> touched = new HashSet<>();

    protected ScorchedBlazeMove(ScorchedBlaze blaze) {
        this.blaze = blaze;
    }

    protected void move(Vec3 velocity) {
        this.blaze.setDeltaMovement(velocity);
        this.blaze.hasImpulse = true;
        this.blaze.resetFallDistance();
    }

    protected void hurtTouched(float damage) {
        for (Entity victim : CQtils.getAttackTargets(this.blaze.level(), this.blaze, this.blaze.getBoundingBox())) {
            if (this.touched.add(CQtils.getWholeEntity(victim))) {
                victim.hurt(this.blaze.damageSources().mobAttack(this.blaze), damage);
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
