package com.example.cqsarmory.models;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.living.ScorchedBlaze;
import com.example.cqsarmory.data.entity.living.ScorchedBlazeRod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

import java.util.List;

public class ScorchedBlazeModel extends GeoModel<ScorchedBlaze> {
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "textures/entity/blaze_bulwark.png");
    public static final List<String> ROD_BONES = List.of("rod_front_right", "rod_front_left", "rod_back_right", "rod_back_left");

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
        float partialTick = state.getPartialTick();
        Vec3 blazePosition = blaze.getPosition(partialTick);
        float bodyYaw = Mth.rotLerp(partialTick, blaze.yBodyRotO, blaze.yBodyRot);
        float spin = blaze.rodSpin(partialTick);
        GeoBone rods = this.getAnimationProcessor().getBone("rods");
        rods.setRotX(0);
        rods.setRotY(spin);
        rods.setRotZ(0);
        for (ScorchedBlazeRod rod : blaze.getParts()) {
            GeoBone bone = this.getAnimationProcessor().getBone(ROD_BONES.get(rod.index));
            bone.setHidden(!blaze.isRodAlive(rod.index));
            if (rod.isDocked()) {
                continue;
            }
            rods.setPosX(0);
            rods.setPosY(0);
            rods.setPosZ(0);
            // GeoEntityRenderer turns the model by 180 - bodyYaw and the rods bone by spin; undo both to get the bone's space, in pixels.
            Vec3 modelOffset = rod.getPosition(partialTick).subtract(blazePosition).yRot((bodyYaw - 180f) * Mth.DEG_TO_RAD - spin).scale(16);
            bone.setPosX(bone.getPivotX() - (float) modelOffset.x);
            bone.setPosY((float) (modelOffset.y - ScorchedBlaze.ROD_DOCK_HEIGHT * 16));
            bone.setPosZ((float) modelOffset.z - bone.getPivotZ());
            bone.setRotX(0);
            bone.setRotY(-spin);
            bone.setRotZ(0);
        }
    }
}
