package com.example.cqsarmory.data.entity.layers;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.living.WitherBeast;
import com.example.cqsarmory.data.entity.renderers.WitherBeastRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.List;

public class WitherBeastGlowLayer extends GeoRenderLayer<AbstractSpellCastingMob> {
    private static final RenderType EYES = glow("wither_beast_eyes");
    private static final RenderType SOUL_EYES = glow("wither_beast_soul_eyes");
    private static final List<RenderType> SOUL_RIBS = List.of(glow("wither_beast_soul_20"), glow("wither_beast_soul_40"),
            glow("wither_beast_soul_60"), glow("wither_beast_soul_80"), glow("wither_beast_soul_100"));
    private static final int CHARGE_PER_RIB_PAIR = 20;

    public WitherBeastGlowLayer(GeoRenderer<AbstractSpellCastingMob> renderer) {
        super(renderer);
    }

    static RenderType glow(String texture) {
        return RenderType.energySwirl(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "textures/entity/" + texture + ".png"), 0, 0);
    }

    @Override
    public void render(PoseStack poseStack, AbstractSpellCastingMob mob, BakedGeoModel model, @Nullable RenderType renderType, MultiBufferSource bufferSource,
                       @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        if (mob.isInvisible()) {
            return;
        }
        WitherBeast beast = (WitherBeast) mob;
        // it glows only in a soul throw, whatever his charge
        GeoBone heldRib = model.getBone(WitherBeastRenderer.HELD_RIB).orElseThrow();
        heldRib.setHidden(true);
        if (beast.isSoulPowered()) {
            this.draw(SOUL_RIBS.getLast(), poseStack, beast, model, bufferSource, partialTick);
            this.draw(SOUL_EYES, poseStack, beast, model, bufferSource, partialTick);
            GeoBone mechHead = model.getBone("mech_head").orElseThrow();
            mechHead.setHidden(true);
            this.draw(EYES, poseStack, beast, model, bufferSource, partialTick);
            mechHead.setHidden(false);
        } else {
            int litRibPairs = (int) (beast.getSoulCharge() / CHARGE_PER_RIB_PAIR);
            if (litRibPairs > 0) {
                this.draw(SOUL_RIBS.get(litRibPairs - 1), poseStack, beast, model, bufferSource, partialTick);
            }
            this.draw(EYES, poseStack, beast, model, bufferSource, partialTick);
        }
        heldRib.setHidden(false);
    }

    private void draw(RenderType glow, PoseStack poseStack, WitherBeast beast, BakedGeoModel model, MultiBufferSource bufferSource, float partialTick) {
        this.getRenderer().reRender(model, poseStack, bufferSource, beast, glow, bufferSource.getBuffer(glow), partialTick,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
    }
}
