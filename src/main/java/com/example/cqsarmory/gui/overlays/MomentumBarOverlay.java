package com.example.cqsarmory.gui.overlays;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.config.ClientConfigs;
import com.example.cqsarmory.data.AbilityData;
import com.example.cqsarmory.registry.AttributeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.player.Player;

public class MomentumBarOverlay extends BarOverlay {
    public MomentumBarOverlay() {
        super(CqsArmory.id("textures/gui/momentum_bar.png"), ChatFormatting.GREEN.getColor(),
                ClientConfigs.MOMENTUM_BAR_DISPLAY, ClientConfigs.MOMENTUM_BAR_ANCHOR,
                ClientConfigs.MOMENTUM_BAR_X_OFFSET, ClientConfigs.MOMENTUM_BAR_Y_OFFSET,
                ClientConfigs.MOMENTUM_BAR_TEXT_VISIBLE,
                ClientConfigs.MOMENTUM_TEXT_X_OFFSET, ClientConfigs.MOMENTUM_TEXT_Y_OFFSET);
    }

    @Override
    protected boolean shouldShowContextually(Player player) {
        return AbilityData.get(player).getMomentum() != 0;
    }

    @Override
    protected int getValue(Player player) {
        return (int) AbilityData.get(player).getMomentum();
    }

    @Override
    protected int getMaxValue(Player player) {
        return (int) player.getAttributeValue(AttributeRegistry.MAX_MOMENTUM);
    }
}
