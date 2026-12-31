package com.example.cqsarmory.models;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.living.WitherBeastBonePile;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

public class WitherBeastBonePileModel extends GeoModel<WitherBeastBonePile> {
    @Override
    public ResourceLocation getModelResource(WitherBeastBonePile pile) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "geo/wither_beast_bone_pile.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(WitherBeastBonePile pile) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "textures/entity/wither_beast.png");
    }

    @Override
    public ResourceLocation getAnimationResource(WitherBeastBonePile pile) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "animations/wither_beast.animation.json");
    }

    @Override
    public void setCustomAnimations(WitherBeastBonePile pile, long instanceId, AnimationState<WitherBeastBonePile> state) {
        for (GeoBone bone : this.getAnimationProcessor().getRegisteredBones()) {
            if (bone.getName().startsWith("lost_")) {
                bone.setHidden(!bone.getName().equals("lost_" + pile.getMark()));
            }
        }
    }
}
