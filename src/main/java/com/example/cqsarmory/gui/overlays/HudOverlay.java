package com.example.cqsarmory.gui.overlays;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec.ConfigValue;

public abstract class HudOverlay {
    public enum Anchor {
        Hunger,
        XP,
        Center,
        TopLeft,
        TopRight,
        BottomLeft,
        BottomRight
    }

    public enum Display {
        Never,
        Always,
        Contextual
    }

    protected static final int CHAR_WIDTH = 6;

    private final ConfigValue<Display> display;
    private final ConfigValue<Anchor> anchor;
    private final ConfigValue<Integer> xOffset;
    private final ConfigValue<Integer> yOffset;
    private final ConfigValue<Boolean> textVisible;
    private final ConfigValue<Integer> textXOffset;
    private final ConfigValue<Integer> textYOffset;

    protected HudOverlay(ConfigValue<Display> display, ConfigValue<Anchor> anchor,
                         ConfigValue<Integer> xOffset, ConfigValue<Integer> yOffset,
                         ConfigValue<Boolean> textVisible,
                         ConfigValue<Integer> textXOffset, ConfigValue<Integer> textYOffset) {
        this.display = display;
        this.anchor = anchor;
        this.xOffset = xOffset;
        this.yOffset = yOffset;
        this.textVisible = textVisible;
        this.textXOffset = textXOffset;
        this.textYOffset = textYOffset;
    }

    public boolean shouldShow(Player player) {
        return switch (display.get()) {
            case Never -> false;
            case Always -> true;
            case Contextual -> shouldShowContextually(player);
        };
    }

    protected abstract boolean shouldShowContextually(Player player);

    public abstract int getWidth();

    public abstract int getHeight();

    public abstract void render(GuiGraphics guiHelper, Player player, int x, int y);

    public Anchor getAnchor() {
        return anchor.get();
    }

    public int getXOffset() {
        return xOffset.get();
    }

    public int getYOffset() {
        return yOffset.get();
    }

    protected boolean isTextVisible() {
        return textVisible.get();
    }

    protected int getTextXOffset() {
        return textXOffset.get();
    }

    protected int getTextYOffset() {
        return textYOffset.get();
    }
}
