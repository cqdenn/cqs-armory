package com.example.cqsarmory.data.entity.goals;

import com.example.cqsarmory.data.entity.living.Dwarf;
import com.example.cqsarmory.registry.CQSpellRegistry;
import com.example.cqsarmory.registry.ItemRegistry;
import com.example.cqsarmory.utils.CQSkillContainerUtils;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.entity.mobs.wizards.GenericAnimatedWarlockAttackGoal;
import io.redspace.skillcasting.animation.AttackAnimationData;
import io.redspace.skillcasting.animation.AttackKeyframe;
import io.redspace.skillcasting.data.SkillcastingData;
import io.redspace.skillcasting.data.skill.SkillData;
import io.redspace.skillcasting.registry.SkillcastingComponentTypes;
import io.redspace.skillcasting.util.SkillcastingUtils;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class DwarfMeleeAttackGoal extends GenericAnimatedWarlockAttackGoal<Dwarf> {
    private static final float IRONS_SWING_START_RANGE = 1.2f;
    private static final int SKILL_COOLDOWN_TICKS = 100;
    private static final double LEAP_MIN_RANGE = 7;
    private static final double GAP_CLOSER_MAX_RANGE = 12;
    private static final Map<Item, AttackAnimationData> ATTACKS = Map.of(
            ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), attack("dwarf_warhammer", 34, 20, 0).build(),
            ItemRegistry.DWARVEN_STEEL_WEAPONSET.greatsword().asItem(), sweep("dwarf_greatsword", 28, 14, 0.2).build(),
            ItemRegistry.DWARVEN_STEEL_WEAPONSET.greataxe().asItem(), sweep("dwarf_greataxe", 26, 14, 0.2).build(),
            ItemRegistry.DWARVEN_STEEL_WEAPONSET.halberd().asItem(), attack("dwarf_halberd", 24, 13, 0.2).build(),
            ItemRegistry.DWARVEN_STEEL_WEAPONSET.scythe().asItem(), sweep("dwarf_scythe", 24, 12, 0.2).build(),
            ItemRegistry.DWARVEN_STEEL_WEAPONSET.mace().asItem(), attack("dwarf_mace", 20, 9, 0.2).build(),
            ItemRegistry.DWARVEN_STEEL_WEAPONSET.spear().asItem(), attack("dwarf_spear", 20, 8, 0.45).build(),
            ItemRegistry.DWARVEN_STEEL_WEAPONSET.rapier().asItem(), attack("dwarf_rapier", 10, 5, 0.6).build()
    );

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
        if (awaitingLanding && hasLanded()) {
            awaitingLanding = false;
        }
        if (mob.isDrinkingPotion() || awaitingLanding) {
            return;
        }
        if (!isActing() && hasLineOfSight) {
            Optional<SkillData> skill = readySkill(Math.sqrt(distanceSquared));
            if (skill.isPresent()) {
                cast(skill.get());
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

    private boolean hasLanded() {
        // a thrown dwarf rises before it leaves the ground
        return mob.isPassenger() || mob.isInLiquid() || mob.onGround() && mob.getDeltaMovement().y <= 0;
    }

    private List<SkillData> skills() {
        List<SkillData> skills = new ArrayList<>();
        ItemStack weapon = mob.getMainHandItem();
        if (CQSkillContainerUtils.has(weapon)) {
            CQSkillContainerUtils.get(weapon).getActiveSkills().forEach(slot -> skills.add(slot.skillData()));
        }
        skills.add(new SkillData(CQSpellRegistry.LEAP_SPELL, 1));
        return skills;
    }

    private boolean isInRange(SkillData skill, double distance) {
        if (skill.getSkill() == CQSpellRegistry.LEAP_SPELL.get()) {
            return distance >= LEAP_MIN_RANGE && distance <= GAP_CLOSER_MAX_RANGE;
        }
        if (skill.getSkill() == CQSpellRegistry.CHAIN_HOOK_SPELL.get() || skill.getSkill() == CQSpellRegistry.SKEWER_SPELL.get()) {
            return distance > meleeRange() && distance <= GAP_CLOSER_MAX_RANGE;
        }
        return distance <= meleeRange();
    }

    private Optional<SkillData> readySkill(double distance) {
        var cooldowns = SkillcastingData.get(mob).cooldowns();
        List<SkillData> ready = skills().stream()
                .filter(skill -> isInRange(skill, distance) && !cooldowns.isOnCooldown(skill.getHolder()))
                .toList();
        return ready.isEmpty() ? Optional.empty() : Optional.of(ready.get(mob.getRandom().nextInt(ready.size())));
    }

    private void cast(SkillData skill) {
        mob.lookAt(target, 360, 360);
        awaitingLanding = SkillcastingUtils.initiateMobCast(mob, skill.getHolder(), skill.getLevel(), context -> {
            // spells ignore cooldowns when a mob casts them
            context.remove(SkillcastingComponentTypes.IGNORE_COOLDOWN);
            context.set(SkillcastingComponentTypes.COOLDOWN_TICKS, SKILL_COOLDOWN_TICKS);
            // a recast would delay the cooldown past the end of the cast
            context.remove(SkillcastingComponentTypes.RECAST_CONFIG);
        });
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
