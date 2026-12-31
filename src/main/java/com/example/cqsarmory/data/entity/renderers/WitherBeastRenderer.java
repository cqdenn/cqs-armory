package com.example.cqsarmory.data.entity.renderers;

import com.example.cqsarmory.data.entity.layers.WitherBeastArrowLayer;
import com.example.cqsarmory.data.entity.layers.WitherBeastGlowLayer;
import com.example.cqsarmory.data.entity.layers.WitherBeastRibGlowLayer;
import com.example.cqsarmory.data.entity.living.WitherBeast;
import com.example.cqsarmory.models.WitherBeastModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.redspace.bowattributes.compat.geckolib.client.GeoArrowLayer;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMobRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class WitherBeastRenderer extends AbstractSpellCastingMobRenderer {
    public static final String HELD_RIB = "held_rib";

    public WitherBeastRenderer(EntityRendererProvider.Context context) {
        super(context, new WitherBeastModel());
        this.addRenderLayer(new WitherBeastGlowLayer(this));
        this.addRenderLayer(new WitherBeastRibGlowLayer<>(this, HELD_RIB, WitherBeastRenderer::isSoulCast));
    }

    private static boolean isSoulCast(AbstractSpellCastingMob beast) {
        return ((WitherBeast) beast).isSoulCast();
    }

    // bow_attributes gives every GeckoLib renderer a layer that also draws the arrows of hidden bones
    @Override
    public GeoEntityRenderer<AbstractSpellCastingMob> addRenderLayer(GeoRenderLayer<AbstractSpellCastingMob> layer) {
        if (layer instanceof GeoArrowLayer<?> arrows) {
            layer = new WitherBeastArrowLayer(this, arrows.getEntityRenderDispatcher());
        }
        return super.addRenderLayer(layer);
    }

    @Override
    public void renderRecursively(PoseStack poseStack, AbstractSpellCastingMob beast, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        if (!isReRender && bone.getName().equals(HELD_RIB) && isSoulCast(beast)) {
            colour = WitherBeastRibRenderer.SOUL_TINT.argbInt();
        }
        super.renderRecursively(poseStack, beast, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    @Override
    protected float getShadowRadius(AbstractSpellCastingMob beast) {
        return beast.getBbWidth() / 2;
    }
}
