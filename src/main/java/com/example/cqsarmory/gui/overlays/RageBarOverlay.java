package com.example.cqsarmory.gui.overlays;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.config.ClientConfigs;
import com.example.cqsarmory.data.AbilityData;
import com.example.cqsarmory.registry.AttributeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.player.Player;

public class RageBarOverlay extends BarOverlay {
    public RageBarOverlay() {
        super(CqsArmory.id("textures/gui/rage_bar.png"), ChatFormatting.DARK_RED.getColor(),
                ClientConfigs.RAGE_BAR_DISPLAY, ClientConfigs.RAGE_BAR_ANCHOR,
                ClientConfigs.RAGE_BAR_X_OFFSET, ClientConfigs.RAGE_BAR_Y_OFFSET,
                ClientConfigs.RAGE_BAR_TEXT_VISIBLE,
                ClientConfigs.RAGE_TEXT_X_OFFSET, ClientConfigs.RAGE_TEXT_Y_OFFSET);
    }

    @Override
    protected boolean shouldShowContextually(Player player) {
        return AbilityData.get(player).getRage() != 0;
    }

    @Override
    protected int getValue(Player player) {
        return (int) AbilityData.get(player).getRage();
    }

    @Override
    protected int getMaxValue(Player player) {
        return (int) player.getAttributeValue(AttributeRegistry.MAX_RAGE);
    }
}
