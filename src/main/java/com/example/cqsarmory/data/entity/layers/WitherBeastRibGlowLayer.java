package com.example.cqsarmory.data.entity.layers;

import com.example.cqsarmory.CqsArmory;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.function.Predicate;

public class WitherBeastRibGlowLayer<T extends LivingEntity & GeoAnimatable> extends GeoRenderLayer<T> {
    private static final RenderType SOUL = WitherBeastGlowLayer.glow("wither_beast_soul_100");
    // the outline shader draws every visible pixel in one color, whatever the texture's own is
    private static final RenderType ALL_PIXELS = RenderType.create("wither_beast_rib_all_pixels", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_OUTLINE_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "textures/entity/wither_beast.png"), false, false))
                    .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .createCompositeState(false));
    private static final int DIM_SOUL_BLUE = 0xFF15466E;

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
            this.draw(ALL_PIXELS, DIM_SOUL_BLUE, poseStack, bone, bufferSource);
            this.draw(SOUL, -1, poseStack, bone, bufferSource);
        }
    }

    private void draw(RenderType glow, int color, PoseStack poseStack, GeoBone bone, MultiBufferSource bufferSource) {
        this.getRenderer().renderCubesOfBone(poseStack, bone, bufferSource.getBuffer(glow), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
    }
}
