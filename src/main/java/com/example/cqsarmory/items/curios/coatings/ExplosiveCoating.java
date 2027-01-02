package com.example.cqsarmory.items.curios.coatings;

import com.example.cqsarmory.utils.CQtils;
import com.example.cqsarmory.items.curios.OnHitCoating;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.network.particles.FieryExplosionParticlesPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

public class ExplosiveCoating extends OnHitCoating {
    public ExplosiveCoating(Properties properties, String slotIdentifier) {
        super(properties, slotIdentifier);
    }

    @Override
    public void doOnHitEffect(Player attacker, LivingEntity target, float hitDamage) {
        var x = target.getX();
        var y = target.getY();
        var z = target.getZ();
        float damage = hitDamage / 5;
        var hitPos = target.position().add(0, 1.5, 0);
        Level level = attacker.level();
        float radius = 2 + (hitDamage / 50);
        var victims = level.getEntities((Entity) null, new AABB(hitPos, hitPos).inflate(radius), entity -> CQtils.canBeAttacked(entity) && CQtils.hasLineOfSight(level, hitPos, entity));
        for (Entity victim : CQtils.nearestPieces(victims, hitPos)) {
            DamageSources.applyDamage(victim, damage, new DamageSource(level.damageSources().damageTypes.getHolder(DamageTypes.EXPLOSION).get(), null, attacker));
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(target, new FieryExplosionParticlesPacket(target.getBoundingBox().getCenter(), radius));
        //MagicManager.spawnParticles(level, ParticleTypes.EXPLOSION, x, y, z, 3, 0.1, 0.1, 0.1, 0.3, true);
        level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS);
        //MagicManager.spawnParticles(level, new BlastwaveParticleOptions(1, 1, 1, radius * 1.2f), x, y, z, 1, 0, 0, 0, 0, true);
    }
}
