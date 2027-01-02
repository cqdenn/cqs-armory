package com.example.cqsarmory.data.entity.living;

import com.example.cqsarmory.utils.CQtils;
import io.redspace.ironsspellbooks.util.Utils;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import io.redspace.skillcasting.relation.Allyship;
import io.redspace.skillcasting.util.SkillcastingUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class FireFountainSpecial extends ScorchedBlazeSpecial {
    private static final int CONES = 4;
    private static final float TURN_DEGREES_PER_TICK = 3f;
    private static final float CONE_LENGTH = 6f;
    private static final int HIT_INTERVAL = 10;
    private static final float DAMAGE = 5f;
    private static final int FIRE_TICKS = 60;

    public FireFountainSpecial(ScorchedBlaze blaze) {
        super(blaze);
    }

    @Override
    public void tickAttack(int attackTicks) {
        Level level = this.blaze.level();
        for (ScorchedBlazeRod rod : this.blaze.rodEntities()) {
            Vec3 origin = rod.getBoundingBox().getCenter();
            for (int cone = 0; cone < CONES; cone++) {
                float degrees = attackTicks * TURN_DEGREES_PER_TICK + cone * 360f / CONES;
                Vec3 direction = new Vec3(0, 0, 1).yRot(degrees * ((float) Math.PI / 180f));
                if (level instanceof ServerLevel serverLevel) {
                    if (attackTicks % HIT_INTERVAL == 0) {
                        this.burn(serverLevel, origin, direction);
                    }
                } else {
                    spawnFlames(level, origin, direction);
                }
            }
        }
    }

    private void burn(ServerLevel level, Vec3 origin, Vec3 direction) {
        for (Entity target : CQtils.nearestPieces(SkillcastingUtils.collectConeTargets(level, this.blaze, origin, direction, CONE_LENGTH,
                target -> CQtils.canBeAttacked(target) && Allyship.canHurt(this.blaze, CQtils.getWholeEntity(target))), origin)) {
            target.hurt(this.blaze.damageSources().mobAttack(this.blaze), DAMAGE);
            CQtils.getWholeEntity(target).setRemainingFireTicks(FIRE_TICKS);
        }
    }

    private static void spawnFlames(Level level, Vec3 origin, Vec3 direction) {
        RandomSource random = Utils.random;
        for (int i = 0; i < 3; i++) {
            Vec3 spread = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).scale(0.08);
            Vec3 velocity = direction.scale(0.5).add(spread);
            level.addParticle(ParticleHelper.FIRE, origin.x, origin.y, origin.z, velocity.x, velocity.y, velocity.z);
        }
    }
}
