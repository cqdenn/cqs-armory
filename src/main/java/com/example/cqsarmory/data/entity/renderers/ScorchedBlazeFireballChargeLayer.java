package com.example.cqsarmory.data.entity.renderers;

import com.example.cqsarmory.data.entity.living.ChargedFireballSpecial;
import com.example.cqsarmory.data.entity.living.ScorchedBlaze;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.redspace.ironsspellbooks.entity.spells.fireball.FireballRenderer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

@OnlyIn(Dist.CLIENT)
public class ScorchedBlazeFireballChargeLayer extends GeoRenderLayer<ScorchedBlaze> {
    private static final float MAGIC_FIREBALL_SCALE = 1.25f;

    private final ModelPart fireball;

    public ScorchedBlazeFireballChargeLayer(GeoRenderer<ScorchedBlaze> renderer, EntityRendererProvider.Context context) {
        super(renderer);
        this.fireball = context.bakeLayer(FireballRenderer.MODEL_LAYER_LOCATION).getChild("body");
    }

    @Override
    public void render(PoseStack poseStack, ScorchedBlaze blaze, BakedGeoModel bakedModel, @Nullable RenderType renderType, MultiBufferSource bufferSource,
                       @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        if (!(blaze.activeSpecial() instanceof ChargedFireballSpecial special)) {
            return;
        }
        float progress = special.chargeProgress(partialTick);
        if (progress < 0 || progress > 1) {
            return;
        }
        float scale = MAGIC_FIREBALL_SCALE * progress;
        float age = blaze.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.translate(0, special.chargeHeight(), 0);
        poseStack.scale(scale, scale, scale);
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.cos(0.08f * age) * 180));
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.sin(0.08f * age) * 180));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.cos(0.08f * age + 5464) * 180));
        this.fireball.render(poseStack, bufferSource.getBuffer(RenderType.entityCutoutNoCull(FireballRenderer.BASE_TEXTURE)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }
}
