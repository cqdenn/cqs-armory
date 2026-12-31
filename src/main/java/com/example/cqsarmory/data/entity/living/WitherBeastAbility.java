package com.example.cqsarmory.data.entity.living;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

public enum WitherBeastAbility {
    WITHERED_HIVE("rib_throw", 36, 22, 500, 700) {
        @Override
        public boolean canUse(WitherBeast beast) {
            return beast.owned(WitherBeastRib.class).size() < MAX_RIBS;
        }

        @Override
        public void takeEffect(WitherBeast beast, LivingEntity target, boolean soul) {
            beast.level().addFreshEntity(new WitherBeastRib(beast, target.position(), soul));
            beast.playSound(SoundEvents.TRIDENT_THROW.value());
        }
    };

    private static final int MAX_RIBS = 5;

    public final String animation;
    public final int lengthTicks;
    public final int effectTick;
    public final int minCooldownTicks;
    public final int maxCooldownTicks;

    WitherBeastAbility(String animation, int lengthTicks, int effectTick, int minCooldownTicks, int maxCooldownTicks) {
        this.animation = "animation.wither_beast." + animation;
        this.lengthTicks = lengthTicks;
        this.effectTick = effectTick;
        this.minCooldownTicks = minCooldownTicks;
        this.maxCooldownTicks = maxCooldownTicks;
    }

    public abstract boolean canUse(WitherBeast beast);

    public abstract void takeEffect(WitherBeast beast, LivingEntity target, boolean soul);
}
