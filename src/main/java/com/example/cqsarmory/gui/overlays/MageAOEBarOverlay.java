package com.example.cqsarmory.gui.overlays;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.config.ClientConfigs;
import com.example.cqsarmory.data.AbilityData;
import com.example.cqsarmory.events.KeyMappings;
import com.example.cqsarmory.registry.ItemRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

public class MageAOEBarOverlay extends BarOverlay {
    public MageAOEBarOverlay() {
        super(CqsArmory.id("textures/gui/mage_aoe_bar.png"), ChatFormatting.BLUE.getColor(),
                ClientConfigs.MAGE_AOE_BAR_DISPLAY, ClientConfigs.MAGE_AOE_BAR_ANCHOR,
                ClientConfigs.MAGE_AOE_BAR_X_OFFSET, ClientConfigs.MAGE_AOE_BAR_Y_OFFSET,
                ClientConfigs.MAGE_AOE_BAR_TEXT_VISIBLE,
                ClientConfigs.MAGE_AOE_TEXT_X_OFFSET, ClientConfigs.MAGE_AOE_TEXT_Y_OFFSET);
    }

    @Override
    protected boolean shouldShowContextually(Player player) {
        return AbilityData.get(player).manaSpentSinceLastAOE != 0;
    }

    @Override
    protected int getValue(Player player) {
        return (int) AbilityData.get(player).manaSpentSinceLastAOE;
    }

    @Override
    protected int getMaxValue(Player player) {
        return ItemRegistry.MANASAVER.get().isEquippedBy(player) ? 250 : 500;
    }

    @Override
    protected void renderText(GuiGraphics guiHelper, Player player, int barX, int textY, int imageWidth) {
        super.renderText(guiHelper, player, barX, textY, imageWidth);

        if (getValue(player) >= getMaxValue(player)) {
            String keybind = "[ " + KeyMappings.AOE_KEYMAP.getKey().getDisplayName().getString() + " ]";
            int keybindX = getTextXOffset() + barX + imageWidth / 2 - (int) (keybind.length() * CHAR_WIDTH * 0.5) + 4;
            ChatFormatting color = player.level().getGameTime() % 20 < 10 ? ChatFormatting.BLUE : ChatFormatting.AQUA;
            guiHelper.drawString(Minecraft.getInstance().font, keybind, keybindX, textY - 20, color.getColor());
        }
    }
}
