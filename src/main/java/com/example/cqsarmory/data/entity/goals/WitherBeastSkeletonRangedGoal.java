package com.example.cqsarmory.data.entity.goals;

import com.example.cqsarmory.data.entity.ability.AbilityArrow;
import com.example.cqsarmory.data.entity.living.WitherBeastSkeleton;
import com.example.cqsarmory.registry.ItemRegistry;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

public class WitherBeastSkeletonRangedGoal extends BowAttackGoal<WitherBeastSkeleton> {
    private static final Map<Item, Integer> SHOT_INTERVALS = shotIntervals(ItemRegistry.WITHERSTEEL_WEAPONSET);
    private static final float MAX_RANGE = 15;
    private static final double MIN_RANGE = 8;

    public WitherBeastSkeletonRangedGoal(WitherBeastSkeleton skeleton) {
        super(skeleton, 1.2);
        this.spellcastingRange = MAX_RANGE;
        this.spellcastingRangeSqr = MAX_RANGE * MAX_RANGE;
    }

    @Override
    public boolean canUse() {
        return SHOT_INTERVALS.containsKey(mob.getMainHandItem().getItem()) && super.canUse();
    }

    @Override
    protected int shotInterval(Item weapon) {
        return SHOT_INTERVALS.get(weapon);
    }

    @Override
    protected void doMovement(double distanceSquared) {
        mob.lookAt(target, 30, 30);
        if (!hasLineOfSight || distanceSquared > spellcastingRangeSqr && !isCasting()) {
            mob.setXxa(0);
            if (mob.tickCount % 5 == 0) {
                mob.getNavigation().moveTo(target, speedModifier);
            }
            return;
        }
        mob.getNavigation().stop();
        if (++strafeTime > 25 && mob.getRandom().nextFloat() < 0.1f) {
            strafingClockwise = !strafingClockwise;
            strafeTime = 0;
        }
        mob.getMoveControl().strafe(distanceSquared < MIN_RANGE * MIN_RANGE ? -1 : 0, strafingClockwise ? 0.5f : -0.5f);
    }

    @Override
    protected void handleAttackLogic(double distanceSquared) {
        if (!mob.isAwaitingLanding()) {
            super.handleAttackLogic(distanceSquared);
        }
    }

    @Override
    protected boolean castSkill() {
        return mob.castSkill(target);
    }

    @Override
    protected AbilityArrow createArrow(ItemStack weapon) {
        AbilityArrow arrow = super.createArrow(weapon);
        arrow.igniteForSeconds(100);
        return arrow;
    }
}
