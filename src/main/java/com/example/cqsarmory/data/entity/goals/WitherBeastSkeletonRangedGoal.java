package com.example.cqsarmory.data.entity.goals;

import com.example.cqsarmory.data.entity.ability.AbilityArrow;
import com.example.cqsarmory.data.entity.living.WitherBeastSkeleton;
import com.example.cqsarmory.registry.ItemRegistry;
import com.example.cqsarmory.registry.MobEffectRegistry;
import io.redspace.bowattributes.registry.BowAttributes;
import io.redspace.ironsspellbooks.entity.mobs.goals.WizardAttackGoal;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

public class WitherBeastSkeletonRangedGoal extends WizardAttackGoal<WitherBeastSkeleton> {
    private static final Map<Item, Integer> SHOT_INTERVALS = Map.of(
            ItemRegistry.WITHERSTEEL_WEAPONSET.shortbow().asItem(), 40,
            ItemRegistry.WITHERSTEEL_WEAPONSET.recurve().asItem(), 50,
            ItemRegistry.WITHERSTEEL_WEAPONSET.longbow().asItem(), 60,
            ItemRegistry.WITHERSTEEL_WEAPONSET.crossbow().asItem(), 60);
    private static final int DRAW_TICKS = 20;
    private static final String DRAW_ANIMATION = "charge_arrow";
    private static final float MAX_RANGE = 15;
    private static final double MIN_RANGE = 8;

    private int drawTicksLeft;
    private int nextDrawTick;

    public WitherBeastSkeletonRangedGoal(WitherBeastSkeleton skeleton) {
        super(skeleton, 1.2, 0, 0);
        this.spellcastingRange = MAX_RANGE;
        this.spellcastingRangeSqr = MAX_RANGE * MAX_RANGE;
    }

    @Override
    public boolean canUse() {
        return SHOT_INTERVALS.containsKey(mob.getMainHandItem().getItem()) && super.canUse();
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
        if (isCasting()) {
            super.handleAttackLogic(distanceSquared);
        } else if (!hasLineOfSight || mob.hasEffect(MobEffectRegistry.STUNNED)) {
            if (drawTicksLeft > 0) {
                endDraw();
            }
        } else if (drawTicksLeft > 0) {
            if (--drawTicksLeft == 0) {
                endDraw();
                shoot();
            }
        } else if (!mob.isAwaitingLanding() && !mob.castSkill(target)
                && mob.tickCount >= nextDrawTick && distanceSquared <= spellcastingRangeSqr) {
            startDraw();
        }
    }

    private void startDraw() {
        drawTicksLeft = DRAW_TICKS;
        mob.serverTriggerAnimation(DRAW_ANIMATION);
        ItemStack weapon = mob.getMainHandItem();
        if (weapon.getItem() instanceof CrossbowItem) {
            weapon.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStack(Items.ARROW)));
        } else {
            mob.startUsingItem(InteractionHand.MAIN_HAND);
        }
    }

    private void endDraw() {
        drawTicksLeft = 0;
        mob.serverTriggerAnimation("");
        ItemStack weapon = mob.getMainHandItem();
        if (weapon.getItem() instanceof CrossbowItem) {
            weapon.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        } else {
            mob.stopUsingItem();
        }
    }

    private void shoot() {
        ItemStack weapon = mob.getMainHandItem();
        nextDrawTick = mob.tickCount + SHOT_INTERVALS.get(weapon.getItem()) - DRAW_TICKS;
        mob.lookAt(target, 360, 360);
        Vec3 forward = mob.getForward();
        AbilityArrow arrow = new AbilityArrow(mob.level());
        arrow.setOwner(mob);
        arrow.setWeaponItem(weapon);
        arrow.setBaseDamage(mob.getAttributeValue(BowAttributes.ARROW_DAMAGE));
        arrow.igniteForSeconds(100);
        arrow.setPos(mob.getEyePosition().subtract(0, arrow.getBbHeight() / 2, 0));
        arrow.shoot(forward.x, forward.y, forward.z, 3, 0.25f);
        mob.level().addFreshEntity(arrow);
        mob.playSound(weapon.getItem() instanceof CrossbowItem ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.ARROW_SHOOT);
    }

    @Override
    public void start() {
        super.start();
        // a crossbow saved in mid-draw is still loaded
        endDraw();
    }

    @Override
    public void stop() {
        super.stop();
        endDraw();
    }
}
