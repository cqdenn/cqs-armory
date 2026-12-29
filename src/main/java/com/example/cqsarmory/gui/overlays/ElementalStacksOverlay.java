package com.example.cqsarmory.gui.overlays;

import com.example.cqsarmory.config.ClientConfigs;
import com.example.cqsarmory.data.AbilityData;
import io.redspace.ironsspellbooks.IronsSpellbooks;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public class ElementalStacksOverlay extends CountOverlay {
    public ElementalStacksOverlay() {
        super(ClientConfigs.ELEMENTAL_STACKS_DISPLAY, ClientConfigs.ELEMENTAL_STACKS_ANCHOR,
                ClientConfigs.ELEMENTAL_STACKS_X_OFFSET, ClientConfigs.ELEMENTAL_STACKS_Y_OFFSET,
                ClientConfigs.ELEMENTAL_STACKS_TEXT_VISIBLE,
                ClientConfigs.ELEMENTAL_STACKS_TEXT_X_OFFSET, ClientConfigs.ELEMENTAL_STACKS_TEXT_Y_OFFSET);
    }

    @Override
    protected boolean shouldShowContextually(Player player) {
        AbilityData.ElementalistStacks stacks = AbilityData.get(player).elementalistStacks;
        return stacks.lightningStacks > 0 || stacks.fireStacks > 0 || stacks.iceStacks > 0;
    }

    @Override
    protected ResourceLocation getTexture(Player player) {
        AbilityData.ElementalistStacks stacks = AbilityData.get(player).elementalistStacks;
        if (stacks.iceStacks > 0) {
            return IronsSpellbooks.id("textures/gui/spell_icons/ice_tomb.png");
        } else if (stacks.lightningStacks > 0) {
            return IronsSpellbooks.id("textures/gui/spell_icons/lightning_bolt.png");
        } else {
            return IronsSpellbooks.id("textures/gui/spell_icons/fireball.png");
        }
    }

    @Override
    protected int getTextColor(Player player) {
        AbilityData.ElementalistStacks stacks = AbilityData.get(player).elementalistStacks;
        if (stacks.iceStacks > 0) {
            return ChatFormatting.AQUA.getColor();
        } else if (stacks.lightningStacks > 0) {
            return ChatFormatting.DARK_BLUE.getColor();
        } else {
            return ChatFormatting.RED.getColor();
        }
    }

    @Override
    protected int getCount(Player player) {
        AbilityData.ElementalistStacks stacks = AbilityData.get(player).elementalistStacks;
        if (stacks.iceStacks > 0) {
            return stacks.iceStacks;
        } else if (stacks.lightningStacks > 0) {
            return stacks.lightningStacks;
        } else {
            return stacks.fireStacks;
        }
    }
}
