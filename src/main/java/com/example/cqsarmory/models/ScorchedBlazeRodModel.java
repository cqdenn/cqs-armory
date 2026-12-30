package com.example.cqsarmory.models;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.living.ScorchedBlazeRod;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ScorchedBlazeRodModel extends GeoModel<ScorchedBlazeRod> {
    @Override
    public ResourceLocation getModelResource(ScorchedBlazeRod rod) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "geo/scorched_blaze_rod.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(ScorchedBlazeRod rod) {
        return ScorchedBlazeModel.TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(ScorchedBlazeRod rod) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "animations/scorched_blaze.animation.json");
    }
}
