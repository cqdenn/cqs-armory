package com.example.cqsarmory.data.entity.goals;

import com.example.cqsarmory.data.entity.living.Dwarf;
import com.example.cqsarmory.registry.ItemRegistry;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;

import java.util.Map;

public class DwarfBowAttackGoal extends BowAttackGoal<Dwarf> {
    private static final Map<Item, Integer> SHOT_INTERVALS = shotIntervals(ItemRegistry.DWARVEN_STEEL_WEAPONSET);
    private static final int SKILL_COOLDOWN_TICKS = 100;

    public DwarfBowAttackGoal(Dwarf dwarf) {
        super(dwarf, 1.1f);
    }

    @Override
    protected int shotInterval(Item weapon) {
        return SHOT_INTERVALS.getOrDefault(weapon, SHOT_INTERVALS.get(ItemRegistry.DWARVEN_STEEL_WEAPONSET.recurve().asItem()));
    }

    @Override
    protected boolean castSkill() {
        return WeaponSkills.castReady(mob, target, (float) mob.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE), SKILL_COOLDOWN_TICKS);
    }

    @Override
    protected void handleAttackLogic(double distanceSquared) {
        if (!mob.isDrinkingPotion()) {
            super.handleAttackLogic(distanceSquared);
        }
    }

    @Override
    protected void startDraw() {
        int supportWeight = getSupportWeight();
        if (supportWeight > 0 && mob.getRandom().nextInt(supportWeight + getAttackWeight()) < supportWeight) {
            mob.startDrinkingPotion();
        } else {
            super.startDraw();
        }
    }

    @Override
    protected void doMovement(double distanceSquared) {
        // WizardAttackGoal flees only when its next attack is more than 10 ticks away
        spellAttackDelay = ticksUntilDraw();
        super.doMovement(distanceSquared);
    }

    // WizardAttackGoal halves the modifier
    @Override
    protected double movementSpeed() {
        return speedModifier;
    }
}
