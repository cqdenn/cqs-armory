package com.example.cqsarmory.data.entity.renderers;

import com.example.cqsarmory.data.entity.living.ScorchedBlaze;
import com.example.cqsarmory.data.entity.living.ScorchedBlazeRod;
import com.example.cqsarmory.models.ScorchedBlazeModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@OnlyIn(Dist.CLIENT)
public class ScorchedBlazeRenderer extends GeoEntityRenderer<ScorchedBlaze> {
    private static final float HEALTH_BAR_GAP = 0.4f;
    private static final float HEALTH_BAR_WIDTH = 1.2f;
    private static final float HEALTH_BAR_HEIGHT = 0.12f;
    private static final int HEALTH_COLOR = 0xFFE0301E;
    private static final int LOST_HEALTH_COLOR = 0xC0201010;

    public ScorchedBlazeRenderer(EntityRendererProvider.Context context) {
        super(context, new ScorchedBlazeModel());
        this.shadowRadius = 0.5f;
        this.addRenderLayer(new ScorchedBlazeFireballChargeLayer(this, context));
    }

    @Override
    protected float getDeathMaxRotation(ScorchedBlaze animatable) {
        return 0f;
    }

    @Override
    public void render(ScorchedBlaze blaze, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        super.render(blaze, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        if (blaze.rodsOut()) {
            for (ScorchedBlazeRod rod : blaze.liveRods()) {
                this.renderHealthBar(blaze, rod, partialTick, poseStack, bufferSource);
            }
        }
    }

    private void renderHealthBar(ScorchedBlaze blaze, ScorchedBlazeRod rod, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource) {
        Vec3 offset = rod.getPosition(partialTick).subtract(blaze.getPosition(partialTick));
        float left = -HEALTH_BAR_WIDTH / 2;
        float healthEnd = left + HEALTH_BAR_WIDTH * blaze.getRodHealth(rod.index) / ScorchedBlaze.ROD_MAX_HEALTH;
        poseStack.pushPose();
        poseStack.translate(offset.x, offset.y + rod.getBbHeight() + HEALTH_BAR_GAP, offset.z);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.textBackground());
        fillHealthBar(poseStack.last(), consumer, left, healthEnd, HEALTH_COLOR);
        fillHealthBar(poseStack.last(), consumer, healthEnd, -left, LOST_HEALTH_COLOR);
        poseStack.popPose();
    }

    private static void fillHealthBar(PoseStack.Pose pose, VertexConsumer consumer, float left, float right, int color) {
        consumer.addVertex(pose, left, 0, 0).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        consumer.addVertex(pose, right, 0, 0).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        consumer.addVertex(pose, right, HEALTH_BAR_HEIGHT, 0).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        consumer.addVertex(pose, left, HEALTH_BAR_HEIGHT, 0).setColor(color).setLight(LightTexture.FULL_BRIGHT);
    }

    @Override
    public void renderRecursively(PoseStack poseStack, ScorchedBlaze blaze, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                                  boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        int rod = ScorchedBlazeModel.ROD_BONES.indexOf(bone.getName());
        if (rod >= 0 && blaze.rodsOut()) {
            packedOverlay = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(blaze.getParts()[rod].hurtTime > 0));
        }
        super.renderRecursively(poseStack, blaze, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }
}
