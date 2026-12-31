package com.example.cqsarmory.data.entity.goals;

import com.example.cqsarmory.data.entity.living.Dwarf;
import io.redspace.ironsspellbooks.entity.mobs.goals.WizardAttackGoal;

public class DwarfWizardAttackGoal extends WizardAttackGoal<Dwarf> {
    public DwarfWizardAttackGoal(Dwarf dwarf) {
        super(dwarf, 1.1f, 20, 60);
    }

    // WizardAttackGoal halves the modifier
    @Override
    protected double movementSpeed() {
        return speedModifier;
    }
}
