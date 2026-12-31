package com.example.cqsarmory.data.entity.layers;

import com.example.cqsarmory.data.entity.renderers.WitherBeastRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.redspace.bowattributes.client.IArrowRenderer;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.RandomSource;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.RenderUtil;

import java.util.List;

// draws each arrow with the bone it is stuck in, and none while that bone is hidden
public class WitherBeastArrowLayer extends GeoRenderLayer<AbstractSpellCastingMob> implements IArrowRenderer {
    private final EntityRenderDispatcher dispatcher;

    public WitherBeastArrowLayer(GeoRenderer<AbstractSpellCastingMob> renderer, EntityRenderDispatcher dispatcher) {
        super(renderer);
        this.dispatcher = dispatcher;
    }

    @Override
    public EntityRenderDispatcher getEntityRenderDispatcher() {
        return this.dispatcher;
    }

    @Override
    public void renderForBone(PoseStack poseStack, AbstractSpellCastingMob beast, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
                              VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        if (bone.isHidden() || beast.getArrowCount() == 0) {
            return;
        }
        List<GeoBone> bones = this.getGeoModel().getAnimationProcessor().getRegisteredBones().stream()
                .filter(any -> !any.getCubes().isEmpty() && !any.getName().equals(WitherBeastRenderer.HELD_RIB))
                .toList();
        RandomSource random = RandomSource.create(beast.getId());
        for (int i = 0; i < beast.getArrowCount(); i++) {
            GeoBone stuckIn = bones.get(random.nextInt(bones.size()));
            GeoCube cube = stuckIn.getCubes().get(random.nextInt(stuckIn.getCubes().size()));
            float x = random.nextFloat() - 0.5f;
            float y = random.nextFloat() - 0.5f;
            float z = random.nextFloat() - 0.5f;
            if (stuckIn == bone) {
                poseStack.pushPose();
                RenderUtil.translateToPivotPoint(poseStack, cube);
                RenderUtil.rotateMatrixAroundCube(poseStack, cube);
                RenderUtil.translateAwayFromPivotPoint(poseStack, cube);
                Vector3f center = centerOf(cube);
                poseStack.translate(center.x, center.y, center.z);
                poseStack.translate(x * cube.size().x / 16, y * cube.size().y / 16, z * cube.size().z / 16);
                this.renderStuckItem(poseStack, bufferSource, packedLight, beast, -2 * x, -2 * y, -2 * z, partialTick);
                poseStack.popPose();
            }
        }
    }

    private static Vector3f centerOf(GeoCube cube) {
        Vector3f low = new Vector3f(Float.POSITIVE_INFINITY);
        Vector3f high = new Vector3f(Float.NEGATIVE_INFINITY);
        for (GeoQuad quad : cube.quads()) {
            // a face without a texture has no quad
            if (quad != null) {
                for (GeoVertex vertex : quad.vertices()) {
                    low.min(vertex.position());
                    high.max(vertex.position());
                }
            }
        }
        return low.add(high).mul(0.5f);
    }
}
