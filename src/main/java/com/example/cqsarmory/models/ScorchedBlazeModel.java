package com.example.cqsarmory.models;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.living.ScorchedBlaze;
import com.example.cqsarmory.data.entity.living.ScorchedBlazeRod;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

import java.util.List;

public class ScorchedBlazeModel extends GeoModel<ScorchedBlaze> {
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "textures/entity/blaze_bulwark.png");
    private static final List<String> ROD_BONES = List.of("rod_front_right", "rod_front_left", "rod_back_right", "rod_back_left");

    @Override
    public ResourceLocation getTextureResource(ScorchedBlaze object) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(ScorchedBlaze animatable) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "animations/scorched_blaze.animation.json");
    }

    @Override
    public ResourceLocation getModelResource(ScorchedBlaze object) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "geo/blaze_bulwark.geo.json");
    }

    @Override
    public void setCustomAnimations(ScorchedBlaze blaze, long instanceId, AnimationState<ScorchedBlaze> state) {
        super.setCustomAnimations(blaze, instanceId, state);
        GeoBone rods = this.getAnimationProcessor().getBone("rods");
        rods.setRotX(0);
        rods.setRotY(blaze.rodSpin(state.getPartialTick()));
        rods.setRotZ(0);
        List<Integer> flyingRods = blaze.rodEntities().stream().map(ScorchedBlazeRod::getIndex).toList();
        for (int rod = 0; rod < ScorchedBlaze.ROD_COUNT; rod++) {
            boolean docked = blaze.isRodAlive(rod) && !blaze.rodsOut() && !flyingRods.contains(rod);
            this.getAnimationProcessor().getBone(ROD_BONES.get(rod)).setHidden(!docked);
        }
    }
}
