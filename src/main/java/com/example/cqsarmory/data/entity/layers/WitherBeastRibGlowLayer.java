package com.example.cqsarmory.data.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.function.Predicate;

public class WitherBeastRibGlowLayer<T extends LivingEntity & GeoAnimatable> extends GeoRenderLayer<T> {
    private static final RenderType SOUL = WitherBeastGlowLayer.glow("wither_beast_soul_100");

    private final String rib;
    private final Predicate<T> isSoul;

    public WitherBeastRibGlowLayer(GeoRenderer<T> renderer, String rib, Predicate<T> isSoul) {
        super(renderer);
        this.rib = rib;
        this.isSoul = isSoul;
    }

    @Override
    public void renderForBone(PoseStack poseStack, T entity, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                              float partialTick, int packedLight, int packedOverlay) {
        if (bone.getName().equals(this.rib) && this.isSoul.test(entity) && !entity.isInvisible()) {
            this.getRenderer().renderCubesOfBone(poseStack, bone, bufferSource.getBuffer(SOUL), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        }
    }
}
