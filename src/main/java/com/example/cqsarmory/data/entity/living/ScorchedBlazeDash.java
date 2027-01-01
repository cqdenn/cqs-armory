package com.example.cqsarmory.data.entity.living;

import io.redspace.ironsspellbooks.util.Utils;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class ScorchedBlazeDash extends ScorchedBlazeMove {
    private static final float TOUCH_DAMAGE = 25f;
    private static final int MIN_DASHES = 4;
    private static final int MAX_DASHES = 6;
    private static final int MIN_DASH_TICKS = 4;
    private static final int MAX_DASH_TICKS = 12;
    private static final int TICKS_BETWEEN_DASHES = 6;
    private static final float TRAIL_RADIUS = 1f;
    private static final int TICKS_BETWEEN_TRAIL_PIECES = 2;
    private static final int TRAIL_DURATION = 80;

    private int dashesLeft = Utils.random.nextIntBetweenInclusive(MIN_DASHES, MAX_DASHES);
    private final List<ScorchedBlazeFireTrail> trail = new ArrayList<>();
    private boolean dashing;
    private int dashTicks;
    private int ticks = TICKS_BETWEEN_DASHES;
    @Nullable
    private Direction direction;

    public ScorchedBlazeDash(ScorchedBlaze blaze) {
        super(blaze);
    }

    @Override
    public boolean tick(LivingEntity target) {
        if (this.dashing) {
            this.hurtTouched(TOUCH_DAMAGE);
            if (this.ticks % TICKS_BETWEEN_TRAIL_PIECES == 1) {
                ScorchedBlazeFireTrail piece = new ScorchedBlazeFireTrail(this.blaze.level(), this.blaze);
                this.leaveFire(piece, TRAIL_RADIUS, TRAIL_DURATION);
                this.trail.add(piece);
            }
            if (this.ticks == this.dashTicks || this.blaze.horizontalCollision) {
                this.trail.forEach(ScorchedBlazeFireTrail::becomeWall);
                this.trail.clear();
                this.dashing = false;
                this.ticks = 0;
                this.dashesLeft--;
            }
        } else if (this.ticks >= TICKS_BETWEEN_DASHES && this.blaze.onGround()) {
            this.startDash(target);
        }
        this.ticks++;
        this.move(this.dashing ? FALL.relative(this.direction, 1) : FALL);
        return this.dashesLeft == 0;
    }

    private void startDash(LivingEntity target) {
        Vec3 offset = target.position().subtract(this.blaze.position());
        Direction.Axis axis;
        if (this.direction == null) {
            axis = Math.abs(offset.x) > Math.abs(offset.z) ? Direction.Axis.X : Direction.Axis.Z;
        } else {
            axis = this.direction.getClockWise().getAxis();
        }
        this.direction = Direction.fromAxisAndDirection(axis, offset.get(axis) < 0 ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE);
        this.dashTicks = Utils.random.nextIntBetweenInclusive(MIN_DASH_TICKS, MAX_DASH_TICKS);
        this.dashing = true;
        this.ticks = 0;
        this.forgetTouched();
        this.blaze.setYRot(this.direction.toYRot());
        this.blaze.triggerAnim("attack", "attack_rods");
        this.blaze.playSound(SoundEvents.BREEZE_JUMP, 2f, 0.5f);
    }
}
