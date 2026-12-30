package com.example.cqsarmory.data.entity.living;

import net.minecraft.world.entity.LivingEntity;

public interface ScorchedBlazeAttack {
    /**
     * @return true when the attack is over
     */
    boolean tick(LivingEntity target);
}
