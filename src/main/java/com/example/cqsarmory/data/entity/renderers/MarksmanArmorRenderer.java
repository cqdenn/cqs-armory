package com.example.cqsarmory.data.entity.renderers;

import com.example.cqsarmory.items.armor.MarksmanArmorItem;
import com.example.cqsarmory.models.MarksmanArmorModel;
import io.redspace.ironsspellbooks.entity.armor.GenericCustomArmorRenderer;
import io.redspace.ironsspellbooks.item.armor.IArmorCapeProvider;
import io.redspace.ironsspellbooks.registries.DataAttachmentRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

public class MarksmanArmorRenderer extends GenericCustomArmorRenderer<MarksmanArmorItem> {
    private GeoBone cape;
    private GeoBone capeLower;

    public MarksmanArmorRenderer() {
        super(new MarksmanArmorModel());
    }

    @Override
    protected void grabRelevantBones(BakedGeoModel bakedModel) {
        if (this.lastModel != bakedModel) {
            this.cape = this.model.getBone("cape").orElse(null);
            this.capeLower = this.model.getBone("cape_lower").orElse(null);
        }
        super.grabRelevantBones(bakedModel);
    }

    @Override
    protected void applyBaseTransformations(HumanoidModel<?> baseModel) {
        super.applyBaseTransformations(baseModel);
        if (this.cape == null || this.capeLower == null || !(this.currentEntity instanceof LivingEntity wearer)) {
            return;
        }
        IArmorCapeProvider.CapeData capeData = wearer.getData(DataAttachmentRegistry.CAPE_DATA);
        if (capeData.lastTick != wearer.tickCount) {
            capeData.moveCloak(wearer);
            capeData.lastTick = wearer.tickCount;
        }

        // The angles ArmorCapeLayer gives Iron's Spellbooks' cape.
        double trailX = Mth.lerp((double) this.partialTick, capeData.xCloakO, capeData.xCloak) - Mth.lerp((double) this.partialTick, wearer.xo, wearer.getX());
        double trailY = Mth.lerp((double) this.partialTick, capeData.yCloakO, capeData.yCloak) - Mth.lerp((double) this.partialTick, wearer.yo, wearer.getY());
        double trailZ = Mth.lerp((double) this.partialTick, capeData.zCloakO, capeData.zCloak) - Mth.lerp((double) this.partialTick, wearer.zo, wearer.getZ());
        float bodyYaw = Mth.rotLerp(this.partialTick, wearer.yBodyRotO, wearer.yBodyRot) * Mth.DEG_TO_RAD;
        double facingX = Mth.sin(bodyYaw);
        double facingZ = -Mth.cos(bodyYaw);
        float rise = Mth.clamp((float) trailY * 10.0F, -6.0F, 32.0F);
        float drag = Mth.clamp((float) (trailX * facingX + trailZ * facingZ) * 100.0F, 0.0F, 150.0F);
        float sideways = Mth.clamp((float) (trailX * facingZ - trailZ * facingX) * 100.0F, -20.0F, 20.0F);
        float bob = Mth.lerp(this.partialTick, capeData.oBob, capeData.bob);
        rise += Mth.sin(Mth.lerp(this.partialTick, wearer.walkDistO, wearer.walkDist) * 6.0F) * 32.0F * bob;
        if (wearer.isCrouching()) {
            rise += 25.0F;
        }

        float lift = drag / 2.0F + rise;
        float roll = sideways / 2.0F;
        float yaw = -roll;
        // A GeoBone's X and Y turns are the negated ModelPart angles, as in RenderUtil.matchModelPartRot.
        this.cape.updateRotation(-(6.0F + lift) * Mth.DEG_TO_RAD, -yaw * Mth.DEG_TO_RAD, roll * Mth.DEG_TO_RAD);
        this.capeLower.setRotX(-lift / 4.0F * Mth.DEG_TO_RAD);
    }
}
