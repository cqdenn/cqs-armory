package com.example.cqsarmory.models;

import com.example.cqsarmory.CqsArmory;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import net.minecraft.resources.ResourceLocation;

public class WitherBeastSkeletonModel extends DwarfModel {
    @Override
    public ResourceLocation getTextureResource(AbstractSpellCastingMob skeleton) {
        return ResourceLocation.withDefaultNamespace("textures/entity/skeleton/wither_skeleton.png");
    }

    @Override
    public ResourceLocation getModelResource(AbstractSpellCastingMob skeleton) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "geo/wither_beast_skeleton.geo.json");
    }
}
