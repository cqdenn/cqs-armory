package com.example.cqsarmory.registry;

import com.example.cqsarmory.CqsArmory;
import io.redspace.skillcasting.skill.AbstractSkill;
import io.redspace.skillcasting.registry.SkillcastingRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

public class Tags {
    public static class Items {
        public static final TagKey<Item> MATERIALS_POWER_ONE = tag("ingots/power_one");
        public static final TagKey<Item> MATERIALS_POWER_TWO = tag("ingots/power_two");
        public static final TagKey<Item> MATERIALS_POWER_THREE = tag("ingots/power_three");
        public static final TagKey<Item> ARROWS = tag("arrows");


        private static TagKey<Item> tag(String name) {
            return ItemTags.create(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, name));
        }
    }

    public static class DamageTypes {
        public static final TagKey<DamageType> CAUSES_RAGE_GAIN = tag("causes_rage_gain");
        public static final TagKey<DamageType> EXPLOSIVE_DAMAGE = tag("explosive_damage");
        public static final TagKey<DamageType> MAGE_AOE = tag("mage_aoe");

        private static TagKey<DamageType> tag(String name) {
            return TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, name));
        }
    }

    public static class EntityTypes {
        public static final TagKey<EntityType<?>> EXPLOSIVE_ENTITIES = tag("explosive_entities");
        public static final TagKey<EntityType<?>> MAGIC_ARROWS = tag("magic_arrows");

        private static TagKey<EntityType<?>> tag(String name) {
            return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, name));
        }
    }

    public static class AbstractSkills {
        public static final TagKey<AbstractSkill> SUMMONING_SPELLS = tag("summoning_spells");

        private static TagKey<AbstractSkill> tag(String name) {
            return TagKey.create(SkillcastingRegistries.SKILL_REGISTRY_KEY, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, name));
        }
    }

    public static class MobEffects {
        public static final TagKey<MobEffect> MAGE_AOES = tag("mage_aoes");

        private static TagKey<MobEffect> tag(String name) {
            return TagKey.create(Registries.MOB_EFFECT, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, name));
        }
    }
}
