package com.example.cqsarmory.data.entity.living;

import io.redspace.ironsspellbooks.entity.spells.fireball.MagicFireball;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ChargedFireballSpecial extends ScorchedBlazeSpecial {
    private static final int CHARGE_TICKS = 200;
    private static final double HEIGHT_ABOVE_HEAD = 3.5;
    private static final float DAMAGE_PER_ROD = 10f;

    public ChargedFireballSpecial(ScorchedBlaze blaze) {
        super(blaze);
    }

    @Override
    public void tickAttack(int attackTicks) {
        if (attackTicks > CHARGE_TICKS) {
            return;
        }
        Vec3 chargePoint = this.blaze.position().add(0, this.chargeHeight(), 0);
        Level level = this.blaze.level();
        if (level instanceof ServerLevel serverLevel) {
            if (attackTicks == 0) {
                this.blaze.triggerAnim("attack", "spell_charge");
            } else if (attackTicks == CHARGE_TICKS && this.blaze.getTarget() != null) {
                this.fire(serverLevel, chargePoint, this.blaze.getTarget());
            }
        } else {
            this.spawnChargeParticles(level, chargePoint);
        }
    }

    public double chargeHeight() {
        return this.blaze.getBbHeight() + HEIGHT_ABOVE_HEAD;
    }

    public float chargeProgress(float partialTick) {
        return (this.blaze.specialAttackTicks() + partialTick) / CHARGE_TICKS;
    }

    @Override
    public void onRodDestroyed(ScorchedBlazeRod rod) {
        this.blaze.endSpecial();
    }

    private void fire(ServerLevel level, Vec3 chargePoint, LivingEntity target) {
        int rods = this.blaze.specialRods().size();
        MagicFireball fireball = new MagicFireball(level, this.blaze);
        fireball.setPos(chargePoint.subtract(0, fireball.getBbHeight() / 2, 0));
        fireball.setDamage(DAMAGE_PER_ROD * rods);
        fireball.setRadius(1 + 0.5f * rods);
        fireball.shoot(target.getEyePosition().subtract(chargePoint).normalize(), 1.0f);
        level.addFreshEntity(fireball);
        this.blaze.triggerAnim("attack", "spell_burst");
    }

    private void spawnChargeParticles(Level level, Vec3 chargePoint) {
        for (ScorchedBlazeRod rod : this.blaze.liveRods()) {
            Vec3 start = rod.getBoundingBox().getCenter();
            Vec3 velocity = chargePoint.subtract(start).scale(0.05);
            level.addParticle(ParticleHelper.FIRE, start.x, start.y, start.z, velocity.x, velocity.y, velocity.z);
        }
    }
}
