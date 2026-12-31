package com.example.cqsarmory.models;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.items.armor.ChampionArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ChampionArmorModel extends GeoModel<ChampionArmorItem> {
    @Override
    public ResourceLocation getModelResource(ChampionArmorItem item) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "geo/champion_armor.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(ChampionArmorItem item) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "textures/models/armor/champion.png");
    }

    @Override
    public ResourceLocation getAnimationResource(ChampionArmorItem item) {
        return null;
    }
}
