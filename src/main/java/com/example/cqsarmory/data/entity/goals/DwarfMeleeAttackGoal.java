package com.example.cqsarmory.data.entity.goals;

import com.example.cqsarmory.data.entity.living.Dwarf;
import com.example.cqsarmory.registry.CQSpellRegistry;
import com.example.cqsarmory.registry.ItemRegistry;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.entity.mobs.wizards.GenericAnimatedWarlockAttackGoal;
import io.redspace.skillcasting.animation.AttackAnimationData;
import io.redspace.skillcasting.animation.AttackKeyframe;
import io.redspace.skillcasting.data.SkillcastingData;
import io.redspace.skillcasting.data.skill.SkillData;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class DwarfMeleeAttackGoal extends GenericAnimatedWarlockAttackGoal<Dwarf> {
    private static final float IRONS_SWING_START_RANGE = 1.2f;
    private static final int SKILL_COOLDOWN_TICKS = 100;
    private static final double LEAP_MIN_RANGE = 7;
    private static final double LEAP_MAX_RANGE = 12;
    private static final Map<Item, AttackAnimationData> ATTACKS = attacks(ItemRegistry.DWARVEN_STEEL_WEAPONSET);

    // set by a cast, because a leap, skewer or wind burst throws the dwarf a tick later
    private boolean awaitingLanding;

    public DwarfMeleeAttackGoal(Dwarf dwarf) {
        super(dwarf, 1.1f, 15, 30);
        setMeleeAttackInverval(5, 5);
        setMeleeBias(1, 1);
        setComboChance(0);
    }

    public static Item randomWeapon() {
        List<Item> weapons = List.copyOf(ATTACKS.keySet());
        return weapons.get(Utils.random.nextInt(weapons.size()));
    }

    @Override
    protected AttackAnimationData getNextAttack(float distanceSquared) {
        return ATTACKS.getOrDefault(mob.getMainHandItem().getItem(),
                ATTACKS.get(ItemRegistry.DWARVEN_STEEL_WEAPONSET.greatsword().asItem()));
    }

    @Override
    protected void handleAttackLogic(double distanceSquared) {
        if (awaitingLanding && WeaponSkills.hasLanded(mob)) {
            awaitingLanding = false;
        }
        if (mob.isDrinkingPotion() || awaitingLanding) {
            return;
        }
        if (!isActing() && hasLineOfSight) {
            Optional<SkillData> skill = readySkill(Math.sqrt(distanceSquared));
            if (skill.isPresent()) {
                awaitingLanding = WeaponSkills.cast(mob, target, skill.get(), SKILL_COOLDOWN_TICKS);
                return;
            }
        }
        super.handleAttackLogic(distanceSquared);
    }

    @Override
    protected void doSpellAction() {
        int supportWeight = getSupportWeight();
        if (supportWeight > 0 && mob.getRandom().nextInt(supportWeight + getAttackWeight()) < supportWeight) {
            mob.startDrinkingPotion();
        }
    }

    private List<SkillData> skills() {
        List<SkillData> skills = new ArrayList<>(WeaponSkills.of(mob));
        skills.add(new SkillData(CQSpellRegistry.LEAP_SPELL, 1));
        return skills;
    }

    private boolean isInRange(SkillData skill, double distance) {
        if (skill.getSkill() == CQSpellRegistry.LEAP_SPELL.get()) {
            return distance >= LEAP_MIN_RANGE && distance <= LEAP_MAX_RANGE;
        }
        return WeaponSkills.isInRange(skill, distance, meleeRange());
    }

    private Optional<SkillData> readySkill(double distance) {
        var cooldowns = SkillcastingData.get(mob).cooldowns();
        List<SkillData> ready = skills().stream()
                .filter(skill -> isInRange(skill, distance) && !cooldowns.isOnCooldown(skill.getHolder()))
                .toList();
        return ready.isEmpty() ? Optional.empty() : Optional.of(ready.get(mob.getRandom().nextInt(ready.size())));
    }

    static Map<Item, AttackAnimationData> attacks(ItemRegistry.Weaponset weapons) {
        return Map.of(
                weapons.warhammer().asItem(), attack("dwarf_warhammer", 34, 20, 0).build(),
                weapons.greatsword().asItem(), sweep("dwarf_greatsword", 28, 14, 0.2).build(),
                weapons.greataxe().asItem(), sweep("dwarf_greataxe", 26, 14, 0.2).build(),
                weapons.halberd().asItem(), attack("dwarf_halberd", 24, 13, 0.2).build(),
                weapons.scythe().asItem(), sweep("dwarf_scythe", 24, 12, 0.2).build(),
                weapons.mace().asItem(), attack("dwarf_mace", 20, 9, 0.2).build(),
                weapons.spear().asItem(), attack("dwarf_spear", 20, 8, 0.45).build(),
                weapons.rapier().asItem(), attack("dwarf_rapier", 10, 5, 0.6).build()
        );
    }

    private static AttackAnimationData.Builder attack(String animationId, int length, int hitTick, double push) {
        return AttackAnimationData.builder(animationId)
                .length(length)
                .attacks(new AttackKeyframe(hitTick, new Vec3(0, 0, push)))
                .rangeMultiplier(1 / IRONS_SWING_START_RANGE);
    }

    private static AttackAnimationData.Builder sweep(String animationId, int length, int hitTick, double push) {
        return attack(animationId, length, hitTick, push).area(0.5f);
    }
}
