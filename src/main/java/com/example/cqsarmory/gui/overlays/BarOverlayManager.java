package com.example.cqsarmory.gui.overlays;

import com.example.cqsarmory.gui.overlays.HudOverlay.Anchor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BarOverlayManager implements LayeredDraw.Layer {
    // Mage AOE is last so that no overlay covers the key prompt above its bar.
    private static final List<HudOverlay> OVERLAYS = List.of(
            new MomentumBarOverlay(),
            new RageBarOverlay(),
            new BlockStrengthBarOverlay(),
            new MomentumSpeedOverlay(),
            new MomentumDamageOverlay(),
            new QuiverArrowOverlay(),
            new ElementalStacksOverlay(),
            new SummonersStacksOverlay(),
            new MageAOEBarOverlay()
    );

    private static final int ROW_HEIGHT = 20;
    private static final int VANILLA_ROW_HEIGHT = 10;
    private static final int CENTER_COLUMNS = 2;
    private static final int CENTER_COLUMN_GAP = 22;
    private static final int CENTER_BOTTOM_MARGIN = 6;
    private static final int CORNER_GAP = 4;
    private static final int SCREEN_BORDER_MARGIN = 20;
    private static final int HUNGER_BAR_OFFSET = 50;

    private record Group(Anchor anchor, int xOffset, int yOffset) {
    }

    @Override
    public void render(GuiGraphics guiHelper, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (minecraft.options.hideGui || player.isSpectator()) {
            return;
        }

        Map<Group, List<HudOverlay>> groups = groupShownOverlays(player);

        Gui gui = minecraft.gui;
        int hungerHeight = gui.rightHeight;
        List<HudOverlay> hungerOverlays = groups.get(new Group(Anchor.Hunger, 0, 0));
        if (hungerOverlays != null) {
            gui.rightHeight += VANILLA_ROW_HEIGHT + ROW_HEIGHT * (hungerOverlays.size() - 1);
        }

        groups.forEach((group, overlays) -> {
            guiHelper.pose().pushPose();
            guiHelper.pose().translate(group.xOffset(), -group.yOffset(), 0);
            switch (group.anchor()) {
                case Hunger -> renderAtHunger(guiHelper, player, overlays, hungerHeight);
                case XP -> renderAtXP(guiHelper, player, overlays);
                case Center -> renderAtCenter(guiHelper, player, overlays, Math.max(gui.leftHeight, gui.rightHeight));
                default -> renderAtCorner(guiHelper, player, overlays, group.anchor());
            }
            guiHelper.pose().popPose();
        });
    }

    private static Map<Group, List<HudOverlay>> groupShownOverlays(LocalPlayer player) {
        Map<Group, List<HudOverlay>> groups = new LinkedHashMap<>();
        for (HudOverlay overlay : OVERLAYS) {
            if (!overlay.shouldShow(player)) {
                continue;
            }
            Group group = new Group(overlay.getAnchor(), overlay.getXOffset(), overlay.getYOffset());
            if (group.anchor() == Anchor.XP && (!(overlay instanceof BarOverlay) || groups.containsKey(group))) {
                group = new Group(Anchor.Center, group.xOffset(), group.yOffset());
            }
            groups.computeIfAbsent(group, key -> new ArrayList<>()).add(overlay);
        }
        return groups;
    }

    private static void renderAtHunger(GuiGraphics guiHelper, LocalPlayer player, List<HudOverlay> overlays, int hungerHeight) {
        int rowY = guiHelper.guiHeight() - hungerHeight + 2;
        for (HudOverlay overlay : overlays) {
            int x = guiHelper.guiWidth() / 2 - overlay.getWidth() / 2 + HUNGER_BAR_OFFSET;
            overlay.render(guiHelper, player, x, rowY - overlay.getHeight() / 2);
            rowY -= ROW_HEIGHT;
        }
    }

    private static void renderAtXP(GuiGraphics guiHelper, LocalPlayer player, List<HudOverlay> overlays) {
        boolean isChargingHorseJump = player.getJumpRidingScale() > 0;
        if (!isChargingHorseJump) {
            BarOverlay bar = (BarOverlay) overlays.getFirst();
            bar.renderAtXP(guiHelper, player, guiHelper.guiWidth() / 2 - 94, guiHelper.guiHeight() - 36);
        }
    }

    private static void renderAtCenter(GuiGraphics guiHelper, LocalPlayer player, List<HudOverlay> overlays, int statusBarsHeight) {
        int rowBottom = guiHelper.guiHeight() - statusBarsHeight - CENTER_BOTTOM_MARGIN;
        for (int i = 0; i < overlays.size(); i += CENTER_COLUMNS) {
            List<HudOverlay> row = overlays.subList(i, Math.min(i + CENTER_COLUMNS, overlays.size()));
            int rowWidth = CENTER_COLUMN_GAP * (row.size() - 1);
            for (HudOverlay overlay : row) {
                rowWidth += overlay.getWidth();
            }

            int x = guiHelper.guiWidth() / 2 - rowWidth / 2;
            for (HudOverlay overlay : row) {
                overlay.render(guiHelper, player, x, rowBottom - overlay.getHeight());
                x += overlay.getWidth() + CENTER_COLUMN_GAP;
            }
            rowBottom -= ROW_HEIGHT;
        }
    }

    private static void renderAtCorner(GuiGraphics guiHelper, LocalPlayer player, List<HudOverlay> overlays, Anchor corner) {
        boolean isLeft = corner == Anchor.TopLeft || corner == Anchor.BottomLeft;
        boolean isTop = corner == Anchor.TopLeft || corner == Anchor.TopRight;
        int distanceFromEdge = SCREEN_BORDER_MARGIN;
        for (HudOverlay overlay : overlays) {
            int x = isLeft ? SCREEN_BORDER_MARGIN : guiHelper.guiWidth() - SCREEN_BORDER_MARGIN - overlay.getWidth();
            int y = isTop ? distanceFromEdge : guiHelper.guiHeight() - distanceFromEdge - overlay.getHeight();
            overlay.render(guiHelper, player, x, y);
            distanceFromEdge += overlay.getHeight() + CORNER_GAP;
        }
    }
}
