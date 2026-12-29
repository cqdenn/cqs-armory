package com.example.cqsarmory.gui.overlays;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.config.ClientConfigs;
import com.example.cqsarmory.config.ServerConfigs;
import com.example.cqsarmory.data.AbilityData;
import com.example.cqsarmory.registry.AttributeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ShieldItem;

public class BlockStrengthBarOverlay extends BarOverlay {
    public BlockStrengthBarOverlay() {
        super(CqsArmory.id("textures/gui/block_strength_bar.png"), ChatFormatting.GOLD.getColor(),
                ClientConfigs.BLOCK_STRENGTH_BAR_DISPLAY, ClientConfigs.BLOCK_STRENGTH_BAR_ANCHOR,
                ClientConfigs.BLOCK_STRENGTH_BAR_X_OFFSET, ClientConfigs.BLOCK_STRENGTH_BAR_Y_OFFSET,
                ClientConfigs.BLOCK_STRENGTH_BAR_TEXT_VISIBLE,
                ClientConfigs.BLOCK_STRENGTH_TEXT_X_OFFSET, ClientConfigs.BLOCK_STRENGTH_TEXT_Y_OFFSET);
    }

    @Override
    public boolean shouldShow(Player player) {
        return !ServerConfigs.DISABLE_SHIELD_CHANGES.get() && super.shouldShow(player);
    }

    @Override
    protected boolean shouldShowContextually(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof ShieldItem;
    }

    @Override
    protected int getValue(Player player) {
        double remainingStrength = player.getAttributeValue(AttributeRegistry.BLOCK_STRENGTH) - AbilityData.get(player).currentShieldDamage;
        return Mth.ceil(Math.max(remainingStrength, 0));
    }

    @Override
    protected int getMaxValue(Player player) {
        return Mth.ceil(player.getAttributeValue(AttributeRegistry.BLOCK_STRENGTH));
    }
}
