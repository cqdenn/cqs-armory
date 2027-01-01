package com.example.cqsarmory.registry;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.effects.*;
import io.redspace.bowattributes.registry.BowAttributes;
import io.redspace.ironslib.registry.IronsLibRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class MobEffectRegistry {
    public static final DeferredRegister<MobEffect> MOB_EFFECT_DEFERRED_REGISTER = DeferredRegister.create(Registries.MOB_EFFECT, CqsArmory.MODID);

    public static void register(IEventBus eventBus) {
        MOB_EFFECT_DEFERRED_REGISTER.register(eventBus);
    }

    public static final DeferredHolder<MobEffect, MobEffect> SPEED_STEAL = MOB_EFFECT_DEFERRED_REGISTER.register("speed_steal", () -> new GenericEffect(MobEffectCategory.BENEFICIAL, 0xc1e0dc).addAttributeModifier(Attributes.MOVEMENT_SPEED, CqsArmory.id("mobeffect_speed_steal"), 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    public static final DeferredHolder<MobEffect, MobEffect> SPEED_STOLEN = MOB_EFFECT_DEFERRED_REGISTER.register("speed_stolen", () -> new GenericEffect(MobEffectCategory.HARMFUL, 0x313635).addAttributeModifier(Attributes.MOVEMENT_SPEED, CqsArmory.id("mobeffect_speed_stolen"), -0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    public static final DeferredHolder<MobEffect, MobEffect> STUNNED = MOB_EFFECT_DEFERRED_REGISTER.register("stunned", () -> new NonCurableEffect(MobEffectCategory.HARMFUL, 0xc5d15a).addAttributeModifier(Attributes.MOVEMENT_SPEED, CqsArmory.id("mobeffect_stunned"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL).addAttributeModifier(Attributes.ATTACK_SPEED, CqsArmory.id("mobeffect_stunned"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> ABSORBING_RUPTURE = MOB_EFFECT_DEFERRED_REGISTER.register("absorbing_rupture", () -> new GenericEffect(MobEffectCategory.BENEFICIAL, 0xc5d15a).addAttributeModifier(Attributes.MAX_ABSORPTION, CqsArmory.id("mobeffect_absorbing_rupture"), 1, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> BERSERK = MOB_EFFECT_DEFERRED_REGISTER.register("berserk", () -> new GenericEffect(MobEffectCategory.BENEFICIAL, 0xe60800).addAttributeModifier(Attributes.ATTACK_DAMAGE, CqsArmory.id("mobeffect_berserk"), 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE).addAttributeModifier(Attributes.ATTACK_SPEED, CqsArmory.id("mobeffect_berserk"), 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL).addAttributeModifier(Attributes.MOVEMENT_SPEED, CqsArmory.id("mobeffect_berserk"), 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    public static final DeferredHolder<MobEffect, MobEffect> SKEWER = MOB_EFFECT_DEFERRED_REGISTER.register("skewer", () -> new SkewerEffect(MobEffectCategory.BENEFICIAL, 0x6b6969));
    public static final DeferredHolder<MobEffect, MobEffect> BLEED = MOB_EFFECT_DEFERRED_REGISTER.register("bleed", () -> new BleedEffect(MobEffectCategory.HARMFUL, 0x630606));
    public static final DeferredHolder<MobEffect, MobEffect> SKY_STRIKE = MOB_EFFECT_DEFERRED_REGISTER.register("sky_strike", () -> new SkyStrikeEffect(MobEffectCategory.BENEFICIAL, 0x99a2a8));
    public static final DeferredHolder<MobEffect, MobEffect> SHIELD_BASH = MOB_EFFECT_DEFERRED_REGISTER.register("shield_bash", () -> new ShieldBashEffect(MobEffectCategory.BENEFICIAL, 0x9882a8));
    public static final DeferredHolder<MobEffect, MobEffect> DODGE = MOB_EFFECT_DEFERRED_REGISTER.register("dodge", () -> new GenericEffect(MobEffectCategory.BENEFICIAL, 0x9882a8).addAttributeModifier(IronsLibRegistries.AttributeRegistry.DODGE_CHANCE, CqsArmory.id("mobeffect_dodge"), 1, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> INSTA_DRAW = MOB_EFFECT_DEFERRED_REGISTER.register("insta_draw", () -> new GenericEffect(MobEffectCategory.BENEFICIAL, 0x7772a8).addAttributeModifier(BowAttributes.DRAW_SPEED, CqsArmory.id("mobeffect_insta_draw"), 20, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> GENERIC_MAGE_AOE = MOB_EFFECT_DEFERRED_REGISTER.register("generic_mage_aoe", () -> new GenericMageAOEEffect(MobEffectCategory.BENEFICIAL, 0x7112a8));
    public static final DeferredHolder<MobEffect, MobEffect> HELLFIRE_MAGE_AOE = MOB_EFFECT_DEFERRED_REGISTER.register("hellfire_mage_aoe", () -> new HellfireMageAOEEffect(MobEffectCategory.BENEFICIAL, 0x7112a8));
    public static final DeferredHolder<MobEffect, MobEffect> BLIZZARD_MAGE_AOE = MOB_EFFECT_DEFERRED_REGISTER.register("blizzard_mage_aoe", () -> new BlizzardMageAOEEffect(MobEffectCategory.BENEFICIAL, 0x1112a8));
    public static final DeferredHolder<MobEffect, MobEffect> SHOCKWAVE_MAGE_AOE = MOB_EFFECT_DEFERRED_REGISTER.register("shockwave_mage_aoe", () -> new ShockwaveMageAOEEffect(MobEffectCategory.BENEFICIAL, 0x1442a8));
    public static final DeferredHolder<MobEffect, MobEffect> HEALING_MAGE_AOE = MOB_EFFECT_DEFERRED_REGISTER.register("healing_mage_aoe", () -> new HealingMageAOEEffect(MobEffectCategory.BENEFICIAL, 0xc72216));
    public static final DeferredHolder<MobEffect, MobEffect> ARCANE_SWORDS_MAGE_AOE = MOB_EFFECT_DEFERRED_REGISTER.register("arcane_swords_mage_aoe", () -> new ArcaneSwordsMageAOEEffect(MobEffectCategory.BENEFICIAL, 0xc7aa16));
    public static final DeferredHolder<MobEffect, MobEffect> GRAVEYARD_MAGE_AOE = MOB_EFFECT_DEFERRED_REGISTER.register("graveyard_mage_aoe", () -> new GraveyardMageAOEEffect(MobEffectCategory.BENEFICIAL, 0xc7aa16));
    public static final DeferredHolder<MobEffect, MobEffect> HASTE_MAGE_AOE = MOB_EFFECT_DEFERRED_REGISTER.register("haste_mage_aoe", () -> new HasteMageAOEEffect(MobEffectCategory.BENEFICIAL, 0xc7aa16));
    public static final DeferredHolder<MobEffect, MobEffect> BRUISER_MAGE_AOE = MOB_EFFECT_DEFERRED_REGISTER.register("bruiser_mage_aoe", () -> new BruiserMageAOEEffect(MobEffectCategory.BENEFICIAL, 0xc7aa16));
    public static final DeferredHolder<MobEffect, MobEffect> ARCHER_MAGE_AOE = MOB_EFFECT_DEFERRED_REGISTER.register("archer_mage_aoe", () -> new ArcherMageAOEEffect(MobEffectCategory.BENEFICIAL, 0xc00ff00));
    public static final DeferredHolder<MobEffect, MobEffect> GRAVITY_MAGE_AOE = MOB_EFFECT_DEFERRED_REGISTER.register("gravity_mage_aoe", () -> new GravityMageAOEEffect(MobEffectCategory.BENEFICIAL, 0xc00ff00));
    public static final DeferredHolder<MobEffect, MobEffect> FLIGHT_MAGE_AOE = MOB_EFFECT_DEFERRED_REGISTER.register("flight_mage_aoe", () -> new FlightMageAOEEffect(MobEffectCategory.BENEFICIAL, 0xc00ff00));
    public static final DeferredHolder<MobEffect, MobEffect> ROOT_MAGE_AOE = MOB_EFFECT_DEFERRED_REGISTER.register("root_mage_aoe", () -> new RootMageAOEEffect(MobEffectCategory.BENEFICIAL, 0xc00ff00));
    public static final DeferredHolder<MobEffect, MobEffect> FLIGHT = MOB_EFFECT_DEFERRED_REGISTER.register("flight", () -> new GenericEffect(MobEffectCategory.BENEFICIAL, 0xc000000).addAttributeModifier(NeoForgeMod.CREATIVE_FLIGHT, CqsArmory.id("mobeffect_flight"), 1, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> BRUISER = MOB_EFFECT_DEFERRED_REGISTER.register("bruiser", () -> new GenericEffect(MobEffectCategory.BENEFICIAL, 0xc7aa16).addAttributeModifier(Attributes.ATTACK_DAMAGE, CqsArmory.id("mobeffect_bruiser"), 0.025, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    public static final DeferredHolder<MobEffect, MobEffect> GRAVITY_SNARE = MOB_EFFECT_DEFERRED_REGISTER.register("gravity_snare", () -> new GravitySnareEffect(MobEffectCategory.HARMFUL, 0xae34eb).addAttributeModifier(Attributes.GRAVITY, CqsArmory.id("mobeffect_gravity_snare"), -1.02, AttributeModifier.Operation.ADD_MULTIPLIED_BASE).addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, CqsArmory.id("mobeffect_gravity_snare"), 0.9, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> INFINITE_MAGIC = MOB_EFFECT_DEFERRED_REGISTER.register("infinite_magic", () -> new GenericEffect(MobEffectCategory.BENEFICIAL, 0x1134eb));
    public static final DeferredHolder<MobEffect, MobEffect> SPIN = MOB_EFFECT_DEFERRED_REGISTER.register("spin", () -> new NonCurableEffect(MobEffectCategory.BENEFICIAL, 0x1221eb));
    public static final DeferredHolder<MobEffect, MobEffect> AUTO_CRIT = MOB_EFFECT_DEFERRED_REGISTER.register("auto_crit", () -> new GenericEffect(MobEffectCategory.BENEFICIAL, 0x1221af));
    public static final DeferredHolder<MobEffect, MobEffect> CHAINED = MOB_EFFECT_DEFERRED_REGISTER.register("chained", () -> new ChainedEffect(MobEffectCategory.HARMFUL, 0x7721af));
    public static final DeferredHolder<MobEffect, MobEffect> PERFECT_TECHNIQUE = MOB_EFFECT_DEFERRED_REGISTER.register("perfect_technique", () -> new GenericEffect(MobEffectCategory.BENEFICIAL, 0x1121af).addAttributeModifier(Attributes.ATTACK_SPEED, CqsArmory.id("mobeffect_perfect_technique"), 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> RETALIATE = MOB_EFFECT_DEFERRED_REGISTER.register("retaliate", () -> new GenericEffect(MobEffectCategory.BENEFICIAL, 0x1333af).addAttributeModifier(Attributes.ATTACK_DAMAGE, CqsArmory.id("mobeffect_retaliate"), 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    public static final DeferredHolder<MobEffect, MobEffect> KINETIC_STRIKE = MOB_EFFECT_DEFERRED_REGISTER.register("kinetic_strike", () -> new GenericEffect(MobEffectCategory.BENEFICIAL, 0x13344f).addAttributeModifier(BowAttributes.ARROW_DAMAGE, CqsArmory.id("mobeffect_kinetic_strike"), 0.03, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    public static final DeferredHolder<MobEffect, MobEffect> LIFE_STEAL = MOB_EFFECT_DEFERRED_REGISTER.register("life_steal", () -> new LifeStealEffect(MobEffectCategory.BENEFICIAL, 0xfc0324));
    public static final DeferredHolder<MobEffect, MobEffect> ELEMENTAL_CHARGE = MOB_EFFECT_DEFERRED_REGISTER.register("elemental_charge", () -> new GenericEffect(MobEffectCategory.BENEFICIAL, 0xfc0324).addAttributeModifier(io.redspace.ironsspellbooks.registries.AttributeRegistry.SPELL_POWER, CqsArmory.id("mobeffect_elemental_charge"), 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    public static final DeferredHolder<MobEffect, MobEffect> LEAP = MOB_EFFECT_DEFERRED_REGISTER.register("leap", () -> new LeapEffect(MobEffectCategory.BENEFICIAL, 0xfc0324).addAttributeModifier(Attributes.GRAVITY, CqsArmory.id("mobeffect_leap"), 1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
}
