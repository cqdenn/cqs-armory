package com.example.cqsarmory.gui.overlays;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.config.ClientConfigs;
import com.example.cqsarmory.data.AbilityData;
import com.example.cqsarmory.utils.CQtils;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public class QuiverArrowOverlay extends CountOverlay {
    public QuiverArrowOverlay() {
        super(ClientConfigs.QUIVER_ARROWS_DISPLAY, ClientConfigs.QUIVER_ARROWS_ANCHOR,
                ClientConfigs.QUIVER_ARROWS_X_OFFSET, ClientConfigs.QUIVER_ARROWS_Y_OFFSET,
                ClientConfigs.QUIVER_ARROWS_TEXT_VISIBLE,
                ClientConfigs.QUIVER_ARROWS_TEXT_X_OFFSET, ClientConfigs.QUIVER_ARROWS_TEXT_Y_OFFSET);
    }

    @Override
    protected boolean shouldShowContextually(Player player) {
        return !CQtils.getPlayerCurioStack(player, "quiver").isEmpty();
    }

    @Override
    protected ResourceLocation getTexture(Player player) {
        return CqsArmory.id("textures/gui/quiver_arrow_overlay.png");
    }

    @Override
    protected int getTextColor(Player player) {
        return ChatFormatting.GRAY.getColor();
    }

    @Override
    protected int getCount(Player player) {
        return AbilityData.get(player).quiverArrowCount;
    }

    @Override
    protected int getCountX() {
        return 8;
    }
}
