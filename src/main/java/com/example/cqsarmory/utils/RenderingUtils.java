package com.example.cqsarmory.utils;

import com.example.cqsarmory.CqsArmory;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.render.SpellRenderingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
public class RenderingUtils {

    public static void renderChainBetween(Vec3 start, Vec3 to, PoseStack poseStack, MultiBufferSource multiBufferSource) {
        poseStack.pushPose();
        VertexConsumer consumer = multiBufferSource.getBuffer(RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "textures/entity/chain_whip.png")));
        Vec3 delta = to.subtract(start);
        float distance = (float) delta.length();
        Vec3 direction = delta.normalize();
        Quaternionf rotation = new Quaternionf()
                .rotationTo(new Vector3f(0, 0, 1), new Vector3f(
                        (float) direction.x,
                        (float) direction.y,
                        (float) direction.z
                ));
        poseStack.mulPose(rotation);
        SpellRenderingHelper.drawQuad(Vec3.ZERO, new Vec3(0, 0, distance), 1, 0, poseStack.last(), consumer, 255, 255, 255, 255, 0, distance);
        SpellRenderingHelper.drawQuad(Vec3.ZERO, new Vec3(0, 0, distance), 0, 1, poseStack.last(), consumer, 255, 255, 255, 255, 0, distance);
        poseStack.popPose();
    }

    public static void renderSmashParticles (BlockPos blockpos) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return;
        Vec3 vec3 = blockpos.getCenter().add(0.0, 0.5, 0.0);
        BlockParticleOption blockparticleoption = new BlockParticleOption(ParticleTypes.DUST_PILLAR, level.getBlockState(blockpos));

        for (int i = 0; (float) i < (float) 750 / 3.0F; i++) {
            double d0 = vec3.x + Utils.random.nextGaussian() / 2.0;
            double d1 = vec3.y;
            double d2 = vec3.z + Utils.random.nextGaussian() / 2.0;
            double d3 = Utils.random.nextGaussian() * 0.2F;
            double d4 = Utils.random.nextGaussian() * 0.2F;
            double d5 = Utils.random.nextGaussian() * 0.2F;
            level.addParticle(blockparticleoption, d0, d1, d2, d3, d4, d5);
        }
        for (int j = 0; (float) j < (float) 750 / 1.5F; j+=2) {
            double d6 = vec3.x + 2.5 * Math.cos((double) j) + Utils.random.nextGaussian() / 2.0;
            double d7 = vec3.y;
            double d8 = vec3.z + 2.5 * Math.sin((double) j) + Utils.random.nextGaussian() / 2.0;
            double d9 = Utils.random.nextGaussian() * 0.05F;
            double d10 = Utils.random.nextGaussian() * 0.05F;
            double d11 = Utils.random.nextGaussian() * 0.05F;
            level.addParticle(blockparticleoption, d6, d7, d8, d9, d10, d11);
        }
    }

}
