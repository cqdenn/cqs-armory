package com.example.cqsarmory.data.entity.living;

import io.redspace.ironsspellbooks.entity.spells.fireball.SmallMagicFireball;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class BulletHellSpecial extends ScorchedBlazeSpecial {
    private static final int VOLLEY_INTERVAL = 5;
    private static final float SPEED = 0.6f;
    private static final float DAMAGE = 4f;

    public BulletHellSpecial(ScorchedBlaze blaze) {
        super(blaze);
    }

    @Override
    public void tickAttack(int attackTicks) {
        if (attackTicks % VOLLEY_INTERVAL != 0 || !(this.blaze.level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity target = this.blaze.getTarget();
        boolean atTarget = target != null && (attackTicks / VOLLEY_INTERVAL) % 2 == 1;
        Vec3 center = this.blaze.specialCenter();
        for (ScorchedBlazeRod rod : this.blaze.rodEntities()) {
            Vec3 start = rod.getBoundingBox().getCenter();
            Vec3 aim = atTarget ? target.getEyePosition() : new Vec3(center.x, start.y, center.z);
            SmallMagicFireball fireball = new SmallMagicFireball(level, this.blaze);
            fireball.setPos(start);
            fireball.setDamage(DAMAGE);
            fireball.shoot(aim.subtract(start).normalize(), SPEED);
            level.addFreshEntity(fireball);
        }
    }
}
