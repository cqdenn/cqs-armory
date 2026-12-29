package com.example.cqsarmory.gui.overlays;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.config.ClientConfigs;
import com.example.cqsarmory.data.AbilityData;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.player.Player;

public class MomentumDamageOverlay extends BarOverlay {
    public MomentumDamageOverlay() {
        super(CqsArmory.id("textures/gui/damage_stacks_bar.png"), ChatFormatting.DARK_GREEN.getColor(),
                ClientConfigs.MOMENTUM_DAMAGE_DISPLAY, ClientConfigs.MOMENTUM_DAMAGE_ANCHOR,
                ClientConfigs.MOMENTUM_DAMAGE_X_OFFSET, ClientConfigs.MOMENTUM_DAMAGE_Y_OFFSET,
                ClientConfigs.MOMENTUM_DAMAGE_TEXT_VISIBLE,
                ClientConfigs.MOMENTUM_DAMAGE_TEXT_X_OFFSET, ClientConfigs.MOMENTUM_DAMAGE_TEXT_Y_OFFSET);
    }

    @Override
    protected boolean shouldShowContextually(Player player) {
        return AbilityData.get(player).momentumOrbEffects.arrowDamageStacks != 0;
    }

    @Override
    protected int getValue(Player player) {
        return AbilityData.get(player).momentumOrbEffects.arrowDamageStacks;
    }

    @Override
    protected int getMaxValue(Player player) {
        return 10;
    }
}
