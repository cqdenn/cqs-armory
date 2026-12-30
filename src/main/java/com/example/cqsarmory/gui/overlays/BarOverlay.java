package com.example.cqsarmory.gui.overlays;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec.ConfigValue;

public abstract class BarOverlay extends HudOverlay {
    private static final int DEFAULT_IMAGE_WIDTH = 98;
    private static final int XP_IMAGE_WIDTH = 188;
    private static final int IMAGE_HEIGHT = 21;

    private final ResourceLocation texture;
    private final int textColor;

    protected BarOverlay(ResourceLocation texture, int textColor,
                         ConfigValue<Display> display, ConfigValue<Anchor> anchor,
                         ConfigValue<Integer> xOffset, ConfigValue<Integer> yOffset,
                         ConfigValue<Boolean> textVisible,
                         ConfigValue<Integer> textXOffset, ConfigValue<Integer> textYOffset) {
        super(display, anchor, xOffset, yOffset, textVisible, textXOffset, textYOffset);
        this.texture = texture;
        this.textColor = textColor;
    }

    protected abstract int getValue(Player player);

    protected abstract int getMaxValue(Player player);

    @Override
    public int getWidth() {
        return DEFAULT_IMAGE_WIDTH;
    }

    @Override
    public int getHeight() {
        return IMAGE_HEIGHT;
    }

    @Override
    public void render(GuiGraphics guiHelper, Player player, int x, int y) {
        renderBar(guiHelper, player, x, y, DEFAULT_IMAGE_WIDTH, 0, 0, 11);
    }

    public void renderAtXP(GuiGraphics guiHelper, Player player, int x, int y) {
        renderBar(guiHelper, player, x, y, XP_IMAGE_WIDTH, 68, 40, 3);
    }

    private void renderBar(GuiGraphics guiHelper, Player player, int x, int y, int imageWidth, int spriteX, int spriteY, int textOffsetY) {
        double fill = Math.min(getValue(player) / (double) getMaxValue(player), 1);
        guiHelper.blit(texture, x, y, spriteX, spriteY, imageWidth, IMAGE_HEIGHT);
        guiHelper.blit(texture, x, y, spriteX, spriteY + IMAGE_HEIGHT, (int) (imageWidth * fill), IMAGE_HEIGHT);

        if (isTextVisible()) {
            renderText(guiHelper, player, x, y + textOffsetY + getTextYOffset(), imageWidth);
        }
    }

    protected void renderText(GuiGraphics guiHelper, Player player, int barX, int textY, int imageWidth) {
        String value = String.valueOf(getValue(player));
        int textX = getTextXOffset() + barX + imageWidth / 2 - (int) ((value.length() + 0.5) * CHAR_WIDTH);
        guiHelper.drawString(Minecraft.getInstance().font, value + "/" + getMaxValue(player), textX, textY, textColor);
    }
}
