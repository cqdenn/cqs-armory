package com.example.cqsarmory.spells;

import com.example.cqsarmory.registry.CQSchoolRegistry;
import com.example.cqsarmory.utils.CQtils;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.skillcasting.data.CastContext;
import io.redspace.skillcasting.data.PlayableSound;
import io.redspace.skillcasting.data.cast.CastType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

public class TauntSpell extends AbstractSpell {

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.COMMON)
            .setSchoolResource(CQSchoolRegistry.MELEE_RESOURCE)
            .setMaxLevel(4)
            .setCooldownSeconds(10)
            .build();

    public TauntSpell() {
        this.manaCostPerLevel = 0;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 0;
    }

    @Override
    public boolean allowCrafting() {
        return false;
    }

    @Override
    public boolean allowLooting() {
        return false;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return defaultConfig;
    }

    @Override
    public CastType getCastType() {
        return CastType.INSTANT;
    }

    @Override
    public Optional<PlayableSound> provideOnCastSound(CastContext castContext) {
        return Optional.of(PlayableSound.standard(SoundEvents.ENDER_DRAGON_GROWL));
    }

    @Override
    public boolean canBeInterrupted(@Nullable LivingEntity livingEntity) {
        return false;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(CastContext castContext) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.radius", 4 * castContext.getSkillLevel())
        );
    }

    @Override
    public void onCast(ServerLevel level, CastContext castContext) {
        if (!(castContext.entityOwner() instanceof LivingEntity entity)) return;
        int radius = 4 * castContext.getSkillLevel();
        var entities = level.getEntities(entity, entity.getBoundingBox().inflate(radius), target -> !CQtils.isFriendlyFireBetween(entity, target));

        Utils.performTaunt(entity, entities);

        }
    }
