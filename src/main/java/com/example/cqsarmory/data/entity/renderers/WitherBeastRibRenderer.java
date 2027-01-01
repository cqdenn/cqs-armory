package com.example.cqsarmory.data.entity.renderers;

import com.example.cqsarmory.data.entity.layers.WitherBeastRibGlowLayer;
import com.example.cqsarmory.data.entity.living.WitherBeastRib;
import com.example.cqsarmory.models.WitherBeastRibModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.redspace.ironsspellbooks.render.GeoLivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.util.Color;

public class WitherBeastRibRenderer extends GeoLivingEntityRenderer<WitherBeastRib> {
    static final Color SOUL_TINT = Color.ofOpaque(0x7FC8FF);
    // the model leans to its side
    private static final float LEAN_YAW = -90;

    public WitherBeastRibRenderer(EntityRendererProvider.Context context) {
        super(context, new WitherBeastRibModel());
        this.withScale(2.1f);
        this.addRenderLayer(new WitherBeastRibGlowLayer<>(this, "rib", WitherBeastRib::isSoul));
    }

    @Override
    public Color getRenderColor(WitherBeastRib rib, float partialTick, int packedLight) {
        return rib.isSoul() ? SOUL_TINT : super.getRenderColor(rib, partialTick, packedLight);
    }

    @Override
    protected void applyRotations(WitherBeastRib rib, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(rib, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
        poseStack.mulPose(Axis.XP.rotationDegrees(WitherBeastRib.PLANTED_PITCH - rib.getViewXRot(partialTick)));
        poseStack.mulPose(Axis.YP.rotationDegrees(LEAN_YAW));
    }
}
