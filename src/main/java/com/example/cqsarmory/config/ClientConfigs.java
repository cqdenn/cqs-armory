package com.example.cqsarmory.config;

import com.example.cqsarmory.gui.overlays.HudOverlay;
import net.neoforged.neoforge.common.ModConfigSpec;

public class ClientConfigs {

    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.ConfigValue<HudOverlay.Anchor> RAGE_BAR_ANCHOR;
    public static final ModConfigSpec.ConfigValue<HudOverlay.Display> RAGE_BAR_DISPLAY;
    public static final ModConfigSpec.ConfigValue<Integer> RAGE_BAR_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> RAGE_BAR_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> RAGE_TEXT_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> RAGE_TEXT_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Boolean> RAGE_BAR_TEXT_VISIBLE;

    public static final ModConfigSpec.ConfigValue<HudOverlay.Anchor> MOMENTUM_BAR_ANCHOR;
    public static final ModConfigSpec.ConfigValue<HudOverlay.Display> MOMENTUM_BAR_DISPLAY;
    public static final ModConfigSpec.ConfigValue<Integer> MOMENTUM_BAR_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> MOMENTUM_BAR_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> MOMENTUM_TEXT_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> MOMENTUM_TEXT_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Boolean> MOMENTUM_BAR_TEXT_VISIBLE;

    public static final ModConfigSpec.ConfigValue<HudOverlay.Anchor> MAGE_AOE_BAR_ANCHOR;
    public static final ModConfigSpec.ConfigValue<HudOverlay.Display> MAGE_AOE_BAR_DISPLAY;
    public static final ModConfigSpec.ConfigValue<Integer> MAGE_AOE_BAR_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> MAGE_AOE_BAR_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> MAGE_AOE_TEXT_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> MAGE_AOE_TEXT_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Boolean> MAGE_AOE_BAR_TEXT_VISIBLE;

    public static final ModConfigSpec.ConfigValue<HudOverlay.Anchor> BLOCK_STRENGTH_BAR_ANCHOR;
    public static final ModConfigSpec.ConfigValue<HudOverlay.Display> BLOCK_STRENGTH_BAR_DISPLAY;
    public static final ModConfigSpec.ConfigValue<Integer> BLOCK_STRENGTH_BAR_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> BLOCK_STRENGTH_BAR_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> BLOCK_STRENGTH_TEXT_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> BLOCK_STRENGTH_TEXT_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Boolean> BLOCK_STRENGTH_BAR_TEXT_VISIBLE;

    public static final ModConfigSpec.ConfigValue<HudOverlay.Anchor> QUIVER_ARROWS_ANCHOR;
    public static final ModConfigSpec.ConfigValue<HudOverlay.Display> QUIVER_ARROWS_DISPLAY;
    public static final ModConfigSpec.ConfigValue<Integer> QUIVER_ARROWS_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> QUIVER_ARROWS_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> QUIVER_ARROWS_TEXT_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> QUIVER_ARROWS_TEXT_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Boolean> QUIVER_ARROWS_TEXT_VISIBLE;

    public static final ModConfigSpec.ConfigValue<HudOverlay.Anchor> ELEMENTAL_STACKS_ANCHOR;
    public static final ModConfigSpec.ConfigValue<HudOverlay.Display> ELEMENTAL_STACKS_DISPLAY;
    public static final ModConfigSpec.ConfigValue<Integer> ELEMENTAL_STACKS_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> ELEMENTAL_STACKS_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> ELEMENTAL_STACKS_TEXT_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> ELEMENTAL_STACKS_TEXT_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Boolean> ELEMENTAL_STACKS_TEXT_VISIBLE;

    public static final ModConfigSpec.ConfigValue<HudOverlay.Anchor> SUMMONER_STACKS_ANCHOR;
    public static final ModConfigSpec.ConfigValue<HudOverlay.Display> SUMMONER_STACKS_DISPLAY;
    public static final ModConfigSpec.ConfigValue<Integer> SUMMONER_STACKS_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> SUMMONER_STACKS_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> SUMMONER_STACKS_TEXT_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> SUMMONER_STACKS_TEXT_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Boolean> SUMMONER_STACKS_TEXT_VISIBLE;

    public static final ModConfigSpec.ConfigValue<HudOverlay.Anchor> MOMENTUM_SPEED_ANCHOR;
    public static final ModConfigSpec.ConfigValue<HudOverlay.Display> MOMENTUM_SPEED_DISPLAY;
    public static final ModConfigSpec.ConfigValue<Integer> MOMENTUM_SPEED_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> MOMENTUM_SPEED_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> MOMENTUM_SPEED_TEXT_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> MOMENTUM_SPEED_TEXT_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Boolean> MOMENTUM_SPEED_TEXT_VISIBLE;

    public static final ModConfigSpec.ConfigValue<HudOverlay.Anchor> MOMENTUM_DAMAGE_ANCHOR;
    public static final ModConfigSpec.ConfigValue<HudOverlay.Display> MOMENTUM_DAMAGE_DISPLAY;
    public static final ModConfigSpec.ConfigValue<Integer> MOMENTUM_DAMAGE_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> MOMENTUM_DAMAGE_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> MOMENTUM_DAMAGE_TEXT_X_OFFSET;
    public static final ModConfigSpec.ConfigValue<Integer> MOMENTUM_DAMAGE_TEXT_Y_OFFSET;
    public static final ModConfigSpec.ConfigValue<Boolean> MOMENTUM_DAMAGE_TEXT_VISIBLE;

    public static final ModConfigSpec SPEC;

    static {
        BUILDER.comment("It is recommended to keep the default UI settings.");
        BUILDER.push("UI");
        BUILDER.push("RageBar");
        BUILDER.comment("By default (Contextual), the rage bar only appears when you are above 0 rage.");
        RAGE_BAR_DISPLAY = BUILDER.defineEnum("rageBarDisplay", HudOverlay.Display.Contextual);
        BUILDER.comment("Used to adjust rage bar's position (11 is one full hunger bar up).");
        RAGE_BAR_X_OFFSET = BUILDER.define("rageBarXOffset", 0);
        RAGE_BAR_Y_OFFSET = BUILDER.define("rageBarYOffset", 0);
        RAGE_BAR_TEXT_VISIBLE = BUILDER.define("rageBarTextVisible", true);
        RAGE_BAR_ANCHOR = BUILDER.defineEnum("rageBarAnchor", HudOverlay.Anchor.Center);
        RAGE_TEXT_X_OFFSET = BUILDER.define("rageTextXOffset", 0);
        RAGE_TEXT_Y_OFFSET = BUILDER.define("rageTextYOffset", 0);
        BUILDER.pop();

        BUILDER.push("MomentumBar");
        BUILDER.comment("By default (Contextual), the momentum bar only appears when you are above 0 momentum.");
        MOMENTUM_BAR_DISPLAY = BUILDER.defineEnum("momentumBarDisplay", HudOverlay.Display.Contextual);
        BUILDER.comment("Used to adjust momentum bar's position (11 is one full hunger bar up).");
        MOMENTUM_BAR_X_OFFSET = BUILDER.define("momentumBarXOffset", 0);
        MOMENTUM_BAR_Y_OFFSET = BUILDER.define("momentumBarYOffset", 0);
        MOMENTUM_BAR_TEXT_VISIBLE = BUILDER.define("momentumBarTextVisible", true);
        MOMENTUM_BAR_ANCHOR = BUILDER.defineEnum("momentumBarAnchor", HudOverlay.Anchor.Center);
        MOMENTUM_TEXT_X_OFFSET = BUILDER.define("momentumTextXOffset", 0);
        MOMENTUM_TEXT_Y_OFFSET = BUILDER.define("momentumTextYOffset", 0);
        BUILDER.pop();

        BUILDER.push("MageAOEBar");
        BUILDER.comment("By default (Contextual), the mage aoe bar only appears when you are above 0 mana towards your next mage aoe.");
        MAGE_AOE_BAR_DISPLAY = BUILDER.defineEnum("mageAOEBarDisplay", HudOverlay.Display.Contextual);
        BUILDER.comment("Used to adjust mage aoe bar's position (11 is one full hunger bar up).");
        MAGE_AOE_BAR_X_OFFSET = BUILDER.define("mageAOEBarXOffset", 0);
        MAGE_AOE_BAR_Y_OFFSET = BUILDER.define("mageAOEBarYOffset", 0);
        MAGE_AOE_BAR_TEXT_VISIBLE = BUILDER.define("mageAOEBarTextVisible", true);
        MAGE_AOE_BAR_ANCHOR = BUILDER.defineEnum("mageAOEBarAnchor", HudOverlay.Anchor.Center);
        MAGE_AOE_TEXT_X_OFFSET = BUILDER.define("mageAOETextXOffset", 0);
        MAGE_AOE_TEXT_Y_OFFSET = BUILDER.define("mageAOETextYOffset", 0);
        BUILDER.pop();

        BUILDER.push("BlockStrengthBar");
        BUILDER.comment("By default (Contextual), the block strength bar only appears when you are using a shield.");
        BLOCK_STRENGTH_BAR_DISPLAY = BUILDER.defineEnum("blockStrengthBarDisplay", HudOverlay.Display.Contextual);
        BUILDER.comment("Used to adjust block strength bar's position (11 is one full hunger bar up).");
        BLOCK_STRENGTH_BAR_X_OFFSET = BUILDER.define("blockStrengthBarXOffset", 0);
        BLOCK_STRENGTH_BAR_Y_OFFSET = BUILDER.define("blockStrengthBarYOffset", 0);
        BLOCK_STRENGTH_BAR_TEXT_VISIBLE = BUILDER.define("blockStrengthBarTextVisible", true);
        BLOCK_STRENGTH_BAR_ANCHOR = BUILDER.defineEnum("blockStrengthBarAnchor", HudOverlay.Anchor.Center);
        BLOCK_STRENGTH_TEXT_X_OFFSET = BUILDER.define("blockStrengthTextXOffset", 0);
        BLOCK_STRENGTH_TEXT_Y_OFFSET = BUILDER.define("blockStrengthTextYOffset", 0);
        BUILDER.pop();

        BUILDER.push("QuiverArrows");
        BUILDER.comment("By default (Contextual), the arrow count only appears when you have a quiver equipped.");
        QUIVER_ARROWS_DISPLAY = BUILDER.defineEnum("quiverArrowDisplay", HudOverlay.Display.Contextual);
        BUILDER.comment("Used to adjust arrows position (11 is one full hunger bar up).");
        QUIVER_ARROWS_X_OFFSET = BUILDER.define("quiverArrowXOffset", 0);
        QUIVER_ARROWS_Y_OFFSET = BUILDER.define("quiverArrowYOffset", 0);
        QUIVER_ARROWS_TEXT_VISIBLE = BUILDER.define("quiverArrowTextVisible", true);
        QUIVER_ARROWS_ANCHOR = BUILDER.defineEnum("quiverArrowAnchor", HudOverlay.Anchor.BottomLeft);
        QUIVER_ARROWS_TEXT_X_OFFSET = BUILDER.define("quiverArrowTextXOffset", 0);
        QUIVER_ARROWS_TEXT_Y_OFFSET = BUILDER.define("quiverArrowTextYOffset", 0);
        BUILDER.pop();

        BUILDER.push("ElementalStacks");
        BUILDER.comment("By default (Contextual), the stacks only appear when your stacks are > 0.");
        ELEMENTAL_STACKS_DISPLAY = BUILDER.defineEnum("elementalStacksDisplay", HudOverlay.Display.Contextual);
        BUILDER.comment("Used to adjust stacks position (11 is one full hunger bar up).");
        ELEMENTAL_STACKS_X_OFFSET = BUILDER.define("elementalStacksXOffset", 0);
        ELEMENTAL_STACKS_Y_OFFSET = BUILDER.define("elementalStacksYOffset", 0);
        ELEMENTAL_STACKS_TEXT_VISIBLE = BUILDER.define("elementalStacksTextVisible", true);
        ELEMENTAL_STACKS_ANCHOR = BUILDER.defineEnum("elementalStacksAnchor", HudOverlay.Anchor.BottomLeft);
        ELEMENTAL_STACKS_TEXT_X_OFFSET = BUILDER.define("elementalStacksTextXOffset", 0);
        ELEMENTAL_STACKS_TEXT_Y_OFFSET = BUILDER.define("elementalStacksTextYOffset", 0);
        BUILDER.pop();

        BUILDER.push("SummonersStacks");
        BUILDER.comment("By default (Contextual), the stacks only appear when your stacks are > 0.");
        SUMMONER_STACKS_DISPLAY = BUILDER.defineEnum("summonerStacksDisplay", HudOverlay.Display.Contextual);
        BUILDER.comment("Used to adjust stacks position (11 is one full hunger bar up).");
        SUMMONER_STACKS_X_OFFSET = BUILDER.define("summonerStacksXOffset", 0);
        SUMMONER_STACKS_Y_OFFSET = BUILDER.define("summonerStacksYOffset", 0);
        SUMMONER_STACKS_TEXT_VISIBLE = BUILDER.define("summonerStacksTextVisible", true);
        SUMMONER_STACKS_ANCHOR = BUILDER.defineEnum("summonerStacksAnchor", HudOverlay.Anchor.BottomLeft);
        SUMMONER_STACKS_TEXT_X_OFFSET = BUILDER.define("summonerStacksTextXOffset", 0);
        SUMMONER_STACKS_TEXT_Y_OFFSET = BUILDER.define("summonerStacksTextYOffset", 0);
        BUILDER.pop();

        BUILDER.push("MomentumSpeed");
        BUILDER.comment("By default (Contextual), the momentum speed only appears when you are above 0 speed.");
        MOMENTUM_SPEED_DISPLAY = BUILDER.defineEnum("momentumSpeedDisplay", HudOverlay.Display.Contextual);
        BUILDER.comment("Used to adjust momentum speed position (11 is one full hunger bar up).");
        MOMENTUM_SPEED_X_OFFSET = BUILDER.define("momentumSpeedXOffset", 0);
        MOMENTUM_SPEED_Y_OFFSET = BUILDER.define("momentumSpeedYOffset", 0);
        MOMENTUM_SPEED_TEXT_VISIBLE = BUILDER.define("momentumSpeedTextVisible", true);
        MOMENTUM_SPEED_ANCHOR = BUILDER.defineEnum("momentumSpeedAnchor", HudOverlay.Anchor.BottomRight);
        MOMENTUM_SPEED_TEXT_X_OFFSET = BUILDER.define("momentumSpeedTextXOffset", 0);
        MOMENTUM_SPEED_TEXT_Y_OFFSET = BUILDER.define("momentumSpeedTextYOffset", 0);
        BUILDER.pop();

        BUILDER.push("MomentumDamage");
        BUILDER.comment("By default (Contextual), the momentum damage only appears when you are above 0 damage.");
        MOMENTUM_DAMAGE_DISPLAY = BUILDER.defineEnum("momentumDamageDisplay", HudOverlay.Display.Contextual);
        BUILDER.comment("Used to adjust momentum damage position (11 is one full hunger bar up).");
        MOMENTUM_DAMAGE_X_OFFSET = BUILDER.define("momentumDamageXOffset", 0);
        MOMENTUM_DAMAGE_Y_OFFSET = BUILDER.define("momentumDamageYOffset", 0);
        MOMENTUM_DAMAGE_TEXT_VISIBLE = BUILDER.define("momentumDamageTextVisible", true);
        MOMENTUM_DAMAGE_ANCHOR = BUILDER.defineEnum("momentumDamageAnchor", HudOverlay.Anchor.BottomRight);
        MOMENTUM_DAMAGE_TEXT_X_OFFSET = BUILDER.define("momentumDamageTextXOffset", 0);
        MOMENTUM_DAMAGE_TEXT_Y_OFFSET = BUILDER.define("momentumDamageTextYOffset", 0);
        BUILDER.pop();

        SPEC = BUILDER.build();
    }

}
