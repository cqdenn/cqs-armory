package com.example.cqsarmory.gui.overlays;

import com.example.cqsarmory.config.ClientConfigs;
import com.example.cqsarmory.data.AbilityData;
import com.example.cqsarmory.registry.ItemRegistry;
import io.redspace.ironsspellbooks.IronsSpellbooks;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public class SummonersStacksOverlay extends CountOverlay {
    public SummonersStacksOverlay() {
        super(ClientConfigs.SUMMONER_STACKS_DISPLAY, ClientConfigs.SUMMONER_STACKS_ANCHOR,
                ClientConfigs.SUMMONER_STACKS_X_OFFSET, ClientConfigs.SUMMONER_STACKS_Y_OFFSET,
                ClientConfigs.SUMMONER_STACKS_TEXT_VISIBLE,
                ClientConfigs.SUMMONER_STACKS_TEXT_X_OFFSET, ClientConfigs.SUMMONER_STACKS_TEXT_Y_OFFSET);
    }

    @Override
    protected boolean shouldShowContextually(Player player) {
        return AbilityData.get(player).summonersStacks.summonsAlive > 0 && ItemRegistry.SUMMONERS_WILL.get().isEquippedBy(player);
    }

    @Override
    protected ResourceLocation getTexture(Player player) {
        return IronsSpellbooks.id("textures/gui/spell_icons/raise_dead.png");
    }

    @Override
    protected int getTextColor(Player player) {
        return ChatFormatting.DARK_GRAY.getColor();
    }

    @Override
    protected int getCount(Player player) {
        return AbilityData.get(player).summonersStacks.summonsAlive;
    }
}
