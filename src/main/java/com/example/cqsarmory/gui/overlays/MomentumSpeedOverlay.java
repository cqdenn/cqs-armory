package com.example.cqsarmory.gui.overlays;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.config.ClientConfigs;
import com.example.cqsarmory.data.AbilityData;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.player.Player;

public class MomentumSpeedOverlay extends BarOverlay {
    public MomentumSpeedOverlay() {
        super(CqsArmory.id("textures/gui/speed_stacks_bar.png"), ChatFormatting.DARK_AQUA.getColor(),
                ClientConfigs.MOMENTUM_SPEED_DISPLAY, ClientConfigs.MOMENTUM_SPEED_ANCHOR,
                ClientConfigs.MOMENTUM_SPEED_X_OFFSET, ClientConfigs.MOMENTUM_SPEED_Y_OFFSET,
                ClientConfigs.MOMENTUM_SPEED_TEXT_VISIBLE,
                ClientConfigs.MOMENTUM_SPEED_TEXT_X_OFFSET, ClientConfigs.MOMENTUM_SPEED_TEXT_Y_OFFSET);
    }

    @Override
    protected boolean shouldShowContextually(Player player) {
        return AbilityData.get(player).momentumOrbEffects.speedStacks != 0;
    }

    @Override
    protected int getValue(Player player) {
        return AbilityData.get(player).momentumOrbEffects.speedStacks;
    }

    @Override
    protected int getMaxValue(Player player) {
        return 10;
    }
}
