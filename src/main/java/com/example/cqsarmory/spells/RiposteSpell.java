package com.example.cqsarmory.spells;

import com.example.cqsarmory.api.AbilityAnimations;
import com.example.cqsarmory.registry.CQSchoolRegistry;
import com.example.cqsarmory.registry.SoundRegistry;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.skillcasting.animation.AnimationHolder;
import io.redspace.skillcasting.data.CastContext;
import io.redspace.skillcasting.data.PlayableSound;
import io.redspace.skillcasting.data.cast.CastType;
import io.redspace.skillcasting.registry.SkillcastingComponentTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;

import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public class RiposteSpell extends AbstractSpell {

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.COMMON)
            .setSchoolResource(CQSchoolRegistry.MELEE_RESOURCE)
            .setMaxLevel(4)
            .setCooldownSeconds(10)
            .build();

    public RiposteSpell() {
        this.manaCostPerLevel = 0;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 30;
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
        return CastType.CONTINUOUS;
    }

    @Override
    public Optional<PlayableSound> provideCastStartSound(CastContext castContext) {
        return Optional.of(PlayableSound.standard(SoundRegistry.RIPOSTE_CAST_SOUND.get()));
    }

    @Override
    public Optional<PlayableSound> provideOnCastSound(CastContext castContext) {
        return Optional.empty();
    }

    @Override
    public AnimationHolder provideCastStartAnimation(CastContext castContext) {
        return AbilityAnimations.RIPOSTE_ANIMATION;
    }

    @Override
    public AnimationHolder provideCastFinishAnimation(CastContext castContext) {
        return AnimationHolder.stop();
    }

    @Override
    public boolean canBeInterrupted(@Nullable LivingEntity livingEntity) {
        return false;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(CastContext castContext) {
        return List.of(
                Component.translatable("ui.cqs_armory.weapon_damage", 400),
                Component.translatable("ui.cqs_armory.stun_duration", (2 * castContext.getSkillLevel()) + "s")
        );
    }

    @Override
    public void buildContextComponents(CastContext castContext) {
        super.buildContextComponents(castContext);
        castContext.set(SkillcastingComponentTypes.CASTING_MOVESPEED_MULTIPLIER, 1f);
    }

    @Override
    public void onCast(ServerLevel level, CastContext castContext) {

    }
}
