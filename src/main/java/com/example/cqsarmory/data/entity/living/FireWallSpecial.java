package com.example.cqsarmory.data.entity.living;

import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import io.redspace.skillcasting.relation.Allyship;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class FireWallSpecial extends ScorchedBlazeSpecial {
    private static final double HEIGHT = 3.0;
    private static final int HIT_INTERVAL = 10;
    private static final float DAMAGE = 6f;
    private static final int FIRE_TICKS = 60;
    private static final double PARTICLES_PER_BLOCK = 0.6;

    public FireWallSpecial(ScorchedBlaze blaze) {
        super(blaze);
    }

    @Override
    public void tickAttack(int attackTicks) {
        Level level = this.blaze.level();
        List<ScorchedBlazeRod> rods = this.blaze.specialRods();
        int walls = rods.size() == 2 ? 1 : rods.size();
        for (int i = 0; i < walls; i++) {
            ScorchedBlazeRod from = rods.get(i);
            ScorchedBlazeRod to = rods.get((i + 1) % rods.size());
            if (!this.blaze.isRodAlive(from.index) || !this.blaze.isRodAlive(to.index)) {
                continue;
            }
            Vec3 start = this.blaze.ringPosition(from);
            Vec3 end = this.blaze.ringPosition(to);
            if (level instanceof ServerLevel) {
                if (attackTicks % HIT_INTERVAL == 0) {
                    this.burn(level, start, end);
                }
            } else {
                spawnFlames(level, start, end);
            }
        }
    }

    private void burn(Level level, Vec3 start, Vec3 end) {
        double bottom = Math.min(start.y, end.y);
        double top = Math.max(start.y, end.y) + HEIGHT;
        AABB wallBounds = new AABB(start.x, bottom, start.z, end.x, top, end.z).inflate(1);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, wallBounds, entity -> Allyship.canHurt(this.blaze, entity))) {
            AABB box = target.getBoundingBox();
            double y = Mth.clamp(box.getCenter().y, bottom, top);
            if (box.clip(new Vec3(start.x, y, start.z), new Vec3(end.x, y, end.z)).isPresent()) {
                target.hurt(this.blaze.damageSources().mobAttack(this.blaze), DAMAGE);
                target.setRemainingFireTicks(FIRE_TICKS);
            }
        }
    }

    private static void spawnFlames(Level level, Vec3 start, Vec3 end) {
        int count = Mth.ceil(start.distanceTo(end) * PARTICLES_PER_BLOCK);
        for (int i = 0; i < count; i++) {
            Vec3 point = start.lerp(end, Utils.random.nextDouble()).add(0, Utils.random.nextDouble() * HEIGHT, 0);
            level.addParticle(ParticleHelper.FIRE, point.x, point.y, point.z, 0, 0.05, 0);
        }
    }
}
