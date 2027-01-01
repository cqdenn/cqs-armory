package com.example.cqsarmory.data.entity.goals;

import com.example.cqsarmory.data.entity.ability.AbilityArrow;
import com.example.cqsarmory.registry.ItemRegistry;
import com.example.cqsarmory.registry.MobEffectRegistry;
import io.redspace.bowattributes.registry.BowAttributes;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import io.redspace.ironsspellbooks.entity.mobs.goals.WizardAttackGoal;
import io.redspace.skillcasting.animation.IAnimatedAttacker;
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

public abstract class BowAttackGoal<T extends AbstractSpellCastingMob & IAnimatedAttacker> extends WizardAttackGoal<T> {
    private static final int DRAW_TICKS = 20;
    private static final String DRAW_ANIMATION = "charge_arrow";

    private int drawTicksLeft;
    private int nextDrawTick;

    protected BowAttackGoal(T mob, double speedModifier) {
        super(mob, speedModifier, 0, 0);
    }

    protected static Map<Item, Integer> shotIntervals(ItemRegistry.Weaponset weapons) {
        return Map.of(
                weapons.shortbow().asItem(), 40,
                weapons.recurve().asItem(), 50,
                weapons.longbow().asItem(), 60,
                weapons.crossbow().asItem(), 60);
    }

    protected abstract int shotInterval(Item weapon);

    protected abstract boolean castSkill();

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
        } else if (!castSkill() && ticksUntilDraw() <= 0 && distanceSquared <= spellcastingRangeSqr) {
            startDraw();
        }
    }

    protected int ticksUntilDraw() {
        return nextDrawTick - mob.tickCount;
    }

    protected void startDraw() {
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
        nextDrawTick = mob.tickCount + shotInterval(weapon.getItem()) - DRAW_TICKS;
        mob.lookAt(target, 360, 360);
        Vec3 forward = mob.getForward();
        AbilityArrow arrow = createArrow(weapon);
        arrow.setPos(mob.getEyePosition().subtract(0, arrow.getBbHeight() / 2, 0));
        arrow.shoot(forward.x, forward.y, forward.z, 3, 0.25f);
        mob.level().addFreshEntity(arrow);
        mob.playSound(weapon.getItem() instanceof CrossbowItem ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.ARROW_SHOOT);
    }

    protected AbilityArrow createArrow(ItemStack weapon) {
        AbilityArrow arrow = new AbilityArrow(mob.level());
        arrow.setOwner(mob);
        arrow.setWeaponItem(weapon);
        arrow.setBaseDamage(mob.getAttributeValue(BowAttributes.ARROW_DAMAGE));
        return arrow;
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
