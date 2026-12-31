package com.example.cqsarmory.models;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.living.WitherBeast;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMobModel;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.Set;

public class WitherBeastModel extends AbstractSpellCastingMobModel {
    private static final Set<String> PILOT_PARENTS = Set.of("mech_root", "mech_hips", "mech_torso");

    @Override
    public ResourceLocation getTextureResource(AbstractSpellCastingMob beast) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "textures/entity/wither_beast.png");
    }

    @Override
    public ResourceLocation getModelResource(AbstractSpellCastingMob beast) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "geo/wither_beast.geo.json");
    }

    @Override
    public ResourceLocation[] getAnimationResourceFallbacks(AbstractSpellCastingMob beast) {
        return new ResourceLocation[]{
                ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "animations/wither_beast.animation.json")
        };
    }

    @Override
    public void setCustomAnimations(AbstractSpellCastingMob mob, long instanceId, AnimationState<AbstractSpellCastingMob> state) {
        super.setCustomAnimations(mob, instanceId, state);
        WitherBeast beast = (WitherBeast) mob;
        boolean caster = beast.getStage() == WitherBeast.Stage.CASTER;
        for (GeoBone bone : this.getAnimationProcessor().getRegisteredBones()) {
            String name = bone.getName();
            if (name.startsWith("mech_")) {
                bone.setHidden(caster);
                bone.setChildrenHidden(caster && !PILOT_PARENTS.contains(name));
            } else if (name.startsWith("lost_")) {
                int mark = Integer.parseInt(name.split("_")[1]);
                bone.setHidden(caster || mark >= beast.lowestLostMark());
            }
        }
    }
}
