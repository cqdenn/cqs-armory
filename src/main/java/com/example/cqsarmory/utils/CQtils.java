package com.example.cqsarmory.utils;

import net.neoforged.neoforge.entity.PartEntity;
import io.redspace.ironsspellbooks.entity.spells.ice_tomb.IceTombEntity;
import io.redspace.ironsspellbooks.entity.mobs.frozen_humanoid.FrozenHumanoid;
import com.example.cqsarmory.config.ServerConfigs;
import com.example.cqsarmory.data.AbilityData;
import com.example.cqsarmory.data.DamageData;
import com.example.cqsarmory.data.entity.ability.*;
import com.example.cqsarmory.network.*;
import com.example.cqsarmory.registry.DamageTypes;
import com.example.cqsarmory.registry.ItemRegistry;
import com.example.cqsarmory.registry.MobEffectRegistry;
import io.redspace.bowattributes.registry.BowAttributes;
import io.redspace.ironsspellbooks.data.MagicData;
import io.redspace.ironsspellbooks.registries.AttributeRegistry;
import io.redspace.ironsspellbooks.spells.SpellDamageSource;
import io.redspace.ironsspellbooks.entity.spells.wall_of_fire.WallOfFireEntity;
import io.redspace.ironsspellbooks.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.entity.spells.ChainLightning;
import io.redspace.ironsspellbooks.entity.spells.black_hole.BlackHole;
import io.redspace.ironsspellbooks.entity.spells.root.RootEntity;
import io.redspace.ironsspellbooks.network.particles.FieryExplosionParticlesPacket;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.skillcasting.cast.CastContext;
import io.redspace.skillcasting.cast.SkillcastingData;
import io.redspace.skillcasting.cast.CastSource;
import io.redspace.skillcasting.selection.SkillSelectionManager;
import io.redspace.skillcasting.relation.Allyship;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public class CQtils {

    //public static final Map<AbstractSpell, Supplier<SchoolType>> schoolMap = buildSchoolMap();

    public static int MOMENTUM_BASE_COST = 5;
    public static int CLASS_ABILITIES_DECAY_TIME = 20 * 15;//15 seconds

    public static void doMomentumMovement (ServerPlayer player, Vec3 motion) {
        //motion + fall damage
        player.push(motion.x, motion.y, motion.z);
        player.hurtMarked = true;
        player.addEffect(new MobEffectInstance(io.redspace.ironsspellbooks.registries.MobEffectRegistry.FALL_DAMAGE_IMMUNITY, 40, 0, false, false, false));

        //momentum
        float newMomentumTest = (AbilityData.get(player).getMomentum() - MOMENTUM_BASE_COST + (float) player.getAttributeValue(com.example.cqsarmory.registry.AttributeRegistry.MOMENTUM_MOVEMENT_COST_REDUCTION));
        float newMomentum = newMomentumTest > player.getAttribute(com.example.cqsarmory.registry.AttributeRegistry.MIN_MOMENTUM).getValue() ? newMomentumTest : (float) player.getAttribute(com.example.cqsarmory.registry.AttributeRegistry.MIN_MOMENTUM).getValue();
        AbilityData.get(player).setMomentum(newMomentum);
        PacketDistributor.sendToPlayer(player, new SyncMomentumPacket((int) newMomentum));

        //booster effects
        //if (ItemRegistry.QUICKDRAW.get().isEquippedBy(player)) player.addEffect(new MobEffectInstance(com.example.cqsarmory.registry.MobEffectRegistry.INSTA_DRAW, 20, 0, false, false, true)); duplicate name

        //reload crossbows
        if (ItemRegistry.QUICKDRAW.get().isEquippedBy(player)) {
            for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
                ItemStack crossbowStack = player.getInventory().getItem(i);
                if (crossbowStack.getItem() instanceof CrossbowItem) {
                    if (!CrossbowItem.isCharged(crossbowStack) && CrossbowItem.tryLoadProjectiles(player, crossbowStack)) {

                        if (player instanceof ServerPlayer serverPlayer) {
                            int newArrowCount = AbilityData.get(player).quiverArrowCount;
                            PacketDistributor.sendToPlayer(serverPlayer, new SyncQuiverArrowsPacket(newArrowCount));
                        }

                        CrossbowItem.ChargingSounds crossbowitem$chargingsounds = CrossbowShortcuts.getChargingSounds(crossbowStack);
                        crossbowitem$chargingsounds.end()
                                .ifPresent(
                                        p_352852_ -> player.level().playSound(
                                                null,
                                                player.getX(),
                                                player.getY(),
                                                player.getZ(),
                                                p_352852_.value(),
                                                player.getSoundSource(),
                                                1.0F,
                                                1.0F / (Utils.random.nextFloat() * 0.5F + 1.0F) + 0.2F
                                        )
                                );
                    }
                }
            }
        }

        //arrow damage stacks
        if (ItemRegistry.KINETIC_STRIKE.get().isEquippedBy(player)) {
            var effect = player.getEffect(MobEffectRegistry.KINETIC_STRIKE);
            if (effect != null) {
                player.addEffect(new MobEffectInstance(MobEffectRegistry.KINETIC_STRIKE, 100, Math.min(effect.getAmplifier() + 1, 9), false, false, true));
            } else {
                player.addEffect(new MobEffectInstance(MobEffectRegistry.KINETIC_STRIKE, 100, 0, false, false, true));
            }
        }

        //explosive jump if equipped
        if (ItemRegistry.BLAST_DASH.get().isEquippedBy(player)) {
            Vec3 pos = player.position().subtract(0, 0.5, 0);
            float radius = 1.5f;
            float dmg = (float) player.getAttributeValue(com.example.cqsarmory.registry.AttributeRegistry.MAX_MOMENTUM);
            DamageSource damageSource = player.level().damageSources().explosion(null, player); //swapped because game bad
            var targets = getAttackTargets(player.level(), player, new AABB(pos, pos).inflate(radius, radius, radius), target -> hasLineOfSight(player.level(), pos, target));
            for (Entity target : targets) {
                target.hurt(damageSource, dmg);//dmg tbd, maybe scale with something? idk // update: scales with momentum this might be op idk but it sucked before
            }
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new FieryExplosionParticlesPacket(pos, radius));
            player.level().playSound(null, pos.x, pos.y, pos.z, SoundEvents.DRAGON_FIREBALL_EXPLODE, player.getSoundSource(), 0.7f, 1f);
        }else {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), io.redspace.ironsspellbooks.registries.SoundRegistry.LIGHTNING_WOOSH_01.get(), player.getSoundSource(), 0.75f, 2);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREEZE_DEATH, player.getSoundSource(), 0.2f, 2);

            Vec3 bottom = player.getBoundingBox().getBottomCenter();
            double dx = motion.scale(-1).x;
            double dy = motion.scale(-1).y;
            double dz = motion.scale(-1).z;
            MagicManager.spawnParticles(player.level(), ParticleTypes.CLOUD, bottom.x, bottom.y, bottom.z, 100, dx, dy, dz, 0, false);
        }

    }

    public static void addMomentum (Player player) {
        float newMomentumTest = (AbilityData.get(player).getMomentum() + (float) player.getAttribute(com.example.cqsarmory.registry.AttributeRegistry.MOMENTUM_ON_HIT).getValue()/* * abilityGainMultiplier*/);
        float newMomentum = newMomentumTest < player.getAttribute(com.example.cqsarmory.registry.AttributeRegistry.MAX_MOMENTUM).getValue() ? newMomentumTest : (float) player.getAttribute(com.example.cqsarmory.registry.AttributeRegistry.MAX_MOMENTUM).getValue();
        AbilityData.get(player).setMomentum(newMomentum);
        PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncMomentumPacket((int) newMomentum));
        AbilityData.get(player).combatEndMomentum = player.tickCount + CQtils.CLASS_ABILITIES_DECAY_TIME;
    }

    public static int getEffectiveBowCastTime(CastContext castContext) {
        double entityCastTimeModifier = 1;
        if (castContext.entityOwner() instanceof LivingEntity living && living.getAttributeValue(BowAttributes.DRAW_SPEED) > 0) {
            entityCastTimeModifier = living.getAttributeValue(BowAttributes.DRAW_SPEED);
        }
        return Math.round(castContext.skill().value().provideCastTimeTicks(castContext) / (float) entityCastTimeModifier);
    }

    public static void doGenericMageAOE(LivingEntity owner, Entity directEntity, Vec3 from, float radius, float baseDamage) {
        Vector3f center = new Vector3f(1, 1f, 1f);
        var x = from.x;
        var y = from.y;
        var z = from.z;
        Level level = owner.level();
        DamageSource damageSource = new DamageSource(level.damageSources().damageTypes.getHolder(DamageTypes.MAGE_AOE).get(), directEntity, owner);
        //float damage = (float) livingEntity.getAttributeValue(AttributeRegistry.MAX_MANA) / 40; //2.5% of max mana
        float damage = (float) (baseDamage * owner.getAttributeValue(AttributeRegistry.SPELL_POWER));
        var targets = getAttackTargets(level, owner, new AABB(from, from).inflate(radius, 1, radius), target -> hasLineOfSight(level, from, target));

        if (!owner.level().isClientSide) {
            genericMageAOEParticlesServer(owner.level(), radius, center, from);
            level.playSound(null, x, y, z, SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 0.2f, 0.5f);
        } else {
            level.addParticle(new BlastwaveParticleOptions(center, radius), x, y + .165f, z, 0, 0, 0);
            level.addParticle(new BlastwaveParticleOptions(center, radius), x, y + .135f, z, 0, 0, 0);
            level.addParticle(new BlastwaveParticleOptions(center, radius * 1.02f), x, y + .135f, z, 0, 0, 0);
            level.addParticle(new BlastwaveParticleOptions(center, radius * 0.98f), x, y + .135f, z, 0, 0, 0);
        }

        for (Entity target : targets) {
            target.hurt(damageSource, damage);
        }
    }

    public static int getDefaultManaSpent(LivingEntity living) {
        return ItemRegistry.MANASAVER.get().isEquippedBy(living) ? 250 : 500;
    }

    public static int getAOETimeSeconds(LivingEntity living) {
        return ItemRegistry.CHRONOWARP_RUNE.get().isEquippedBy(living) ? 16 : 8;
    }

    public static void doHealingMageAOE(LivingEntity owner, Vec3 from, float radius, float healing) {
        Vector3f center = new Vector3f(1f, 0f, 0f);
        var x = from.x;
        var y = from.y;
        var z = from.z;
        Level level = owner.level();
        float heal = (float) (healing * owner.getAttributeValue(AttributeRegistry.SPELL_POWER) * owner.getAttributeValue(AttributeRegistry.HOLY_SPELL_POWER));
        var entities = level.getEntities((Entity) null, new AABB(from, from).inflate(radius, 1, radius), (targeted) -> CQtils.isFriendlyFireBetween(owner, targeted) && Utils.hasLineOfSight(level, from, targeted.position(), true));

        if (!owner.level().isClientSide) {
            genericMageAOEParticlesServer(owner.level(), radius, center, from);
            level.playSound(null, x, y, z, SoundRegistry.HOLY_CAST, SoundSource.PLAYERS, 0.2f, 1.2f);
        } else {
            level.addParticle(new BlastwaveParticleOptions(center, radius), x, y + .165f, z, 0, 0, 0);
            level.addParticle(new BlastwaveParticleOptions(center, radius), x, y + .135f, z, 0, 0, 0);
            level.addParticle(new BlastwaveParticleOptions(center, radius * 1.02f), x, y + .135f, z, 0, 0, 0);
            level.addParticle(new BlastwaveParticleOptions(center, radius * 0.98f), x, y + .135f, z, 0, 0, 0);
        }

        for (Entity target : entities) {
            if (target instanceof LivingEntity living) {
                living.heal(heal);
            }
        }
        entities.clear();
    }

    public static void genericMageAOEParticlesServer(Level level, float radius, Vector3f center, Vec3 from) {
        var x = from.x;
        var y = from.y;
        var z = from.z;

        MagicManager.spawnParticles(level, new BlastwaveParticleOptions(center, radius), x, y + .165f, z, 1, 0, 0, 0, 0, false);
        MagicManager.spawnParticles(level, new BlastwaveParticleOptions(center, radius), x, y + .135f, z, 1, 0, 0, 0, 0, false);
        MagicManager.spawnParticles(level, new BlastwaveParticleOptions(center, radius * 1.02f), x, y + .135f, z, 1, 0, 0, 0, 0, false);
        MagicManager.spawnParticles(level, new BlastwaveParticleOptions(center, radius * 0.98f), x, y + .135f, z, 1, 0, 0, 0, 0, false);
    }

    public static void disableShield(Player player, int ticks, boolean playSound) {
        player.getCooldowns().addCooldown(player.getUseItem().getItem(), ticks);
        player.stopUsingItem();
        if (playSound) {
            player.level().playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    SoundEvents.SHIELD_BREAK,
                    player.getSoundSource(),
                    1F,
                    0.8F + Utils.random.nextFloat() * 0.4F
            );
        }
    }

    public static void addBleedStacks(LivingEntity attacker, LivingEntity target, int stacks, int duration) {
        target.addEffect(new MobEffectInstance(MobEffectRegistry.BLEED, duration, 0, false, false, true));
        if (!target.hasEffect(MobEffectRegistry.BLEED)) return;
        DamageData.get(target).bleedStacks.putIfAbsent(attacker, 0);
        int newStacks = (int) Math.min(attacker.getAttributeValue(com.example.cqsarmory.registry.AttributeRegistry.MAX_BLEED_STACKS), DamageData.get(target).bleedStacks.get(attacker) + stacks);
        DamageData.get(target).bleedStacks.put(attacker, newStacks);
    }

    public static ItemStack getAttackingWeaponItem(LivingEntity attacker, DamageSource source) {
        if (source.getDirectEntity() instanceof OrbExplosion explosion) source = explosion.getSource();
        if (source.getDirectEntity() instanceof ChainLightningEnchantEntity lightning) return lightning.getWeapon();
        if (source.getDirectEntity() instanceof FrostAspectEnchantEntity frost) return frost.getWeapon();
        if (source.getDirectEntity() instanceof FrostAspectEnchantProjectileEntity frostProj)
            return frostProj.getWeapon();
        if (source.getDirectEntity() instanceof FireAspectEnchantEntity fire) return fire.getWeapon();
        if (source.getDirectEntity() instanceof Projectile projectile && projectile.getWeaponItem() != null)
            return projectile.getWeaponItem();
        String castSlot = getLastCastEquipmentSlot(attacker);
        boolean isWeaponCasting = castSlot.equals(SkillSelectionManager.OFFHAND) || castSlot.equals(SkillSelectionManager.MAINHAND);
        if (source instanceof SpellDamageSource && isWeaponCasting)
            return castSlot.equals(SkillSelectionManager.OFFHAND) ? attacker.getOffhandItem() : attacker.getMainHandItem();
        return attacker.getMainHandItem();
    }

    public static String getLastCastEquipmentSlot(Entity entity) {
        if (!SkillcastingData.has(entity)) return "";
        CastSource source = SkillcastingData.get(entity).lastCastSource();
        return source == null ? "" : source.equipmentSlot();
    }

    public static ItemStack getLastCastWeaponItem(LivingEntity entity) {
        return getLastCastEquipmentSlot(entity).equals(SkillSelectionManager.OFFHAND) ? entity.getOffhandItem() : entity.getMainHandItem();
    }

    public static boolean hasNoInvulnerabilityTicks(DamageSource source) {
        return (ServerConfigs.DISABLE_IFRAMES.get() && !(source.getDirectEntity() instanceof WallOfFireEntity) && !source.is(net.minecraft.world.damagesource.DamageTypes.IN_FIRE))
                || source.getDirectEntity() instanceof AbilityArrow
                || source.is(DamageTypes.BLEEDING)
                || source.is(Tags.DamageTypes.IS_POISON);
    }

    public static boolean isFriendlyFireBetween(@Nullable Entity attacker, @Nullable Entity target) {
        // ice is there to be broken, also by its owner
        if (target instanceof FrozenHumanoid) {
            return false;
        }
        if (target instanceof IceTombEntity && target.getFirstPassenger() != null) {
            return isFriendlyFireBetween(attacker, target.getFirstPassenger());
        }
        return target != null && Allyship.allyshipBetween(attacker, target) == Allyship.FRIEND;
    }

    public static Entity getWholeEntity(Entity entity) {
        return entity instanceof PartEntity<?> part ? part.getParent() : entity;
    }

    public static boolean canBeAttacked(Entity entity) {
        // breaking an ice tomb already hurts the entity inside
        return entity.isAttackable() && Utils.canHitWithRaycast(entity) && !(entity.getVehicle() instanceof IceTombEntity);
    }

    public static List<Entity> getAttackTargets(Level level, @Nullable Entity attacker, AABB area) {
        return getAttackTargets(level, attacker, area, target -> true);
    }

    public static List<Entity> getAttackTargets(Level level, @Nullable Entity attacker, AABB area, Predicate<Entity> filter) {
        return nearestPieces(level.getEntities(attacker, area, entity -> canBeAttacked(entity) && !isFriendlyFireBetween(attacker, getWholeEntity(entity)) && filter.test(entity)), area.getCenter());
    }

    /**
     * Keeps one piece of each multipart entity, so that an attack hits it once.
     */
    public static List<Entity> nearestPieces(Collection<Entity> entities, Vec3 center) {
        Set<Entity> wholeEntities = new HashSet<>();
        return entities.stream()
                .sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(center)))
                .filter(entity -> wholeEntities.add(getWholeEntity(entity)))
                .toList();
    }

    /**
     * Unlike {@link Utils#hasLineOfSight}, a solid target does not block the view of itself.
     */
    public static boolean hasLineOfSight(Level level, Vec3 start, Entity target) {
        Vec3 end = target.getBoundingBox().getCenter();
        boolean blockedByEntity = level.getEntities((Entity) null, new AABB(start, end), entity -> entity.canBeCollidedWith() && entity.canBeHitByProjectile() && getWholeEntity(entity) != getWholeEntity(target))
                .stream().anyMatch(entity -> Utils.checkEntityIntersecting(entity, start, end, 0).getType() != HitResult.Type.MISS);
        return !blockedByEntity && Utils.hasLineOfSight(level, start, end, false);
    }

    /*private static Map<AbstractSpell, Supplier<SchoolType>> buildSchoolMap() {
        Map<AbstractSpell, Supplier<SchoolType>> schoolMap = new HashMap<>();

        schoolMap.put(SpellRegistry.FANG_STRIKE_SPELL.get(), CQSchoolRegistry.NECROMANCY);
        schoolMap.put(SpellRegistry.RAISE_DEAD_SPELL.get(), CQSchoolRegistry.NECROMANCY);
        schoolMap.put(SpellRegistry.DEVOUR_SPELL.get(), CQSchoolRegistry.NECROMANCY);
        schoolMap.put(SpellRegistry.BLIGHT_SPELL.get(), CQSchoolRegistry.NECROMANCY);
        schoolMap.put(SpellRegistry.SUMMON_VEX_SPELL.get(), CQSchoolRegistry.NECROMANCY);
        schoolMap.put(SpellRegistry.SACRIFICE_SPELL.get(), CQSchoolRegistry.NECROMANCY);
        schoolMap.put(SpellRegistry.BLOOD_SLASH_SPELL.get(), CQSchoolRegistry.NECROMANCY);
        schoolMap.put(SpellRegistry.HEARTSTOP_SPELL.get(), CQSchoolRegistry.NECROMANCY);
        schoolMap.put(SpellRegistry.BLOOD_NEEDLES_SPELL.get(), CQSchoolRegistry.NECROMANCY);

        schoolMap.put(SpellRegistry.MAGIC_MISSILE_SPELL.get(), CQSchoolRegistry.ARCANE);
        schoolMap.put(SpellRegistry.GUST_SPELL.get(), CQSchoolRegistry.ARCANE);
        schoolMap.put(SpellRegistry.STARFALL_SPELL.get(), CQSchoolRegistry.ARCANE);
        schoolMap.put(SpellRegistry.INVISIBILITY_SPELL.get(), CQSchoolRegistry.ARCANE);
        schoolMap.put(SpellRegistry.ELDRITCH_BLAST_SPELL.get(), CQSchoolRegistry.ARCANE);
        schoolMap.put(SpellRegistry.SLOW_SPELL.get(), CQSchoolRegistry.ARCANE);
        schoolMap.put(SpellRegistry.TELEKINESIS_SPELL.get(), CQSchoolRegistry.ARCANE);
        schoolMap.put(SpellRegistry.TELEPORT_SPELL.get(), CQSchoolRegistry.ARCANE);
        schoolMap.put(SpellRegistry.EVASION_SPELL.get(), CQSchoolRegistry.ARCANE);

        schoolMap.put(SpellRegistry.SHIELD_SPELL.get(), SchoolRegistry.HOLY);

        return schoolMap;
    }*/

    /*public static MomentumOrb getRandomOrbType(Level level, Player player) {
        ExplosiveMomentumOrb explosiveMomentumOrb = new ExplosiveMomentumOrb(EntityRegistry.EXPLOSIVE_MOMENTUM_ORB.get(), level, player);
        //BlackHoleMomentumOrb blackHoleMomentumOrb = new BlackHoleMomentumOrb(EntityRegistry.BLACK_HOLE_MOMENTUM_ORB.get(), level, player);
        DodgeMomentumOrb dodgeMomentumOrb = new DodgeMomentumOrb(EntityRegistry.DODGE_MOMENTUM_ORB.get(), level, player);
        //IceExplosionMomentumOrb iceExplosionMomentumOrb = new IceExplosionMomentumOrb(EntityRegistry.ICE_EXPLOSIVE_MOMENTUM_ORB.get(), level, player);
        //RootMomentumOrb rootMomentumOrb = new RootMomentumOrb(EntityRegistry.ROOT_MOMENTUM_ORB.get(), level, player);
        //ChainLightningMomentumOrb chainLightningMomentumOrb = new ChainLightningMomentumOrb(EntityRegistry.CHAIN_LIGHTNING_MOMENTUM_ORB.get(), level, player);
        SpeedMomentumOrb speedMomentumOrb = new SpeedMomentumOrb(EntityRegistry.SPEED_MOMENTUM_ORB.get(), level, player);
        ArrowDamageMomentumOrb arrowDamageMomentumOrb = new ArrowDamageMomentumOrb(EntityRegistry.ARROW_DAMAGE_MOMENTUM_ORB.get(), level, player);
        //InstaDrawMomentumOrb instaDrawMomentumOrb = new InstaDrawMomentumOrb(EntityRegistry.INSTA_DRAW_MOMENTUM_ORB.get(), level, player);

        List<MomentumOrb> orbs = List.of(
                speedMomentumOrb, arrowDamageMomentumOrb*//*, instaDrawMomentumOrb*//*, explosiveMomentumOrb, *//*blackHoleMomentumOrb,*//* dodgeMomentumOrb*//*, iceExplosionMomentumOrb*//**//*, rootMomentumOrb*//**//*, chainLightningMomentumOrb*//*
        );
        return orbs.get(Utils.random.nextIntBetweenInclusive(0, orbs.size() - 1));
    }*/

    public static void momentumOrbEffects(MomentumOrb momentumOrb) {
        Level level = momentumOrb.level();
        Player player = momentumOrb.getCreator();

        if (momentumOrb instanceof SpeedMomentumOrb speedMomentumOrb) {
            int newMomentumSpeedTest = (AbilityData.get(player).momentumOrbEffects.speedStacks + 1);
            int newMomentumSpeed = Math.min(newMomentumSpeedTest, 10); // capped at 10 for some reason idk its hardcoded everywhere at this point FIXME
            AbilityData.get(player).momentumOrbEffects.speedEnd = player.tickCount + (20 * 10);
            PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncMomentumSpeedEndPacket(player.tickCount + (20 * 10)));
            AbilityData.get(player).momentumOrbEffects.speedStacks = newMomentumSpeed;
            PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncMomentumSpeedPacket(newMomentumSpeed));
            speedMomentumOrb.discard();
        } else if (momentumOrb instanceof ExplosiveMomentumOrb explosiveMomentumOrb) {
            float radius = 10;
            float dmg = DamageData.get(explosiveMomentumOrb).lastDamage;
            DamageSource source = DamageData.get(explosiveMomentumOrb).lastSource;

            OrbExplosion orbExplosion = new OrbExplosion(level, explosiveMomentumOrb.getCreator(), dmg, radius, source); // last damage must be updated in MomentumOrb if damage mult is changed
            orbExplosion.moveTo(explosiveMomentumOrb.position());
            level.addFreshEntity(orbExplosion);

            explosiveMomentumOrb.discard();
        } else if (momentumOrb instanceof DodgeMomentumOrb dodgeOrb) {
            player.addEffect(new MobEffectInstance(MobEffectRegistry.DODGE, 20 * 10, 0, false, false, true));
            dodgeOrb.discard();
        } else if (momentumOrb instanceof InstaDrawMomentumOrb instaDrawMomentumOrb) {
            player.addEffect(new MobEffectInstance(MobEffectRegistry.INSTA_DRAW, 20 * 10, 0, false, false, true));
            instaDrawMomentumOrb.discard();
        } else if (momentumOrb instanceof ArrowDamageMomentumOrb arrowDamageMomentumOrb) {
            int newMomentumDamageTest = (AbilityData.get(player).momentumOrbEffects.arrowDamageStacks + 1);
            int newMomentumDamage = Math.min(newMomentumDamageTest, 10); // capped at 10 for some reason idk its hardcoded everywhere at this point FIXME
            AbilityData.get(player).momentumOrbEffects.arrowDamageEnd = player.tickCount + (20 * 10);
            PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncMomentumDamageEndPacket(player.tickCount + (20 * 10)));
            AbilityData.get(player).momentumOrbEffects.arrowDamageStacks = newMomentumDamage;
            PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncMomentumDamagePacket(newMomentumDamage));
            arrowDamageMomentumOrb.discard();
        } else if (momentumOrb instanceof ChainLightningMomentumOrb chainLightningMomentumOrb) {
            ChainLightning chainLightning = new ChainLightning(level, player, player.getBoundingBox().getCenter(), chainLightningMomentumOrb);
            chainLightning.range = 30;
            chainLightning.setDamage(DamageData.get(chainLightningMomentumOrb).lastDamage);
            chainLightning.maxConnections = 20;
            chainLightningMomentumOrb.discard();
            level.addFreshEntity(chainLightning);
            chainLightningMomentumOrb.discard();
        } else if (momentumOrb instanceof IceExplosionMomentumOrb iceExplosionMomentumOrb) {
            float radius = 10;
            float dmg = DamageData.get(iceExplosionMomentumOrb).lastDamage;

            IceOrbExplosion iceOrbExplosion = new IceOrbExplosion(level, iceExplosionMomentumOrb.getCreator(), dmg * 4, radius); // dmg tbd FIXME
            iceOrbExplosion.moveTo(iceExplosionMomentumOrb.position());
            level.addFreshEntity(iceOrbExplosion);

            iceExplosionMomentumOrb.discard();
        } else if (momentumOrb instanceof BlackHoleMomentumOrb blackHoleMomentumOrb) {
            float radius = Math.min(DamageData.get(blackHoleMomentumOrb).lastDamage / 2, 15);
            float dmg = DamageData.get(blackHoleMomentumOrb).lastDamage * 0.5f;

            BlackHole blackHole = new BlackHole(level, player);
            blackHole.setDamage(dmg * 0.5f);
            blackHole.setRadius(radius);
            blackHole.setDuration(120);
            blackHole.moveTo(Utils.moveToRelativeGroundLevel(level, blackHoleMomentumOrb.position(), 6));
            level.addFreshEntity(blackHole);

            blackHoleMomentumOrb.discard();
        } else if (momentumOrb instanceof RootMomentumOrb rootMomentumOrb) {
            float radius = 5;
            var entities = level.getEntities(rootMomentumOrb, new AABB(rootMomentumOrb.position(), rootMomentumOrb.position()).inflate(radius, radius, radius), (targeted) -> !CQtils.isFriendlyFireBetween(player, targeted));

            for (Entity entity : entities) {
                if (entity instanceof LivingEntity target) {
                    Vec3 spawn = target.position();
                    RootEntity rootEntity = new RootEntity(level, player);
                    rootEntity.setDuration(100);
                    rootEntity.setTarget(target);
                    rootEntity.moveTo(spawn);
                    level.addFreshEntity(rootEntity);
                    target.stopRiding();
                    target.startRiding(rootEntity, true);
                }
            }

            rootMomentumOrb.discard();
        }
        if (!level.isClientSide) {
            AbilityData.get(player).momentumOrbsOwned--;
        }
    }

    public static void findOrbLoc(Vec3 startLoc, MomentumOrb orb, Level level) {
        List<MomentumOrb> orbs = new ArrayList<>();
        var entities = level.getEntities(orb, new AABB(startLoc, startLoc).inflate(0.3));
        for (Entity entity : entities) {
            if (entity instanceof MomentumOrb momentumOrb) {
                orbs.add(momentumOrb);
            }
        }
        if (!orbs.isEmpty()) {
            Vec3 add = Utils.getRandomVec3(1).multiply(1, 0, 1).add(0, Utils.random.nextFloat() / 2, 0);
            findOrbLoc(startLoc.add(add), orb, level);
        } else {
            orb.moveTo(startLoc);
        }
    }

    public static ItemStack getPlayerCurioStack(@NotNull Player player, String slot) {
        return CuriosApi.getCuriosInventory(player).flatMap(curios -> curios.findCurio(slot, 0).map(SlotResult::stack)).orElse(ItemStack.EMPTY);
    }

    public static List<ItemStack> getPlayerCurioStacks(@NotNull Player player, String slot) {
        List<ItemStack> stacks = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(handler ->
                handler.getStacksHandler(slot).ifPresent(stacksHandler -> {
                    IDynamicStackHandler stackHandler = stacksHandler.getStacks();
                    for (int i = 0; i < stackHandler.getSlots(); i++) {
                        ItemStack stack = stackHandler.getStackInSlot(i);
                        if (!stack.isEmpty()) {
                            stacks.add(stack);
                        }
                    }
                }));
        return stacks;
    }

    public static boolean isFartherThan (Vec3 pos1, Vec3 pos2, float distance) {
        return pos1.distanceToSqr(pos2) > distance * distance;
    }

    public static boolean isCloserThan (Vec3 pos1, Vec3 pos2, float distance) {
        return pos1.distanceToSqr(pos2) < distance * distance;
    }
}
