package com.example.cqsarmory.events;


import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.level.ChunkEvent;
import com.example.cqsarmory.data.structure.DwarvenVillageRoads;
import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.config.ServerConfigs;
import com.example.cqsarmory.data.AbilityData;
import com.example.cqsarmory.data.DamageData;
import com.example.cqsarmory.data.DodgeData;
import com.example.cqsarmory.data.DoubleJumpData;
import com.example.cqsarmory.data.effects.ChainedEffect;
import com.example.cqsarmory.data.entity.ability.*;
import com.example.cqsarmory.data.entity.living.Dwarf;
import com.example.cqsarmory.data.entity.living.Loglin;
import com.example.cqsarmory.data.entity.living.PhantomPhantom;
import com.example.cqsarmory.data.entity.living.ScorchedBlaze;
import com.example.cqsarmory.data.entity.living.ScorchedBlazeRod;
import com.example.cqsarmory.data.entity.living.WitherBeast;
import com.example.cqsarmory.data.entity.living.WitherBeastBonePile;
import com.example.cqsarmory.data.entity.living.WitherBeastBones;
import com.example.cqsarmory.data.entity.living.WitherBeastRib;
import com.example.cqsarmory.data.entity.living.WitherBeastSkeleton;
import com.example.cqsarmory.items.curios.OnBlockCoating;
import com.example.cqsarmory.items.curios.OnHitBooster;
import com.example.cqsarmory.items.curios.OnHitCoating;
import com.example.cqsarmory.items.curios.OnSwingCoating;
import com.example.cqsarmory.items.curios.coatings.HeavyCoating;
import com.example.cqsarmory.network.*;
import com.example.cqsarmory.registry.*;
import com.example.cqsarmory.utils.CQtils;
import io.redspace.bowattributes.registry.BowAttributes;
import io.redspace.ironsspellbooks.config.spell_config.SpellConfigParameter;
import io.redspace.ironsspellbooks.events.config.ModifyDefaultConfigValuesEvent;
import io.redspace.ironsspellbooks.data.MagicData;
import io.redspace.ironsspellbooks.registries.SpellRegistry;
import io.redspace.ironsspellbooks.spells.SpellDamageSource;
import io.redspace.ironsspellbooks.spells.SpellcastingComponentTypes;
import io.redspace.ironsspellbooks.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.damage.ISSDamageTypes;
import io.redspace.ironsspellbooks.data.ManaChangeSource;
import io.redspace.ironsspellbooks.entity.spells.ChainLightning;
import io.redspace.ironsspellbooks.entity.spells.acid_orb.AcidOrb;
import io.redspace.ironsspellbooks.entity.spells.summoned_weapons.SummonedWeaponEntity;
import io.redspace.ironsspellbooks.network.SyncManaPacket;
import io.redspace.ironsspellbooks.particle.SparkParticleOptions;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.skillcasting.event.BuildCastContextEvent;
import io.redspace.skillcasting.event.SkillCastEvent;
import io.redspace.skillcasting.skill.AbstractSkill;
import io.redspace.skillcasting.summon.SummonHelper;
import io.redspace.skillcasting.cast.SkillcastingData;
import io.redspace.skillcasting.cast.CastEndReason;
import io.redspace.skillcasting.cast.CasterRef;
import io.redspace.skillcasting.cast.SkillcastingManager;
import io.redspace.skillcasting.registry.SkillcastingComponentTypes;
import io.redspace.skillcasting.registry.SkillcastingRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

@EventBusSubscriber
public class ServerEvents {

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        Entity entity = event.getEntity().getKillCredit();
        if (event.getSource().typeHolder().is(DamageTypes.VOLCANO) || (entity instanceof LivingEntity livingEntity1 && ItemRegistry.VOLCANO_COATING.get().isEquippedBy(livingEntity1) && event.getSource().is(Tags.DamageTypes.CAUSES_RAGE_GAIN))/* || (entity instanceof LivingEntity livingEntity && livingEntity.getMainHandItem().is(ItemRegistry.VOLCANO))*/) {
            float damage = entity instanceof LivingEntity living ? (float) living.getAttributeValue(Attributes.ATTACK_DAMAGE) : 20f;
            if (entity instanceof VolcanoExplosion volcano) {
                damage = volcano.getDamage();
            }
            VolcanoExplosion volcanoExplosion = new VolcanoExplosion(event.getEntity().level(), (LivingEntity) entity, damage, 4);
            volcanoExplosion.moveTo(event.getEntity().position().add(0, 1, 0));
            event.getEntity().level().addFreshEntity(volcanoExplosion);
            if (event.getSource().getDirectEntity() instanceof VolcanoExplosion volcanoExplosion1) {
                volcanoExplosion.setOwner(volcanoExplosion1.getOwner());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void soulsFeedWitherBeasts(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide || dead instanceof WitherBeastBones) {
            return;
        }
        dead.level().getEntitiesOfClass(WitherBeast.class, dead.getBoundingBox().inflate(WitherBeast.SOUL_RANGE), beast -> beast.distanceTo(dead) <= WitherBeast.SOUL_RANGE)
                .forEach(beast -> beast.takeSoul(dead));
    }

    @SubscribeEvent
    public static void stunned(LivingIncomingDamageEvent event) {
        DamageData.get(event.getEntity()).lastSource = event.getSource();
        DamageData.get(event.getEntity()).lastDamage = event.getAmount();

        if (event.getSource().getEntity() instanceof LivingEntity livingEntity && livingEntity.hasEffect(MobEffectRegistry.STUNNED)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void stunnedParticles(MobEffectEvent.Added event) {
        Holder<MobEffect> effect = event.getEffectInstance().getEffect();
        Level level = event.getEntity().level();
        LivingEntity entity = event.getEntity();
        if (effect == MobEffectRegistry.STUNNED && level.getServer() != null) {
            MagicManager.spawnParticles(level, ParticleTypes.CRIT, entity.getEyePosition().x, entity.getEyePosition().y + 1, entity.getEyePosition().z, 5, 1 * Utils.random.nextDouble(), Utils.random.nextDouble(), 1 * Utils.random.nextDouble(), 0.2, false);
            MagicManager.spawnParticles(level, ParticleTypes.CRIT, entity.getEyePosition().x, entity.getEyePosition().y + 1, entity.getEyePosition().z, 5, -1 * Utils.random.nextDouble(), Utils.random.nextDouble(), -1 * Utils.random.nextDouble(), 0.2, false);
            MagicManager.spawnParticles(level, ParticleTypes.CRIT, entity.getEyePosition().x, entity.getEyePosition().y + 1, entity.getEyePosition().z, 5, -1 * Utils.random.nextDouble(), Utils.random.nextDouble(), 1 * Utils.random.nextDouble(), 0.2, false);
            MagicManager.spawnParticles(level, ParticleTypes.CRIT, entity.getEyePosition().x, entity.getEyePosition().y + 1, entity.getEyePosition().z, 5, 1 * Utils.random.nextDouble(), Utils.random.nextDouble(), -1 * Utils.random.nextDouble(), 0.2, false);
            level.playSound(null, entity.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1, 1);
        }
    }

    /*@SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof LivingEntity entity && entity.getMainHandItem().is(ItemRegistry.MJOLNIR) && AbilityData.get(entity).mjolnirData.speed < 0) {
            if (event.getDistance() > 1.5) {
                if (entity.level().isClientSide) {
                    return;
                }
                Vector3f center = new Vector3f(1, 1f, 1f);
                float radius = 8;
                Vector3f edge = new Vector3f(.7f, 1f, 1f);
                double x = entity.getX();
                double y = entity.getY();
                double z = entity.getZ();
                var entities = entity.level().getEntities(entity, entity.getBoundingBox().inflate(radius, radius, radius), (target) -> !CQtils.isFriendlyFireBetween(target, entity) && Utils.hasLineOfSight(event.getEntity().level(), entity, target, true));
                MjolnirItem.slamDamage(entities, event.getEntity().level(), entity);
                MagicManager.spawnParticles(entity.level(), new BlastwaveParticleOptions(center, radius), x, y + .165f, z, 1, 0, 0, 0, 0, false);
                MagicManager.spawnParticles(entity.level(), new BlastwaveParticleOptions(center, radius), x, y + .135f, z, 1, 0, 0, 0, 0, false);
                MagicManager.spawnParticles(entity.level(), new BlastwaveParticleOptions(center, radius * 1.02f), x, y + .135f, z, 1, 0, 0, 0, 0, false);
                MagicManager.spawnParticles(entity.level(), new BlastwaveParticleOptions(center, radius * 0.98f), x, y + .135f, z, 1, 0, 0, 0, 0, false);

                MagicManager.spawnParticles(entity.level(), ParticleHelper.ELECTRICITY, x, y + 1f, z, 80, Utils.random.nextDouble(), Utils.random.nextDouble(), Utils.random.nextDouble(), Utils.random.nextDouble(), false);
                MagicManager.spawnParticles(entity.level(), ParticleHelper.ELECTRICITY, x, y + 1f, z, 80, Utils.random.nextDouble() * -1, Utils.random.nextDouble(), Utils.random.nextDouble(), Utils.random.nextDouble(), false);
                MagicManager.spawnParticles(entity.level(), ParticleHelper.ELECTRICITY, x, y + 1f, z, 80, Utils.random.nextDouble(), Utils.random.nextDouble(), Utils.random.nextDouble() * -1, Utils.random.nextDouble(), false);
                entity.level().playSound(entity, entity.blockPosition(), SoundRegistry.SHOCKWAVE_CAST.get(), SoundSource.MASTER, 0.5f, 1f);
                AbilityData.get(entity).mjolnirData.speed = 0;
                event.setCanceled(true);
            } else {
                AbilityData.get(entity).mjolnirData.speed = 0;
            }
        } else {
            AbilityData.get(event.getEntity()).mjolnirData.speed = 0;
        }
    }*/

    @SubscribeEvent
    public static void fireAspectBuff(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        Entity source = event.getSource().getEntity();

        if (source == null) {
            return;
        }

        Level level = target.level();
        Holder.Reference<Enchantment> fireAspectHolder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FIRE_ASPECT);
        if (source instanceof LivingEntity attacker) {
            ItemStack usedWeapon = CQtils.getAttackingWeaponItem(attacker, event.getSource());
            int fireAspectLevel = usedWeapon.getEnchantmentLevel(fireAspectHolder);

            if (fireAspectLevel > 0 && !level.isClientSide && AbilityData.get(attacker).fireAspectCooldownEnd < attacker.tickCount) {
                FireAspectEnchantEntity fire = new FireAspectEnchantEntity(level, usedWeapon);
                fire.setOwner(attacker);
                fire.setDuration(100);
                fire.setDamage(2 * fireAspectLevel);
                fire.setRadius(2 * fireAspectLevel);
                fire.setCircular();
                fire.moveTo(target.position());
                level.addFreshEntity(fire);
                AbilityData.get(attacker).fireAspectCooldownEnd = attacker.tickCount + (20 * 5);
            }
        }

    }

    @SubscribeEvent
    public static void frostAspect(LivingDeathEvent event) {
        var damageSource = event.getSource();
        LivingEntity entity = event.getEntity();
        Level level = entity.level();
        if (damageSource != null && damageSource.getEntity() instanceof LivingEntity attacker) {
            Holder.Reference<Enchantment> frostAspectHolder = attacker.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "frost_aspect")));
            ItemStack usedWeapon = CQtils.getAttackingWeaponItem(attacker, damageSource);
            int frostAspectLevel = usedWeapon.getEnchantmentLevel(frostAspectHolder);
            int damage = event.getSource().getDirectEntity() instanceof AbstractArrow arrow ? (int) arrow.getBaseDamage() : (int) DamageData.get(entity).lastDamage;

            if (frostAspectLevel > 0) {
                FrostAspectEnchantEntity iceClone = new FrostAspectEnchantEntity(level, entity, usedWeapon);
                iceClone.setOwner(attacker);
                iceClone.setShatterDamage(damage);
                iceClone.setDeathTimer(20 * 5);
                level.addFreshEntity(iceClone);
                entity.deathTime = 1000;
                iceClone.playSound(SoundRegistry.FROSTBITE_FREEZE.get(), 2, Utils.random.nextInt(9, 11) * .1f);
            }

        }
    }

    @SubscribeEvent
    public static void lightningAspect(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        Entity entityAttacker = event.getSource().getEntity();
        float rand = Utils.random.nextFloat();
        Level level = entity.level();
        if (entityAttacker instanceof LivingEntity attacker && !(event.getSource().getDirectEntity() instanceof ChainLightning)) {
            Holder.Reference<Enchantment> lightningAspectHolder = attacker.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "lightning_aspect")));
            ItemStack usedWeapon = CQtils.getAttackingWeaponItem(attacker, event.getSource());
            int lightningAspectLevel = usedWeapon.getEnchantmentLevel(lightningAspectHolder);
            if (rand <= 0.35 && lightningAspectLevel > 0) {
                float dmg = event.getAmount() * 0.5f;
                ChainLightningEnchantEntity chainLightning = new ChainLightningEnchantEntity(level, attacker, entity, usedWeapon);
                chainLightning.setDamage(dmg);
                chainLightning.maxConnections = 3 * lightningAspectLevel;
                chainLightning.range = 8;
                level.addFreshEntity(chainLightning);
            }
        }
    }

    @SubscribeEvent
    public static void poisonAspect(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        Entity entityAttacker = event.getSource().getEntity();
        if (entityAttacker instanceof LivingEntity attacker) {
            Holder.Reference<Enchantment> poisonAspectHolder = attacker.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "poison_aspect")));
            int poisonAspectLevel = CQtils.getAttackingWeaponItem(attacker, event.getSource()).getEnchantmentLevel(poisonAspectHolder);
            if (poisonAspectLevel > 0) {
                entity.addEffect(new MobEffectInstance(io.redspace.ironsspellbooks.registries.MobEffectRegistry.BLIGHT, 80 * poisonAspectLevel, poisonAspectLevel));
                entity.addEffect(new MobEffectInstance(MobEffects.POISON, 80 * poisonAspectLevel, poisonAspectLevel - 1));
            }
        }
    }

    @SubscribeEvent
    public static void windAspectBow(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        Entity entity = event.getSource().getEntity();
        if (entity instanceof LivingEntity attacker) {
            ItemStack usedWeapon = CQtils.getAttackingWeaponItem(attacker, event.getSource());
            Holder.Reference<Enchantment> windAspectHolder = attacker.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "wind_aspect")));
            int windAspectLevel = usedWeapon.getEnchantmentLevel(windAspectHolder);
            if (windAspectLevel > 0 && event.getSource().getDirectEntity() instanceof Projectile) {
                float kb = 1.1f + (0.1f * windAspectLevel);

                ExplosionDamageCalculator explosionDamageCalc = new SimpleExplosionDamageCalculator(
                        true, false, Optional.of(kb), BuiltInRegistries.BLOCK.getTag(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity())
                );

                Vec3 vec3 = target.position().add(0, 0.1, 0);
                target.level().explode(
                        null, //source
                        CQSpellRegistry.WIND_BURST_SPELL.get().getDamageSource(entity.level(), null, entity), //damage source
                        explosionDamageCalc, //dmg calc
                        vec3.x(), //location x, y, z
                        vec3.y(),
                        vec3.z(),
                        3.5f, //radius
                        false, // fire
                        Level.ExplosionInteraction.TRIGGER, //explosion interaction
                        ParticleTypes.GUST_EMITTER_SMALL, //small particle
                        ParticleTypes.GUST_EMITTER_LARGE, //big particle
                        SoundEvents.WIND_CHARGE_BURST //sound
                );
            }
        }
    }

    @SubscribeEvent
    public static void stealingEnchants(LivingDamageEvent.Post event) {
        Entity entity = event.getSource().getEntity();
        if (entity instanceof Player player) {
            ItemStack usedWeapon = CQtils.getAttackingWeaponItem(player, event.getSource());
            Holder.Reference<Enchantment> lifeStealHolder = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "life_steal")));
            Holder.Reference<Enchantment> manaStealHolder = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "mana_steal")));
            Holder.Reference<Enchantment> speedStealHolder = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "speed_steal")));
            int lifeStealLevel = usedWeapon.getEnchantmentLevel(lifeStealHolder);
            int manaStealLevel = usedWeapon.getEnchantmentLevel(manaStealHolder);
            int speedStealLevel = usedWeapon.getEnchantmentLevel(speedStealHolder);
            //life steal attribute
            if (player.getAttributeValue(AttributeRegistry.LIFE_STEAL) > 0 && (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK) || (event.getSource() instanceof SpellDamageSource spellDamageSource && spellDamageSource.spell() == CQSpellRegistry.RUPTURE_SPELL.get()))) { //must be melee, only GS has this attribute so this prevents offhanding with bow
                double damageRatio = event.getNewDamage() / event.getOriginalDamage();
                damageRatio = Math.min(1, damageRatio);
                float attackStrength = event.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK) ? player.getAttackStrengthScale(0.5F) : 1;
                float heal = (float) (player.getMaxHealth() * damageRatio * attackStrength * player.getAttributeValue(AttributeRegistry.LIFE_STEAL));
                player.heal(heal);
            }
            //separate from attribute to fix offhand stacking issues
            if (lifeStealLevel > 0) {
                player.addEffect(new MobEffectInstance(MobEffectRegistry.LIFE_STEAL, 50 * lifeStealLevel, 0, false, false, true));
            }
            //mana steal
            if (manaStealLevel > 0 && player instanceof ServerPlayer serverPlayer) {
                MagicData.get(serverPlayer).addMana(5 * manaStealLevel, ManaChangeSource.OTHER);
                SyncManaPacket.syncFor(serverPlayer);
            }
            //speed steal
            if (speedStealLevel > 0) {
                player.addEffect(new MobEffectInstance(MobEffectRegistry.SPEED_STEAL, 40 + (20 * (speedStealLevel - 1)), speedStealLevel - 1, false, false, true));
                if (event.getEntity() instanceof LivingEntity living) {
                    living.addEffect(new MobEffectInstance(MobEffectRegistry.SPEED_STOLEN, 40 + (20 * (speedStealLevel - 1)), speedStealLevel - 1, false, false, true));
                }
            }

        }
    }

    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent event) {
        LivingEntity target = event.getEntity();
        LivingEntity attacker = target.getLastAttacker();

        if (attacker == null || DamageData.get(target).knockedBackByCurse) {
            return;
        }

        Holder.Reference<Enchantment> knockbackCurseHolder = attacker.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "knockback_curse")));
        int knockbackCurseLevel = attacker.getMainHandItem().getEnchantmentLevel(knockbackCurseHolder);

        if (knockbackCurseLevel > 0) {
            DamageData.get(attacker).knockedBackByCurse = true;
            attacker.knockback(event.getStrength(), -1 * event.getRatioX(), -1 * event.getRatioZ());
            DamageData.get(attacker).knockedBackByCurse = false;
            attacker.hurtMarked = true;
            event.setCanceled(true);
        }

    }

    @SubscribeEvent
    public static void reallyHeavinessCurse(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        Holder.Reference<Enchantment> reallyHeavinessCurseHolder = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "really_heaviness_curse")));
        int reallyHeavinessCurseLevel = player.getItemBySlot(EquipmentSlot.CHEST).getEnchantmentLevel(reallyHeavinessCurseHolder);

        if (reallyHeavinessCurseLevel > 0) {
            player.setForcedPose(Pose.SWIMMING);
        } else if (player.getForcedPose() == Pose.SWIMMING) {
            player.setForcedPose(null);
        } //FIXME might mess w other setforcedpose implementations


    }

    @SubscribeEvent
    public static void leakyXP(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();

        Holder.Reference<Enchantment> xpCurseHolder = entity.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "leaky_xp_curse")));
        int headCurseLevel = entity.getItemBySlot(EquipmentSlot.HEAD).getEnchantmentLevel(xpCurseHolder);
        int chestCurseLevel = entity.getItemBySlot(EquipmentSlot.CHEST).getEnchantmentLevel(xpCurseHolder);
        int legCurseLevel = entity.getItemBySlot(EquipmentSlot.LEGS).getEnchantmentLevel(xpCurseHolder);
        int feetCurseLevel = entity.getItemBySlot(EquipmentSlot.FEET).getEnchantmentLevel(xpCurseHolder);
        int totalCurseLevel = headCurseLevel + chestCurseLevel + legCurseLevel + feetCurseLevel;

        if (totalCurseLevel > 0 && entity instanceof Player player) {
            Vec3 offset = entity.getForward().multiply(3, 0, 3).scale(player.getScale()).yRot(180 * Mth.DEG_TO_RAD);
            Vec3 spawn = Utils.moveToRelativeGroundLevel(player.level(), Utils.raycastForBlock(player.level(), player.getEyePosition(), player.position().add(offset), ClipContext.Fluid.NONE).getLocation(), 4);


            ExperienceOrb experienceOrb = new ExperienceOrb(player.level(), spawn.x, spawn.add(0, 0.1, 0).y, spawn.z, 10 * totalCurseLevel);
            player.giveExperiencePoints(-10 * totalCurseLevel);
            player.level().addFreshEntity(experienceOrb);
        }

    }

    @SubscribeEvent
    public static void sneezingCurse(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();

        Holder.Reference<Enchantment> sneezingCurseHolder = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "sneezing_curse")));
        int curseLevel = player.getItemBySlot(EquipmentSlot.HEAD).getEnchantmentLevel(sneezingCurseHolder);

        if (curseLevel > 0 && Utils.random.nextIntBetweenInclusive(1, 6000) == 999) {
            int multX = Utils.random.nextBoolean() ? 1 : -1;
            int multZ = Utils.random.nextBoolean() ? 1 : -1;
            if (!player.level().isClientSide) {
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), com.example.cqsarmory.registry.SoundRegistry.SNEEZE_SOUND, SoundSource.PLAYERS, 2f, 1f);
                player.push(multX * Utils.random.nextFloat(), 1, multZ * Utils.random.nextFloat());
                player.hurtMarked = true;
            }
        }

    }

    @SubscribeEvent
    public static void riposte(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        DamageSource damage = event.getSource();
        SkillcastingData magicData = SkillcastingData.get(entity);
        var damageSource = CQSpellRegistry.RIPOSTE_SPELL.get().getDamageSource(entity.level(), null, entity);

        if (magicData.isCasting() && Objects.equals(magicData.getActiveSkill(), CQSpellRegistry.RIPOSTE_SPELL.get())) {
            if (damage.getDirectEntity() instanceof LivingEntity livingEntity) {
                int spellLevel = magicData.getActiveCast().context().getSkillLevel();
                livingEntity.addEffect(new MobEffectInstance(MobEffectRegistry.STUNNED, 40 * spellLevel, 100, false, false, true));
                livingEntity.hurt(damageSource, (float) entity.getAttribute(Attributes.ATTACK_DAMAGE).getValue() * 4);
            } else if (damage.getEntity() instanceof Projectile projectile) {
                projectile.setDeltaMovement(entity.getForward().scale(10));
            }
            if (entity instanceof ServerPlayer serverPlayer) {
                SkillcastingManager.cancelCast(CasterRef.entity(serverPlayer), CastEndReason.COMPLETED);
            }
            entity.level().playSound(null, entity.blockPosition(), com.example.cqsarmory.registry.SoundRegistry.RIPOSTE_HIT_SOUND.get(), SoundSource.PLAYERS, 1, 1);
            event.setCanceled(true);
        }

    }

    @SubscribeEvent
    public static void checkDodge(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();

        if (Utils.random.nextDouble() <= entity.getAttributeValue(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(AttributeRegistry.DODGE_CHANCE.get()))) {
            /*MagicManager.spawnParticles(entity.level(), ParticleTypes.POOF, entity.getX(), entity.getY() + 1, entity.getZ(), 15, 1 * Utils.random.nextDouble(), 1, 1 * Utils.random.nextDouble(), Utils.random.nextDouble(), false);
            MagicManager.spawnParticles(entity.level(), ParticleTypes.POOF, entity.getX(), entity.getY() + 1, entity.getZ(), 15, -1 * Utils.random.nextDouble(), 1, -1 * Utils.random.nextDouble(), Utils.random.nextDouble(), false);
            MagicManager.spawnParticles(entity.level(), ParticleTypes.POOF, entity.getX(), entity.getY() + 1, entity.getZ(), 15, -1 * Utils.random.nextDouble(), 1, 1 * Utils.random.nextDouble(), Utils.random.nextDouble(), false);
            MagicManager.spawnParticles(entity.level(), ParticleTypes.POOF, entity.getX(), entity.getY() + 1, entity.getZ(), 15, 1 * Utils.random.nextDouble(), 1, -1 * Utils.random.nextDouble(), Utils.random.nextDouble(), false);
            */

            Vec3 pos = entity.position().add(0, entity.getBbHeight() / 2, 0);
            MagicManager.spawnParticles(entity.level(), ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 70, entity.getBbWidth() / 4, entity.getBbHeight() / 5, entity.getBbWidth() / 4, .035, false);

            entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), com.example.cqsarmory.registry.SoundRegistry.DODGE_SOUND, SoundSource.PLAYERS, 1, 1.5f);

            entity.removeEffect(MobEffectRegistry.DODGE);

            event.setCanceled(true);
        }

    }

    @SubscribeEvent
    public static void stopUsingShield(LivingEntityUseItemEvent.Stop event) {
        if (ServerConfigs.DISABLE_SHIELD_CHANGES.get()) return;

        LivingEntity livingEntity = event.getEntity();
        if (livingEntity.level().isClientSide) return;

        Item item = livingEntity.getUseItem().getItem();

        if (item instanceof ShieldItem && livingEntity instanceof Player player) {
            if (AbilityData.get(player).currentShieldDamage > 0 && !AbilityData.get(player).cancelNextShieldDropCooldown)
                CQtils.disableShield(player, 20, false);
            setShieldDamage(player, 0);
            AbilityData.get(player).cancelNextShieldDropCooldown = false;
        }

    }

    @SubscribeEvent
    public static void shieldBlock(LivingShieldBlockEvent event) {
        if (ServerConfigs.DISABLE_SHIELD_CHANGES.get()) return;

        LivingEntity livingEntity = event.getEntity();
        float damage = event.getBlockedDamage();
        if (event.getOriginalBlock()) {
            Item item = livingEntity.getUseItem().getItem();
            boolean isPerfect = item.getUseDuration(livingEntity.getUseItem(), livingEntity) - livingEntity.getUseItemRemainingTicks() <= 5;
            if (isPerfect) {
                livingEntity.level().playSound(null, livingEntity.blockPosition(), com.example.cqsarmory.registry.SoundRegistry.PERFECT_BLOCK_SOUND.get(), SoundSource.PLAYERS, 2f, 1);
                Vec3 forward = livingEntity.getForward();
                MagicManager.spawnParticles(livingEntity.level(), new SparkParticleOptions(1, 0.8f, 0.4f), livingEntity.getX(), livingEntity.getY() + 1, livingEntity.getZ(), 10, Utils.random.nextFloat(), Utils.random.nextFloat(), Utils.random.nextFloat(), 0.1f, false);
            }
            if (item instanceof ShieldItem shield && livingEntity instanceof Player player) {
                float shieldDamage = AbilityData.get(player).currentShieldDamage + damage;
                if (shieldDamage >= player.getAttributeValue(AttributeRegistry.BLOCK_STRENGTH)) {
                    CQtils.disableShield(player, 100, true);
                    shieldDamage = 0;
                }
                setShieldDamage(player, shieldDamage);
            }
            if (livingEntity instanceof Player player) {
                for (ItemStack stack : CQtils.getPlayerCurioStacks(player, "coating")) {
                    if (stack.getItem() instanceof OnBlockCoating coating) {
                        coating.doOnBlockEffect(player, event.getDamageSource().getDirectEntity(), event.getDamageSource().getEntity(), event.getBlockedDamage(), item.getUseDuration(livingEntity.getUseItem(), player) - player.getUseItemRemainingTicks(), isPerfect);
                    }
                }
            }
        }

    }

    private static void setShieldDamage(Player player, float shieldDamage) {
        AbilityData.get(player).currentShieldDamage = shieldDamage;
        PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncShieldDamagePacket(shieldDamage));
    }

    // The client loses its AbilityData when the player changes dimension.
    @SubscribeEvent
    public static void resendAbilityData(PlayerEvent.PlayerChangedDimensionEvent event) {
        ServerPlayer player = (ServerPlayer) event.getEntity();
        AbilityData data = AbilityData.get(player);
        setShieldDamage(player, data.currentShieldDamage);
        PacketDistributor.sendToPlayer(player,
                new SyncRagePacket((int) data.getRage()),
                new SyncMomentumPacket((int) data.getMomentum()),
                new SyncManaSpentPacket((int) data.manaSpentSinceLastAOE),
                new SyncQuiverArrowsPacket(data.quiverArrowCount),
                new SyncElementalistStacksPacket(data.elementalistStacks.fireStacks, data.elementalistStacks.iceStacks, data.elementalistStacks.lightningStacks),
                new SyncSummonersStacksPacket(data.summonersStacks.summonsAlive));
    }

    @SubscribeEvent
    public static void shieldEffects(LivingShieldBlockEvent event) {
        boolean blocked = event.getOriginalBlock();
        LivingEntity defender = event.getEntity();
        Entity attacker = event.getDamageSource().getEntity();
        ItemStack item = defender.getUseItem();
        DamageSource damageSource = defender.level().damageSources().mobAttack(defender);


        //thornbark
        if (attacker != null && item.is(ItemRegistry.THORNBARK) && Utils.random.nextFloat() <= 0.35 && blocked) {
            float damage = Utils.random.nextIntBetweenInclusive(4, 8);
            attacker.hurt(damageSource, damage);
        }

    }

    @SubscribeEvent
    public static void rageOnHit(LivingDamageEvent.Pre event) {
        if (ServerConfigs.DISABLE_RAGE.get()) return;

        Entity directEntity = event.getSource().getDirectEntity();
        Entity sourceEntity = event.getSource().getEntity();
        DamageSource dmgSource = event.getSource();

        if (sourceEntity instanceof Player player && (dmgSource.is(Tags.DamageTypes.CAUSES_RAGE_GAIN) || dmgSource.getDirectEntity() instanceof SummonedWeaponEntity)) {
            boolean swordQuiverAbility = dmgSource.getDirectEntity() instanceof ThrownItemProjectile thrownItem && thrownItem.getShotFromAbility();
            int abilityGainMultiplier = dmgSource.is(DamageTypes.MELEE_SKILL) || swordQuiverAbility ? 2 : 1;
            if (AbilityData.get(player).getRage() > 0) {
                event.setNewDamage(event.getNewDamage() + (event.getNewDamage() * (float) player.getAttribute(AttributeRegistry.RAGE_DAMAGE).getValue() * AbilityData.get(player).getRage()));
            }

            float newRageTest = (AbilityData.get(player).getRage() + ((float) player.getAttribute(AttributeRegistry.RAGE_ON_HIT).getValue() * abilityGainMultiplier));
            float newRage = newRageTest < player.getAttribute(AttributeRegistry.MAX_RAGE).getValue() ? newRageTest : (float) player.getAttribute(AttributeRegistry.MAX_RAGE).getValue();
            //perfect technique
            if (player.hasEffect(MobEffectRegistry.PERFECT_TECHNIQUE)) {
                newRageTest = (AbilityData.get(player).getRage() - 1);
                newRage = newRageTest > 0 ? newRageTest : 0;
                if (newRage == 0) player.removeEffect(MobEffectRegistry.PERFECT_TECHNIQUE);
            }
            AbilityData.get(player).setRage(newRage);
            PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncRagePacket((int) newRage));

            //remove momentum on rage gain
            /*AbilityData.get(player).setMomentum(0);
            PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncMomentumPacket((int) 0));*/

            AbilityData.get(player).combatEndRage = player.tickCount + CQtils.CLASS_ABILITIES_DECAY_TIME;

        }

    }

    @SubscribeEvent
    public static void outOfCombatRageLoss(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }

        if ((!AbilityData.inCombatRage(player) || player.hasEffect(MobEffectRegistry.BERSERK)) && player.level().getGameTime() % 20 == 0) {
            float newRageTest = ((float) (AbilityData.get(player).getRage() - player.getAttribute(AttributeRegistry.MAX_RAGE).getValue() * 0.1));
            float newRage = newRageTest > player.getAttribute(AttributeRegistry.MIN_RAGE).getValue() ? newRageTest : (float) Math.min(player.getAttribute(AttributeRegistry.MIN_RAGE).getValue(), player.getAttribute(AttributeRegistry.MAX_RAGE).getValue());
            AbilityData.get(player).setRage(newRage);
            PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncRagePacket((int) newRage));
        }

        /*if (player.hasEffect(MobEffectRegistry.BERSERK) && player.level().getGameTime() % 20 == 0) {
            float newRageTest = ((float) (AbilityData.get(player).getRage() - player.getAttribute(AttributeRegistry.MAX_RAGE).getValue() * 0.1));
            float newRage = newRageTest > player.getAttribute(AttributeRegistry.MIN_RAGE).getValue() ? newRageTest : (float) player.getAttribute(AttributeRegistry.MIN_RAGE).getValue();
            AbilityData.get(player).setRage(newRage);
            PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncRagePacket((int) newRage));
        }*/
    }

    @SubscribeEvent
    public static void speedPerRage(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        var rage = AbilityData.get(player).getRage();
        float speed = (rage * (float) player.getAttribute(AttributeRegistry.RAGE_SPEED).getValue());

        ResourceLocation rageSpeedModifier = ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "rage_speed_modifier");
        AttributeModifier speedModifierRage = new AttributeModifier(rageSpeedModifier, speed, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        AttributeInstance attributeinstance = player.getAttribute(Attributes.MOVEMENT_SPEED);
        attributeinstance.removeModifier(speedModifierRage.id());

        if (rage > 0) {
            attributeinstance.addTransientModifier(speedModifierRage);
        }
    }

    @SubscribeEvent
    public static void momentumSpeed(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide) {
            var speedStacks = AbilityData.get(player).momentumOrbEffects.speedStacks;
            //capped at +100% speed, TBD, fix in momentumspeedoverlay if changed FIXME
            float speed = (float) Math.min(speedStacks * 0.1, 1);

            ResourceLocation orbSpeedModifier = ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "orb_speed_modifier");
            AttributeModifier speedModifierOrb = new AttributeModifier(orbSpeedModifier, speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            AttributeInstance attributeinstance = player.getAttribute(Attributes.MOVEMENT_SPEED);
            attributeinstance.removeModifier(speedModifierOrb.id());

            if (speedStacks > 0) {
                attributeinstance.addTransientModifier(speedModifierOrb);
            }
            if (AbilityData.get(player).momentumOrbEffects.speedEnd < player.tickCount && player.level().getGameTime() % 20 == 0) {
                int newSpeedStacks = Math.max(AbilityData.get(player).momentumOrbEffects.speedStacks - 1, 0);
                AbilityData.get(player).momentumOrbEffects.speedStacks = newSpeedStacks;
                PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncMomentumSpeedPacket(newSpeedStacks));
            }
        }

    }

    @SubscribeEvent
    public static void momentumOrbArrowDamage(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide) {
            var dmgStacks = AbilityData.get(player).momentumOrbEffects.arrowDamageStacks;
            //capped at +100% dmg, TBD, fix in momentumdamageoverlay if changed FIXME
            float dmg = (float) Math.min(dmgStacks * 0.1, 1);

            ResourceLocation orbDmgModifier = ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "orb_dmg_modifier");
            AttributeModifier dmgModifierOrb = new AttributeModifier(orbDmgModifier, dmg, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            AttributeInstance attributeinstance = player.getAttribute(BowAttributes.ARROW_DAMAGE);
            attributeinstance.removeModifier(dmgModifierOrb.id());

            if (dmgStacks > 0) {
                attributeinstance.addTransientModifier(dmgModifierOrb);
            }
            if (AbilityData.get(player).momentumOrbEffects.arrowDamageEnd < player.tickCount && player.level().getGameTime() % 20 == 0) {
                int newDamageStacks = Math.max(AbilityData.get(player).momentumOrbEffects.arrowDamageStacks - 1, 0);
                AbilityData.get(player).momentumOrbEffects.arrowDamageStacks = newDamageStacks;
                PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncMomentumDamagePacket(newDamageStacks));
            }
        }

    }

    @SubscribeEvent
    public static void resetMomentumMovements(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player.onGround()) {
            DoubleJumpData.get(player).jumps = (int) player.getAttributeValue(AttributeRegistry.MOMENTUM_JUMPS);
            DoubleJumpData.get(player).dashes = (int) player.getAttributeValue(AttributeRegistry.MOMENTUM_DASHES);
        }
    }

    @SubscribeEvent
    public static void resetMomentumMovementOnHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        Entity entity = event.getSource().getEntity();
        Entity directEntity = event.getSource().getDirectEntity();
        if (entity instanceof Player player
                && ItemRegistry.SURF_SHOT.get().isEquippedBy(player)
                && !player.onGround()
                && directEntity instanceof AbstractArrow
                && !(directEntity instanceof ScytheProjectile)
                && !event.getSource().is(Tags.DamageTypes.CAUSES_RAGE_GAIN)) {
            DoubleJumpData.get(player).jumps = (int) player.getAttributeValue(AttributeRegistry.MOMENTUM_JUMPS);
            DoubleJumpData.get(player).dashes = (int) player.getAttributeValue(AttributeRegistry.MOMENTUM_DASHES);
        }
    }

    @SubscribeEvent
    public static void momentumOnHit(LivingDamageEvent.Pre event) {
        if (ServerConfigs.DISABLE_MOMENTUM.get()) return;
        int MAX_ORBS = 5; //caps maximum orbs per play to 5. with so many ways to get momentum, many orbs is VERY laggy

        Entity directEntity = event.getSource().getDirectEntity();
        Entity sourceEntity = event.getSource().getEntity();
        DamageSource dmgSource = event.getSource();
        Entity target = event.getEntity();

        if (directEntity != null &&
                ((directEntity instanceof AbstractArrow && !dmgSource.typeHolder().is(net.neoforged.neoforge.common.Tags.DamageTypes.IS_MAGIC)) || directEntity.getType().is(Tags.EntityTypes.MAGIC_ARROWS))
                && !(directEntity instanceof ScytheProjectile)
                && sourceEntity instanceof Player player
                && (!dmgSource.is(Tags.DamageTypes.CAUSES_RAGE_GAIN) || directEntity instanceof ThrownItemProjectile)) {

            if (AbilityData.get(player).getMomentum() == player.getAttribute(AttributeRegistry.MAX_MOMENTUM).getValue() && player.getAttributeValue(AttributeRegistry.MOMENTUM_ORBS_SPAWNED) > 0 && false) {//disabling momentum orb spawning D:
                if (AbilityData.get(player).momentumOrbsOwned >= MAX_ORBS) return;
                AbilityData.get(player).setMomentum((float) player.getAttribute(AttributeRegistry.MIN_MOMENTUM).getValue());
                PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncMomentumPacket((int) player.getAttribute(AttributeRegistry.MIN_MOMENTUM).getValue()));

                Level level = player.level();
                int startX = Utils.random.nextBoolean() ? 1 : -1;
                int startZ = Utils.random.nextBoolean() ? 1 : -1;
                Vec3 startingPos = target == null ? player.getEyePosition().add(0, 1, 0) : target.getEyePosition().add(startX * Utils.random.nextFloat(), 2, startZ * Utils.random.nextFloat());


                /*int orbsSpawned = (int) player.getAttribute(AttributeRegistry.MOMENTUM_ORBS_SPAWNED).getValue();
                for (int i = 0; i < orbsSpawned; i++) {
                    if (AbilityData.get(player).momentumOrbsOwned >= MAX_ORBS) break;
                    MomentumOrb orb = CQtils.getRandomOrbType(level, player);
                    *//*if (ItemRegistry.BLASTER.get().isEquippedBy(player)) {
                        orb = new ExplosiveMomentumOrb(EntityRegistry.EXPLOSIVE_MOMENTUM_ORB.get(), level, player);
                    }*//*
                    CQtils.findOrbLoc(startingPos, orb, level);
                    level.addFreshEntity(orb);
                    if (!level.isClientSide) AbilityData.get(player).momentumOrbsOwned++;
                }*/

            } else {

                CQtils.addMomentum(player);

                //int abilityGainMultiplier = directEntity instanceof AbilityArrow abilityArrow && abilityArrow.getShotFromAbility() ? 2 : 1; //TOO MUCH MOMENTUM
                /*float newMomentumTest = (AbilityData.get(player).getMomentum() + (float) player.getAttribute(AttributeRegistry.MOMENTUM_ON_HIT).getValue()*//* * abilityGainMultiplier*//*);
                float newMomentum = newMomentumTest < player.getAttribute(AttributeRegistry.MAX_MOMENTUM).getValue() ? newMomentumTest : (float) player.getAttribute(AttributeRegistry.MAX_MOMENTUM).getValue();
                AbilityData.get(player).setMomentum(newMomentum);
                PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncMomentumPacket((int) newMomentum));*/

                //remove rage on momentum gain
            /*AbilityData.get(player).setRage(0);
            PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncRagePacket((int) 0));*/


                //AbilityData.get(player).combatEndMomentum = player.tickCount + CQtils.CLASS_ABILITIES_DECAY_TIME;
            }

        }

    }

    @SubscribeEvent
    public static void outOfCombatMomentumLoss(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }

        if (!AbilityData.inCombatMomentum(player) && player.level().getGameTime() % 20 == 0) {
            float newMomentumTest = ((float) (AbilityData.get(player).getMomentum() - player.getAttribute(AttributeRegistry.MAX_MOMENTUM).getValue() * 0.1));
            float newMomentum = newMomentumTest > player.getAttribute(AttributeRegistry.MIN_MOMENTUM).getValue() ? newMomentumTest : (float) player.getAttribute(AttributeRegistry.MIN_MOMENTUM).getValue();
            AbilityData.get(player).setMomentum(newMomentum);
            PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncMomentumPacket((int) newMomentum));

        }
    }

    @SubscribeEvent
    public static void shootMomentumOrb(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult entityHitResult) {
            Entity entity = entityHitResult.getEntity();
            if (entity instanceof MomentumOrb momentumOrb && !CQtils.isFriendlyFireBetween(momentumOrb.getCreator(), event.getProjectile().getOwner()) && momentumOrb.getCreator() != event.getProjectile().getOwner()) {
                event.setCanceled(true);
            }
        }
    }

    /*@SubscribeEvent
    public static void mageAOE(PlayerTickEvent.Pre event) {
        if (ServerConfigs.DISABLE_MAGE_AOE.get()) return;

        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        float defaultMinManaSpent = ItemRegistry.MANASAVER.get().isEquippedBy(player) ? 250 : 500;
        int seconds = ItemRegistry.CHRONOWARP_RUNE.get().isEquippedBy(player) ? 16 : 8;

        *//*if (AbilityData.get(player).manaSpentSinceLastAOE >= defaultMinManaSpent) {
            int aoes = 0;
            if (ItemRegistry.HELLFIRE_SIGIL.get().isEquippedBy(player)) {
                aoes++;
                player.addEffect(new MobEffectInstance(MobEffectRegistry.HELLFIRE_MAGE_AOE, (20 * seconds), 0, false, false, false));
            }
            if (ItemRegistry.SHOCKWAVE.get().isEquippedBy(player)) {
                aoes++;
                player.addEffect(new MobEffectInstance(MobEffectRegistry.SHOCKWAVE_MAGE_AOE, 5, 0, false, false, false));
            }
            if (ItemRegistry.BLIZZARD.get().isEquippedBy(player)) {
                aoes++;
                player.addEffect(new MobEffectInstance(MobEffectRegistry.BLIZZARD_MAGE_AOE, (20 * seconds), 0, false, false, false));
            }
            if (ItemRegistry.HOLY_BLESSING.get().isEquippedBy(player)) {
                aoes++;
                player.addEffect(new MobEffectInstance(MobEffectRegistry.HEALING_MAGE_AOE, (20 * seconds), 0, false, false, false));
            }
            if (aoes == 0){
                player.addEffect(new MobEffectInstance(MobEffectRegistry.GENERIC_MAGE_AOE, (20 * seconds), 0, false, false, false));
            }
            AbilityData.get(player).manaSpentSinceLastAOE = 0;
            PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncManaSpentPacket(0));
        }*//*

    }*/

    @SubscribeEvent
    public static void overchargeBrand(BuildCastContextEvent.Post event) {
        int manaSpent = event.context().getOrDefault(SpellcastingComponentTypes.MANA_COST, 0);

        if (manaSpent != 0 && event.context().entityOwner() instanceof LivingEntity living && ItemRegistry.OVERCHARGED.get().isEquippedBy(living)) {
            int newManaCost = (int) (manaSpent * 1.5);
            event.context().set(SpellcastingComponentTypes.MANA_COST, newManaCost);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void recordCastSource(SkillCastEvent.PreCast event) {
        event.getCastContext().getSkillcastingData().setLastCastSource(event.getCastContext().getCastSource());
    }

    @SubscribeEvent
    public static void trackManaSpent(SkillCastEvent.PostCast event) {
        if (ServerConfigs.DISABLE_MAGE_AOE.get()) return;

        if (event.getCastContext().entityOwner() instanceof LivingEntity living) {
            if (living.level().isClientSide) return;
            float defaultMinManaSpent = CQtils.getDefaultManaSpent(living);
            float manaSpent = event.getCastContext().getOrDefault(SpellcastingComponentTypes.MANA_COST, 0);
            boolean hasAOE = false;

            for (MobEffectInstance instance : living.getActiveEffects()) {
                if (instance.getEffect().is(Tags.MobEffects.MAGE_AOES)) {
                    hasAOE = true;
                    break;
                }
            }

            if (manaSpent > 0 && !hasAOE) {
                float newManaSpent = AbilityData.get(living).manaSpentSinceLastAOE + manaSpent;
                newManaSpent = Math.min(newManaSpent, defaultMinManaSpent);
                AbilityData.get(living).manaSpentSinceLastAOE = newManaSpent;
                AbilityData.get(living).startMageAOEDecay = living.tickCount + CQtils.CLASS_ABILITIES_DECAY_TIME;
                if (living instanceof ServerPlayer serverPlayer) {
                    PacketDistributor.sendToPlayer(serverPlayer, new SyncManaSpentPacket((int) newManaSpent));
                }
            }
        }
    }

    @SubscribeEvent
    public static void manaSpentDecay(PlayerTickEvent.Pre event) {
        if (ServerConfigs.DISABLE_MAGE_AOE.get()) return;

        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }

        float manaNeeded = ItemRegistry.MANASAVER.get().isEquippedBy(player) ? 250 : 500;
        if (AbilityData.get(player).startMageAOEDecay < player.tickCount && player.level().getGameTime() % 20 == 0) {
            float newManaSpent = Math.max(AbilityData.get(player).manaSpentSinceLastAOE - (manaNeeded / 10), 0);
            AbilityData.get(player).manaSpentSinceLastAOE = newManaSpent;
            PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncManaSpentPacket((int) newManaSpent));
        }
    }

    @SubscribeEvent
    public static void damageReduction(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player && ItemRegistry.WARDSTONE.get().isEquippedBy(player) && AbilityData.get(player).getRage() >= player.getAttribute(AttributeRegistry.MAX_RAGE).getValue()) {
            event.setAmount(event.getAmount() * 0.75f);
        }
        if (CQtils.hasNoInvulnerabilityTicks(event.getSource())) {
            event.setInvulnerabilityTicks(0);
        }
        LivingEntity markedBy = DamageData.get(event.getEntity()).markedBy;
        if (markedBy != null && markedBy == event.getSource().getEntity() && event.getSource().getDirectEntity() instanceof AbstractArrow) {
            event.setAmount(event.getAmount() * 2);
            DamageData.get(event.getEntity()).markedBy = null;
        }
        if (DodgeData.get(event.getEntity()).invulnerableTimeEnd > event.getEntity().level().getGameTime()) {
            event.setCanceled(true);
        }
        if (event.getEntity().hasEffect(MobEffectRegistry.SPIN) || event.getEntity().hasEffect(MobEffectRegistry.BRUISER)) {
            event.setAmount(event.getAmount() * 0.75f);
        }
    }

    @SubscribeEvent
    public static void arrowPierce(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof AbstractArrow arrow && arrow.getOwner() != null && arrow.getOwner() instanceof LivingEntity living) {
            arrow.setPierceLevel((byte) (arrow.getPierceLevel() + living.getAttributeValue(AttributeRegistry.ARROW_PIERCING)));
            if (AbilityData.get(living).focusArrowDamage > 1) {
                arrow.setBaseDamage(arrow.getBaseDamage() * AbilityData.get(living).focusArrowDamage);
                AbilityData.get(living).focusArrowDamage = 1;
            }
        }
    }

    @SubscribeEvent
    public static void quiverArrows(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        int capacity = (int) player.getAttribute(AttributeRegistry.QUIVER_CAPACITY).getValue();
        if (player.level().isClientSide) return;
        if (AbilityData.get(player).quiverArrowCount < capacity && player.level().getGameTime() % 40 == 0 && !CQtils.getPlayerCurioStack(player, "quiver").isEmpty()) {
            int newArrowCount = AbilityData.get(player).quiverArrowCount + 1;
            AbilityData.get(player).quiverArrowCount = newArrowCount;
            PacketDistributor.sendToPlayer((ServerPlayer) player, new SyncQuiverArrowsPacket(newArrowCount));
        }
    }

    /*@SubscribeEvent
    public static void brandEffects(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();

        if (ItemRegistry.VEIL_BRAND.get().isEquippedBy(player)) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false, false));
            player.addEffect(new MobEffectInstance(io.redspace.ironsspellbooks.registries.MobEffectRegistry.PLANAR_SIGHT, 40, 0, false, false, false));
        }

        if (ItemRegistry.ARCANE_BRAND.get().isEquippedBy(player) && player instanceof ServerPlayer serverPlayer) {
            var RING = ((ArcaneBrand) ItemRegistry.ARCANE_BRAND.get());
            if ((MagicData.get(player).getMana() <= player.getAttributeValue(io.redspace.ironsspellbooks.registries.AttributeRegistry.MAX_MANA) * 0.1) && RING.tryProcCooldown(serverPlayer)) {
                MagicData.get(serverPlayer).setMana((float) serverPlayer.getAttributeValue(io.redspace.ironsspellbooks.registries.AttributeRegistry.MAX_MANA));
                SyncManaPacket.syncFor(serverPlayer);
            }
        }

    }*/

    /*@SubscribeEvent
    public static void unendingAuraBrand(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        Entity entity = event.getSource().getEntity();
        if (entity instanceof Player player && ItemRegistry.UNENDING_AURA.get().isEquippedBy(player)) {
            DamageSource source = event.getSource();
            if (source.is(Tags.DamageTypes.MAGE_AOE) && !(source.getDirectEntity() instanceof DelayedGenericMageAOE)) {
                if (!player.level().isClientSide) {
                    DelayedGenericMageAOE aoe = new DelayedGenericMageAOE(player.level(), player, target.position());
                    player.level().addFreshEntity(aoe);
                }

                //was gonna extend aoe duration on hit, but too similar to chronowarp rune
                *//*if (source.is(DamageTypes.MAGE_AOE)) {
                    MobEffectInstance effect = player.getEffect(MobEffectRegistry.GENERIC_MAGE_AOE);
                    if (effect != null) {
                        player.addEffect(new MobEffectInstance(effect.getEffect(), effect.getDuration() + 10, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
                    }
                }
                if (source.is(DamageTypes.HELLFIRE_MAGE_AOE)) {
                    MobEffectInstance effect = player.getEffect(MobEffectRegistry.HELLFIRE_MAGE_AOE);
                    if (effect != null) {
                        player.addEffect(new MobEffectInstance(effect.getEffect(), effect.getDuration() + 10, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
                    }
                }*//*
            }

        }
    }*/

    /*@SubscribeEvent
    public static void infinityBrandCD(SpellCooldownAddedEvent.Pre event) {
        Player player = event.getEntity();
        if (player.hasEffect(MobEffectRegistry.INFINITE_MAGIC) && event.getSpell() != CQSpellRegistry.INFINITE_MAGIC_SPELL.get()) {
            event.setEffectiveCooldown(0);
        }
    }*/ // removed for being too broken

    @SubscribeEvent
    public static void infinityBrandMana(BuildCastContextEvent.Post event) {
        Entity entity = event.context().entityOwner();
        if (entity instanceof LivingEntity living && living.hasEffect(MobEffectRegistry.INFINITE_MAGIC)) {
            event.context().set(SpellcastingComponentTypes.IGNORE_MANA, Unit.INSTANCE);
        }
        AbstractSkill castSkill = event.context().skill().value();
        if (castSkill == SpellRegistry.POISON_ARROW_SPELL.get() || castSkill == SpellRegistry.FIRE_ARROW_SPELL.get() || castSkill == SpellRegistry.MAGIC_ARROW_SPELL.get()) {
            event.context().set(SkillcastingComponentTypes.CAST_TIME, CQtils.getEffectiveBowCastTime(event.context()));
        }
    }

    @SubscribeEvent
    public static void explosiveDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        Entity entity = event.getSource().getEntity();
        if (entity instanceof Player attacker) {
            float multiplier = (float) attacker.getAttributeValue(AttributeRegistry.EXPLOSIVE_DAMAGE);
            if (event.getSource().is(Tags.DamageTypes.EXPLOSIVE_DAMAGE) || (event.getSource().getDirectEntity() != null && event.getSource().getDirectEntity().getType().is(Tags.EntityTypes.EXPLOSIVE_ENTITIES))) {
                event.setAmount(event.getAmount() * multiplier);
            }
        }
    }

    @SubscribeEvent
    public static void retaliate(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (ItemRegistry.RETALIATE.get().isEquippedBy(target)) {
            var effect = target.getEffect(MobEffectRegistry.RETALIATE);
            if (effect != null) {
                target.addEffect(new MobEffectInstance(MobEffectRegistry.RETALIATE, 100, Math.min(effect.getAmplifier() + 1, 2), false, false, true));
            } else {
                target.addEffect(new MobEffectInstance(MobEffectRegistry.RETALIATE, 100, 0, false, false, true));
            }
        }
    }

    @SubscribeEvent
    public static void backstabDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        Entity entity = event.getSource().getEntity();
        if (entity instanceof Player attacker && event.getSource().is(Tags.DamageTypes.CAUSES_RAGE_GAIN) && !(target instanceof ScorchedBlazeRod || target instanceof WitherBeastBones)) {
            float multiplier = (float) attacker.getAttributeValue(AttributeRegistry.BACKSTAB_DAMAGE);
            Vec3 forward = target.getLookAngle();
            Vec3 toAttacker = attacker.position().subtract(target.position()).normalize();
            boolean isBackstab = forward.dot(toAttacker) < -0.5;
            if (isBackstab) {
                event.setAmount(event.getAmount() * multiplier);
            }
        }
    }

    @SubscribeEvent
    public static void overwatch(LivingDamageEvent.Pre event) {
        Entity entity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();
        if (entity instanceof LivingEntity attacker && ItemRegistry.OVERWATCH.get().isEquippedBy(attacker) && target.position().y + 3 <= attacker.position().y) { //3 or more blocks above
            event.setNewDamage(event.getNewDamage() * 1.25f);
        }
    }

    @SubscribeEvent
    public static void bowVelocity(ArrowLooseEvent event) {
        int charge = event.getCharge();
        Player player = event.getEntity();

        float f = (float) charge / 20.0F;
        f = (f * f + f * 2.0F) / 3.0F;
        if (f > 1.0F) {
            f = 1.0F;
        }

        AbilityData.get(player).bowVelocity = f;
    }

    @SubscribeEvent
    public static void poisonEffects(LivingIncomingDamageEvent event) {
        Entity entity = event.getSource().getEntity();
        if (entity instanceof Player player) {
            Level level = player.level();
            if (ItemRegistry.POISON_QUIVER.get().isEquippedBy(player) && event.getSource().getDirectEntity() instanceof AbstractArrow) {
                AbilityData.get(player).poisonStacks++;
            } else if (ItemRegistry.POISON_COATING.get().isEquippedBy(player) && event.getSource().is(Tags.DamageTypes.CAUSES_RAGE_GAIN)) {
                AbilityData.get(player).poisonStacks++;
            }
            if (AbilityData.get(player).poisonStacks >= 20) {
                AbilityData.get(player).poisonStacks = 0;
                LivingEntity target = event.getEntity();
                AcidOrb orb = new AcidOrb(level, player);
                orb.setPos(target.position().add(0, 1, 0));
                orb.shoot(new Vec3(0, 0.5f, 0), 1);
                //orb.setDeltaMovement(orb.getDeltaMovement().add(0, 0.2, 0));
                orb.setRadius(3);
                orb.setEffectAmplifier(4);
                orb.setEffectDuration(200);
                level.addFreshEntity(orb);
            }
        }
    }

    @SubscribeEvent
    public static void onHitEffects(LivingDamageEvent.Post event) {
        Entity entity = event.getSource().getEntity();
        DamageSource source = event.getSource();
        float damage = event.getNewDamage();
        LivingEntity target = event.getEntity();
        if (entity instanceof Player player) {

            for (ItemStack stack : CQtils.getPlayerCurioStacks(player, "coating")) {
                if (stack.getItem() instanceof OnHitCoating coating && source.is(Tags.DamageTypes.CAUSES_RAGE_GAIN)) {
                    coating.doOnHitEffect(player, target, damage);
                }
                if (stack.getItem() instanceof OnSwingCoating coating && source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)) {
                    coating.doOnSwingEffect(player, damage);
                }
            }

            for (ItemStack stack : CQtils.getPlayerCurioStacks(player, "booster")) {
                if (stack.getItem() instanceof OnHitBooster booster) {
                    final List<ResourceKey<DamageType>> spellTypes = List.of(
                            ISSDamageTypes.FIRE_MAGIC,
                            ISSDamageTypes.FIRE_FIELD,
                            ISSDamageTypes.HOLY_MAGIC,
                            ISSDamageTypes.ICE_MAGIC,
                            ISSDamageTypes.LIGHTNING_MAGIC,
                            ISSDamageTypes.BLOOD_MAGIC,
                            ISSDamageTypes.ELDRITCH_MAGIC,
                            ISSDamageTypes.EVOCATION_MAGIC,
                            ISSDamageTypes.NATURE_MAGIC,
                            ISSDamageTypes.ENDER_MAGIC
                    );

                    for (ResourceKey<DamageType> spellType : spellTypes) {
                        if (source.is(spellType)) {
                            booster.doOnHitEffect(player, target, damage, source);
                            break;
                        }
                    }
                }
            }

            /*var brandSlot = CQtils.getPlayerCurioStack(player, "brand");
            if (!brandSlot.isEmpty() && brandSlot.getItem() instanceof OnHitBrand brand) {

                final List<ResourceKey<DamageType>> spellTypes = List.of(
                        ISSDamageTypes.FIRE_MAGIC,
                        ISSDamageTypes.FIRE_FIELD,
                        ISSDamageTypes.HOLY_MAGIC,
                        ISSDamageTypes.ICE_MAGIC,
                        ISSDamageTypes.LIGHTNING_MAGIC,
                        ISSDamageTypes.BLOOD_MAGIC,
                        ISSDamageTypes.ELDRITCH_MAGIC,
                        ISSDamageTypes.EVOCATION_MAGIC,
                        ISSDamageTypes.NATURE_MAGIC,
                        ISSDamageTypes.ENDER_MAGIC
                );

                for (ResourceKey<DamageType> spellType : spellTypes) {
                    if (source.is(spellType)) {
                        brand.doOnHitEffect(player, target, damage, source);
                        break;
                    }
                }
            }*/
        }
    }

    @SubscribeEvent
    public static void heavyCoating(LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        Entity entity = event.getSource().getEntity();
        Level level = target.level();
        if (entity instanceof LivingEntity attacker && ItemRegistry.HEAVY_COATING.get().isEquippedBy(attacker)) {
            var coating = ((HeavyCoating) ItemRegistry.HEAVY_COATING.get());
            if (attacker instanceof ServerPlayer player && event.getSource().is(Tags.DamageTypes.CAUSES_RAGE_GAIN) && coating.tryProcCooldown(player)) {
                event.setNewDamage(event.getNewDamage() * 1.25f);
                Vec3 start = target.position();
                Vec3 end = start.subtract(0, 10, 0); // check 10 blocks downward
                ClipContext context = new ClipContext(
                        start,
                        end,
                        ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE,
                        target
                );
                BlockHitResult result = target.level().clip(context);
                if (result.getType() == HitResult.Type.BLOCK) {
                    BlockPos groundPos = result.getBlockPos();
                    PacketDistributor.sendToPlayersTrackingEntity(target, new SmashParticlePacket(groundPos));
                    level.playSound(null, groundPos, SoundEvents.MACE_SMASH_AIR, SoundSource.PLAYERS, 0.7f, 0.5f);
                    level.playSound(null, groundPos, SoundEvents.ANVIL_FALL, SoundSource.PLAYERS, 0.5f, 0.5f);
                }
            }
        }
    }

    /*@SubscribeEvent
    public static void bleedStacks(MobEffectEvent.Added event) {
        MobEffectInstance newInstance = event.getEffectInstance();
        MobEffectInstance oldInstance = event.getOldEffectInstance();
        LivingEntity living = event.getEntity();
        if (newInstance.getEffect() == MobEffectRegistry.BLEED && oldInstance != null) {
            if (newInstance instanceof CQMobEffectInstance newInstanceCQ && oldInstance instanceof CQMobEffectInstance oldInstanceCQ && newInstanceCQ.getOwner() == oldInstanceCQ.getOwner() && newInstanceCQ.getTriggersEvent()) {
                int newAmplifier = newInstance.getAmplifier() + oldInstance.getAmplifier() + 1;
                newAmplifier = Math.min(newAmplifier, 9); //bleed capped at 10 stacks
                int duration = Math.max(newInstance.getDuration(), oldInstance.getDuration());
                living.addEffect(new CQMobEffectInstance(MobEffectRegistry.BLEED, duration, newAmplifier, false, false, true, newInstanceCQ.getOwner(), false));
            }
        }
    }*/

    @SubscribeEvent
    public static void resetBleed(MobEffectEvent.Expired event) {
        LivingEntity entity = event.getEntity();
        if (event.getEffectInstance() != null && event.getEffectInstance().getEffect() == MobEffectRegistry.BLEED && DamageData.get(entity).bleedStacks != null) {
            DamageData.get(entity).bleedStacks.clear();
        }
    }

    @SubscribeEvent
    public static void resetBleed(MobEffectEvent.Remove event) {
        LivingEntity entity = event.getEntity();
        if (event.getEffectInstance() != null && event.getEffectInstance().getEffect() == MobEffectRegistry.BLEED && DamageData.get(entity).bleedStacks != null) {
            DamageData.get(entity).bleedStacks.clear();
        }
    }

    @SubscribeEvent
    public static void bleedChance(LivingIncomingDamageEvent event) {
        Entity entity = event.getSource().getEntity();
        if (!event.getSource().is(DamageTypes.BLEEDING) && entity instanceof LivingEntity attacker && Utils.random.nextFloat() <= attacker.getAttributeValue(AttributeRegistry.BLEED_CHANCE)) {
            CQtils.addBleedStacks(attacker, event.getEntity(), 1, 100);
        }
    }

    @SubscribeEvent
    public static void cancelFallDmg(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (DamageData.get(entity).cancelNextFall + 200 >= entity.level().getGameTime()) {
            event.setCanceled(true);
            DamageData.get(entity).cancelNextFall = 0;
        }

    }

    @SubscribeEvent
    public static void autoCrit(CriticalHitEvent event) {
        Player player = event.getEntity();
        double autoCrit = player.getAttribute(AttributeRegistry.AUTO_CRIT).getValue();
        if (player.hasEffect(MobEffectRegistry.AUTO_CRIT)) {
            event.setCriticalHit(true);
            event.setDisableSweep(true);
            event.setDamageMultiplier(event.getDamageMultiplier() == 1f ? 1.5f : event.getDamageMultiplier());
        } else if (event.isVanillaCritical() && autoCrit > 0) {
            player.addEffect(new MobEffectInstance(MobEffectRegistry.AUTO_CRIT, (int) (autoCrit * 20), 0, false, false, true));
        }
    }

    @SubscribeEvent
    public static void chainWhipTether(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity instanceof LivingEntity living) {
            if (!living.hasEffect(MobEffectRegistry.CHAINED) && DamageData.get(living).chainWhipLocation != null) {
                DamageData.get(living).chainWhipLocation = null;
            }
            if (living.hasEffect(MobEffectRegistry.CHAINED) && DamageData.get(living).chainWhipLocation != null && living.position().distanceToSqr(DamageData.get(living).chainWhipLocation) > ChainedEffect.CHAINED_EFFECT_MAX_CHAIN_LENGTH * ChainedEffect.CHAINED_EFFECT_MAX_CHAIN_LENGTH) {
                living.removeEffect(MobEffectRegistry.CHAINED);
                living.playSound(SoundEvents.CHAIN_BREAK, 10, 1);
                return;
            }
            if (living.hasEffect(MobEffectRegistry.CHAINED) && DamageData.get(living).chainWhipLocation != null) {
                Vec3 delta = DamageData.get(living).chainWhipLocation.subtract(living.position());
                double distance = delta.length();
                double springConstant = 0.15 / 1.5;
                Vec3 force = delta.normalize().scale(distance * distance * springConstant);
                living.push(force);
                living.hurtMarked = true;
            }

        }
    }

    @SubscribeEvent
    public static void chainHook(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        int maxHookTime = 10;
        float minHookDistance = 1.5f;
        if (DamageData.get(entity).hookedByLocation != null && (DamageData.get(entity).hookedTimestamp <= entity.level().getGameTime() - maxHookTime || CQtils.isCloserThan(DamageData.get(entity).hookedByLocation, entity.position(), minHookDistance))) {
            DamageData.get(entity).hookedByLocation = null;
            DamageData.get(entity).hookedBy = null;
            entity.syncData(EntityDataAttachmentRegistry.DAMAGE_DATA);
            entity.setDeltaMovement(0, 0, 0);
            entity.hurtMarked = true;
        }
        if (DamageData.get(entity).hookedByLocation != null) {
            Vec3 delta = DamageData.get(entity).hookedByLocation.subtract(entity.position());
            double distance = delta.length();
            double springConstant = 0.02 / 1.5;
            Vec3 force = delta.normalize().scale(distance * distance * springConstant);
            entity.push(force);
            entity.hurtMarked = true;
        }
        if (DamageData.get(entity).hookedByLocation != null && DamageData.get(entity).hookedBy != null) {
            DamageData.get(entity).hookedByLocation = DamageData.get(entity).hookedBy.position().add(0, 1, 0);
            entity.syncData(EntityDataAttachmentRegistry.DAMAGE_DATA);
        }
    }

    /*@SubscribeEvent
    public static void summonCDR(LivingDamageEvent.Post event) {
        Entity entity = event.getSource().getDirectEntity();
        if (entity instanceof IMagicSummon summon && summon.getSummoner() instanceof ServerPlayer player) {
            var cooldowns = MagicData.getPlayerMagicData(player).getPlayerCooldowns();
            cooldowns.getSpellCooldowns().forEach((key, value) -> {
                SpellRegistry.REGISTRY.getHolder(SpellRegistry.getSpell(key).getSpellResource()).ifPresent(holder -> {
                    if (holder.is(Tags.AbstractSpells.SUMMONING_SPELLS)) {
                        cooldowns.decrementCooldown(value, 20);
                        cooldowns.syncToPlayer(player);
                    }
                });
            });
        }
    }*/

    @SubscribeEvent
    public static void summonSpellCooldowns(ModifyDefaultConfigValuesEvent event) {
        SkillcastingRegistries.SKILL_REGISTRY.getHolder(event.getSpell().getSkillId()).ifPresent(holder -> {
            if (holder.is(Tags.AbstractSkills.SUMMONING_SPELLS)) {
                event.setDefaultValue(SpellConfigParameter.COOLDOWN_IN_SECONDS, 10.0);
            }
        });
    }

    @SubscribeEvent
    public static void summonDamageCap(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (SummonHelper.getOwner(target) instanceof LivingEntity living && ItemRegistry.SUMMON_SHIELD.get().isEquippedBy(living)) {
            event.setAmount(Math.min(event.getAmount(), target.getMaxHealth() * 0.25f));
        }
    }

    @SubscribeEvent
    public static void vanillaShieldAttributes(ModifyDefaultComponentsEvent event) {
        var modifiers = ItemAttributeModifiers.builder()
                .add(
                        AttributeRegistry.BLOCK_STRENGTH,
                        new AttributeModifier(
                                CqsArmory.BASE_BLOCK_STRENGTH_ID, 10, AttributeModifier.Operation.ADD_VALUE
                        ),
                        EquipmentSlotGroup.HAND
                )
                .build();

        event.modify(
                Items.SHIELD,
                builder -> builder.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers)
        );
    }

    @SubscribeEvent
    public static void huntersMarkBoosterDamage(LivingDamageEvent.Pre event) {
        Entity causingEntity = event.getSource().getEntity();
        if (causingEntity instanceof Player player && ItemRegistry.HUNTERS_MARK.get().isEquippedBy(player) && event.getSource().getDirectEntity() instanceof AbstractArrow) {
            float damagePerStack = 0.1f;
            event.setNewDamage(event.getNewDamage() + (event.getNewDamage() * damagePerStack * AbilityData.get(player).huntersMarkConsecutiveArrowsHit));

            AbilityData.get(player).huntersMarkConsecutiveArrowsHit = Math.min(AbilityData.get(player).huntersMarkConsecutiveArrowsHit + 1, 10); //cap 10
        }
    }

    /*@SubscribeEvent
    public static void flameBowSkeletons (EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Skeleton skeleton && skeleton.level().getBiome(skeleton.blockPosition()).is(BiomesRegistry.DWARVEN_CAVES) && skeleton.getMainHandItem().getItem() instanceof BowItem) {
            ItemStack newBow = ItemRegistry.DWARVEN_STEEL_WEAPONSET.shortbow().toStack();
            if (Utils.random.nextFloat() <= 0.33f) newBow = ItemRegistry.DWARVEN_STEEL_WEAPONSET.recurve().toStack();
            else if (Utils.random.nextFloat() <= 0.66f) newBow = ItemRegistry.DWARVEN_STEEL_WEAPONSET.longbow().toStack();
            skeleton.setItemSlot(EquipmentSlot.MAINHAND, newBow);
            ItemStack bowStack = skeleton.getMainHandItem();
            ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(bowStack));
            mutable.set(skeleton.level().registryAccess()
                    .lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(Enchantments.FLAME), 1);
            mutable.set(skeleton.level().registryAccess()
                    .lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(Enchantments.POWER), 5);
            EnchantmentHelper.setEnchantments(bowStack, mutable.toImmutable());

            RegistryAccess registryAccess = skeleton.level().registryAccess();
            Holder<TrimMaterial> material = registryAccess
                    .lookupOrThrow(Registries.TRIM_MATERIAL)
                    .getOrThrow(ResourceKey.create(Registries.TRIM_MATERIAL, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "dwarvensteel")));
            Holder<TrimPattern> pattern = registryAccess
                    .lookupOrThrow(Registries.TRIM_PATTERN)
                    .getOrThrow(TrimPatterns.SILENCE);
            ArmorTrim trim = new ArmorTrim(material, pattern, true);

            ItemStack helmet = new ItemStack(Items.NETHERITE_HELMET);
            helmet.set(DataComponents.TRIM, trim);
            skeleton.setItemSlot(EquipmentSlot.HEAD, helmet);

            ItemStack chest = new ItemStack(Items.NETHERITE_CHESTPLATE);
            chest.set(DataComponents.TRIM, trim);
            skeleton.setItemSlot(EquipmentSlot.CHEST, chest);

            skeleton.getPersistentData().putString("cqs_armory:spawn_biome", "cqs_armory:dwarven_caves");
        }
    }*/

    @SubscribeEvent
    public static void onAttributeCreate(EntityAttributeCreationEvent event) {
        event.put(EntityRegistry.DWARF.get(), Dwarf.prepareAttributes().build());
        event.put(EntityRegistry.PHANTOM_PHANTOM.get(), PhantomPhantom.prepareAttributes().build());
        event.put(EntityRegistry.LOGLIN.get(), Loglin.createAttributes().build());
        event.put(EntityRegistry.SCORCHED_BLAZE.get(), ScorchedBlaze.prepareAttributes().build());
        event.put(EntityRegistry.SCORCHED_BLAZE_ROD.get(), ScorchedBlazeRod.prepareAttributes().build());
        event.put(EntityRegistry.WITHER_BEAST.get(), WitherBeast.prepareAttributes().build());
        event.put(EntityRegistry.WITHER_BEAST_BONE_PILE.get(), WitherBeastBonePile.prepareAttributes().build());
        event.put(EntityRegistry.WITHER_BEAST_RIB.get(), WitherBeastRib.prepareAttributes().build());
        event.put(EntityRegistry.WITHER_BEAST_SKELETON.get(), WitherBeastSkeleton.prepareAttributes().build());
    }

    // bow_attributes sets the arrow damage of every entity to 0 in this event
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttributeModify(EntityAttributeModificationEvent event) {
        // halves the average arrow damage with a dwarvensteel bow
        event.add(EntityRegistry.DWARF.get(), BowAttributes.ARROW_DAMAGE, -6);
    }

    @SubscribeEvent
    public static void registerSpawnPlacements (RegisterSpawnPlacementsEvent event) {
        event.register(
                EntityRegistry.DWARF.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Dwarf::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );

        event.register(
                EntityRegistry.PHANTOM_PHANTOM.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                PhantomPhantom::checkPhantomPhantomSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );

        event.register(
                EntityRegistry.LOGLIN.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Loglin::checkMobSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
    }

    /*@SubscribeEvent
    public static void anvilTest (AnvilUpdateEvent event) {
        ItemStack leftStack = event.getLeft();
        Player player = event.getPlayer();
        if (leftStack.getItem() instanceof CrossbowItem && event.getRight().is(ItemRegistry.SKY_SPLITTER)) {
            Holder.Reference<Enchantment> multishotHolder = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.withDefaultNamespace("multishot")));
            int multishotLevel = leftStack.getEnchantmentLevel(multishotHolder);
            if (multishotLevel == 1) {
                event.setMaterialCost(1);
                event.setCost(15L);
                ItemStack newBow = leftStack.copy();
                newBow.enchant(multishotHolder, multishotLevel + 1);
                event.setOutput(newBow);
            }
        } else if ((leftStack.getItem() instanceof SwordItem || leftStack.getItem() instanceof GreataxeItem) && event.getRight().is(ItemRegistry.DWARVEN_WHETSTONE)) {
            Holder.Reference<Enchantment> bluntHolder = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.withDefaultNamespace("sharpness")));
            int bluntLevel = leftStack.getEnchantmentLevel(bluntHolder);
            if (bluntLevel == 5) {
                event.setMaterialCost(1);
                event.setCost(15L);
                ItemStack newWeapon = leftStack.copy();
                newWeapon.enchant(bluntHolder, bluntLevel + 1);
                event.setOutput(newWeapon);
            }
        } *//*else if (leftStack.getItem().components().has(ComponentRegistry.IMBUED_SPELL_CONTAINER.get()) && event.getRight().is(Items.DIAMOND)) {
            var spellContainer = leftStack.get(ComponentRegistry.IMBUED_SPELL_CONTAINER).getActiveSkills().get(0);
            var spell = spellContainer.getSkill();
            var level = spellContainer.getLevel();
            ItemStack result = leftStack.copy();
            result.set(ComponentRegistry.IMBUED_SPELL_CONTAINER, ISkillContainer.create(false, new SkillData(spell, level + 1)));
            event.setOutput(result);
            event.setCost(15L);
            event.setMaterialCost(1);
        } else if (event.getRight().is(Items.IRON_INGOT)) {
            if (leftStack.get(DataComponents.ATTRIBUTE_MODIFIERS) != null) {
                ItemAttributeModifiers mods = leftStack.getAttributeModifiers();
                mods.forEach(EquipmentSlotGroup.HAND, (attribute, modifier) -> {
                    if (attribute == Attributes.ATTACK_DAMAGE) {
                        int index = mods.modifiers().indexOf(Attributes.ATTACK_DAMAGE);
                        mods.modifiers().add(new AttributeModifier(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "damage_upgrade"), 2, AttributeModifier.Operation.ADD_VALUE));
                    }
                });
                leftStack.set(DataComponents.ATTRIBUTE_MODIFIERS, );

                ItemStack result = leftStack.copy();

                event.setOutput(result);
                event.setCost(15L);
                event.setMaterialCost(1);
            }
        }*//*
    }*/

    static final Map<String, Integer> stacks = Map.of(
            "irons_spellbooks:acupuncture", 1,
            "irons_spellbooks:blood_needles", 1,
            "irons_spellbooks:blood_slash", 5,
            "irons_spellbooks:devour", 3,
            "irons_spellbooks:ray_of_siphoning", 2
    );

    @SubscribeEvent
    public static void mageBleed (LivingDamageEvent.Pre event) {
        if (event.getSource() instanceof SpellDamageSource spellSource && stacks.containsKey(spellSource.spell().getSkillId().toString()) && spellSource.getEntity() instanceof LivingEntity attacker) {
            LivingEntity target = event.getEntity();
            CQtils.addBleedStacks(attacker, target, stacks.get(spellSource.spell().getSkillId().toString()), 200);
        }
    }

    /*@SubscribeEvent
    public static void mageBleedTooltip (CustomizeScrollModNameEvent event) {
        FIXME TODO
    }*/

    @SubscribeEvent
    public static void layDwarvenVillageRoads(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            DwarvenVillageRoads.onChunkLoad(level, event.getChunk());
        }
    }
}
