package com.example.cqsarmory.data.entity.goals;

import com.example.cqsarmory.registry.CQSpellRegistry;
import com.example.cqsarmory.utils.CQSkillContainerUtils;
import io.redspace.skillcasting.cast.SkillcastingData;
import io.redspace.skillcasting.cast.SkillcastingManager;
import io.redspace.skillcasting.cooldown.CooldownManager;
import io.redspace.skillcasting.skill.AbstractSkill;
import io.redspace.skillcasting.skill.SkillData;
import io.redspace.skillcasting.container.SkillSlot;
import io.redspace.skillcasting.registry.SkillcastingComponentTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class WeaponSkills {
    private static final double GAP_CLOSER_MAX_RANGE = 12;
    private static final double SHOT_MIN_RANGE = 6;
    private static final double SHOT_MAX_RANGE = 20;
    private static final double BARRAGE_MAX_RANGE = 6;

    public static List<SkillData> of(Mob mob) {
        ItemStack weapon = mob.getMainHandItem();
        if (!CQSkillContainerUtils.has(weapon)) {
            return List.of();
        }
        return CQSkillContainerUtils.get(weapon).getActiveSkills().stream().map(SkillSlot::skillData).toList();
    }

    public static boolean isInRange(SkillData skillData, double distance, float meleeRange) {
        AbstractSkill skill = skillData.getSkill();
        if (skill == CQSpellRegistry.CHAIN_HOOK_SPELL.get() || skill == CQSpellRegistry.SKEWER_SPELL.get()) {
            return distance > meleeRange && distance <= GAP_CLOSER_MAX_RANGE;
        }
        if (skill == CQSpellRegistry.RAPID_FIRE_SPELL.get() || skill == CQSpellRegistry.PIERCING_ARROW_SPELL.get()
                || skill == CQSpellRegistry.CHAIN_SHOT_SPELL.get()) {
            return distance >= SHOT_MIN_RANGE && distance <= SHOT_MAX_RANGE;
        }
        if (skill == CQSpellRegistry.BARRAGE_SPELL.get()) {
            return distance <= BARRAGE_MAX_RANGE;
        }
        return distance <= meleeRange;
    }

    public static boolean castReady(Mob mob, LivingEntity target, float meleeRange, int cooldownTicks) {
        CooldownManager cooldowns = SkillcastingData.get(mob).cooldowns();
        return of(mob).stream()
                .filter(skill -> isInRange(skill, mob.distanceTo(target), meleeRange) && !cooldowns.isOnCooldown(skill.getHolder()))
                .findFirst()
                .map(skill -> cast(mob, target, skill, cooldownTicks))
                .orElse(false);
    }

    public static boolean cast(Mob mob, LivingEntity target, SkillData skill, int cooldownTicks) {
        mob.lookAt(target, 360, 360);
        return SkillcastingManager.initiateMobCast(mob, skill.getHolder(), skill.getLevel(), context -> {
            // spells ignore cooldowns when a mob casts them
            context.remove(SkillcastingComponentTypes.IGNORE_COOLDOWN);
            context.set(SkillcastingComponentTypes.COOLDOWN_TICKS, cooldownTicks);
            // a recast would delay the cooldown past the end of the cast
            context.remove(SkillcastingComponentTypes.RECAST_CONFIG);
        });
    }

    public static boolean hasLanded(Mob mob) {
        // a thrown mob rises before it leaves the ground
        return mob.isPassenger() || mob.isInLiquid() || mob.onGround() && mob.getDeltaMovement().y <= 0;
    }
}
