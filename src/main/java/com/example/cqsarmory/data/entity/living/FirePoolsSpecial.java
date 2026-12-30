package com.example.cqsarmory.data.entity.living;

import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.entity.spells.magma_ball.FireBomb;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class FirePoolsSpecial extends ScorchedBlazeSpecial {
    private static final int LOB_INTERVAL = 40;
    private static final double SCATTER = 4.0;
    private static final int FLIGHT_TICKS = 20;
    private static final double GRAVITY = 0.05;

    public FirePoolsSpecial(ScorchedBlaze blaze) {
        super(blaze);
    }

    @Override
    public void tickAttack(int attackTicks) {
        if (attackTicks % LOB_INTERVAL != 0 || !(this.blaze.level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity target = this.blaze.getTarget();
        Vec3 aim = target != null ? target.position() : this.blaze.specialCenter();
        for (ScorchedBlazeRod rod : this.blaze.rodEntities()) {
            Vec3 landing = aim.add((Utils.random.nextDouble() * 2 - 1) * SCATTER, 0, (Utils.random.nextDouble() * 2 - 1) * SCATTER);
            Vec3 start = rod.getBoundingBox().getCenter();
            Vec3 offset = landing.subtract(start);
            FireBomb bomb = new FireBomb(level, this.blaze);
            bomb.setPos(start);
            bomb.setDeltaMovement(offset.x / FLIGHT_TICKS, offset.y / FLIGHT_TICKS + GRAVITY * FLIGHT_TICKS / 2, offset.z / FLIGHT_TICKS);
            bomb.setDamage(8);
            bomb.setDotDamage(2);
            bomb.setRadius(3);
            bomb.setEffectDuration(100);
            level.addFreshEntity(bomb);
        }
    }
}
