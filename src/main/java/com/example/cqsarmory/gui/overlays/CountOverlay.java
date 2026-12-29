package com.example.cqsarmory.gui.overlays;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec.ConfigValue;

public abstract class CountOverlay extends HudOverlay {
    private static final int IMAGE_SIZE = 16;

    protected CountOverlay(ConfigValue<Display> display, ConfigValue<Anchor> anchor,
                           ConfigValue<Integer> xOffset, ConfigValue<Integer> yOffset,
                           ConfigValue<Boolean> textVisible,
                           ConfigValue<Integer> textXOffset, ConfigValue<Integer> textYOffset) {
        super(display, anchor, xOffset, yOffset, textVisible, textXOffset, textYOffset);
    }

    protected abstract ResourceLocation getTexture(Player player);

    protected abstract int getTextColor(Player player);

    protected abstract int getCount(Player player);

    protected int getCountX() {
        return 12;
    }

    @Override
    public int getWidth() {
        return IMAGE_SIZE;
    }

    @Override
    public int getHeight() {
        return IMAGE_SIZE;
    }

    @Override
    public void render(GuiGraphics guiHelper, Player player, int x, int y) {
        guiHelper.blit(getTexture(player), x, y, 0, 0, IMAGE_SIZE, IMAGE_SIZE, IMAGE_SIZE, IMAGE_SIZE);

        if (isTextVisible()) {
            Font font = Minecraft.getInstance().font;
            String count = String.valueOf(getCount(player));
            int textX = getTextXOffset() + getCountX() + font.width(count) + x + IMAGE_SIZE / 2 - (int) ((count.length() + 0.5) * CHAR_WIDTH);
            guiHelper.drawString(font, count, textX, y + 11 + getTextYOffset(), getTextColor(player));
        }
    }
}
