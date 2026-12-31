package com.example.cqsarmory.models;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.living.WitherBeastRib;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class WitherBeastRibModel extends GeoModel<WitherBeastRib> {
    @Override
    public ResourceLocation getModelResource(WitherBeastRib rib) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "geo/wither_beast_rib.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(WitherBeastRib rib) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "textures/entity/wither_beast.png");
    }

    @Override
    public ResourceLocation getAnimationResource(WitherBeastRib rib) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "animations/wither_beast.animation.json");
    }
}
