package com.example.cqsarmory.data.entity.goals;

import com.example.cqsarmory.data.entity.living.WitherBeastSkeleton;
import com.example.cqsarmory.registry.ItemRegistry;
import io.redspace.ironsspellbooks.entity.mobs.wizards.GenericAnimatedWarlockAttackGoal;
import io.redspace.skillcasting.animation.AttackAnimationData;
import net.minecraft.world.item.Item;

import java.util.Map;

public class WitherBeastSkeletonMeleeGoal extends GenericAnimatedWarlockAttackGoal<WitherBeastSkeleton> {
    private static final Map<Item, AttackAnimationData> ATTACKS = DwarfMeleeAttackGoal.attacks(ItemRegistry.WITHERSTEEL_WEAPONSET);

    public WitherBeastSkeletonMeleeGoal(WitherBeastSkeleton skeleton) {
        super(skeleton, 1.2f, 5, 5);
        setMeleeBias(1, 1);
        setComboChance(0);
    }

    @Override
    public boolean canUse() {
        return ATTACKS.containsKey(mob.getMainHandItem().getItem()) && super.canUse();
    }

    @Override
    public float meleeRange() {
        return mob.meleeRange();
    }

    @Override
    protected void handleAttackLogic(double distanceSquared) {
        if (mob.isAwaitingLanding() || !isActing() && mob.castSkill(target)) {
            return;
        }
        super.handleAttackLogic(distanceSquared);
    }

    @Override
    protected AttackAnimationData getNextAttack(float distanceSquared) {
        return ATTACKS.get(mob.getMainHandItem().getItem());
    }
}
