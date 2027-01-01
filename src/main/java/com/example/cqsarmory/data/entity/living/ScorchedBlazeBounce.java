package com.example.cqsarmory.data.entity.living;

import io.redspace.ironsspellbooks.entity.spells.magma_ball.FireField;
import io.redspace.skillcasting.skill.PlayableSound;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public class ScorchedBlazeBounce extends ScorchedBlazeMove {
    private static final float TOUCH_DAMAGE = 40f;
    private static final int JUMPS = 3;
    private static final int TICKS_BEFORE_JUMP = 10;
    private static final double MAX_DISTANCE = 24;
    private static final double JUMP_SPEED = 1;
    private static final double GRAVITY = 0.16;
    private static final double VERTICAL_DRAG = 0.98;
    private static final double HORIZONTAL_DRAG = 0.91;
    private static final int TICKS_IN_AIR = 14;
    private static final double DISTANCE_PER_START_SPEED = (1 - Math.pow(HORIZONTAL_DRAG, TICKS_IN_AIR)) / (1 - HORIZONTAL_DRAG);
    private static final float POOL_RADIUS = 3f;
    private static final int POOL_DURATION = 100;
    private static final PlayableSound LANDING_SOUND = PlayableSound.of(SoundEvents.GENERIC_EXPLODE, 2f, 0.9f, 1.1f);

    private int jumps;
    private int ticksOnGround;
    @Nullable
    private Vec3 jumpVelocity;

    public ScorchedBlazeBounce(ScorchedBlaze blaze) {
        super(blaze);
    }

    @Override
    public boolean tick(LivingEntity target) {
        if (this.jumpVelocity != null) {
            this.hurtTouched(TOUCH_DAMAGE);
            if (this.jumpVelocity.y < 0 && this.blaze.onGround()) {
                this.land();
            } else {
                this.jumpVelocity = this.jumpVelocity.subtract(0, GRAVITY, 0).multiply(HORIZONTAL_DRAG, VERTICAL_DRAG, HORIZONTAL_DRAG);
            }
        } else if (this.ticksOnGround >= TICKS_BEFORE_JUMP && this.blaze.onGround()) {
            this.jump(target);
        } else if (this.jumps == 0 && this.ticksOnGround == 0) {
            this.blaze.triggerAnim("attack", "spell_raise");
        }
        this.ticksOnGround++;
        this.move(this.jumpVelocity != null ? this.jumpVelocity : FALL);
        return this.jumps == JUMPS && this.jumpVelocity == null;
    }

    private void land() {
        FireField pool = new FireField(this.blaze.level());
        pool.setCircular();
        this.leaveFire(pool, POOL_RADIUS, POOL_DURATION);
        LANDING_SOUND.play(this.blaze.level(), this.blaze.position(), this.blaze.getSoundSource());
        this.jumpVelocity = null;
        this.ticksOnGround = 0;
    }

    private void jump(LivingEntity target) {
        Vec3 offset = target.position().subtract(this.blaze.position()).multiply(1, 0, 1);
        double distance = Math.min(offset.length(), MAX_DISTANCE);
        this.jumpVelocity = offset.normalize().scale(distance / DISTANCE_PER_START_SPEED).add(0, JUMP_SPEED, 0);
        this.jumps++;
        this.forgetTouched();
        this.blaze.lookAt(target, 360, 360);
        this.blaze.triggerAnim("attack", "spell_burst");
        this.blaze.playSound(SoundEvents.BREEZE_SHOOT, 2f, 0.5f);
    }
}
