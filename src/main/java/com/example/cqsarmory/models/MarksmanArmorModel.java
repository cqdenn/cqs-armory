package com.example.cqsarmory.models;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.items.armor.MarksmanArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedItemGeoModel;

public class MarksmanArmorModel extends DefaultedItemGeoModel<MarksmanArmorItem> {
    public MarksmanArmorModel() {
        super(CqsArmory.id("marksman_armor"));
    }

    @Override
    public ResourceLocation getModelResource(MarksmanArmorItem item) {
        return CqsArmory.id("geo/marksman_armor.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(MarksmanArmorItem item) {
        return CqsArmory.id("textures/models/armor/marksman.png");
    }
}
