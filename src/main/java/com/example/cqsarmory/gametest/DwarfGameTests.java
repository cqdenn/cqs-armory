package com.example.cqsarmory.gametest;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.ability.AbilityArrow;
import com.example.cqsarmory.data.entity.living.Dwarf;
import com.example.cqsarmory.registry.CQSpellRegistry;
import com.example.cqsarmory.registry.EntityRegistry;
import com.example.cqsarmory.registry.ItemRegistry;
import com.example.cqsarmory.utils.CQSkillContainerUtils;
import io.redspace.skillcasting.event.SkillCastEvent;
import io.redspace.skillcasting.cooldown.CooldownInstance;
import io.redspace.skillcasting.skill.AbstractSkill;
import io.redspace.skillcasting.cast.CastContext;
import io.redspace.skillcasting.cast.SkillcastingData;
import io.redspace.skillcasting.cast.SkillcastingManager;
import io.redspace.skillcasting.container.ISkillContainer;
import io.redspace.skillcasting.skill.SkillData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

@GameTestHolder(CqsArmory.MODID)
@PrefixGameTestTemplate(false)
public class DwarfGameTests {
    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void meleeDwarfSpawnsWithDwarvensteelWeapon(GameTestHelper helper) {
        var set = ItemRegistry.DWARVEN_STEEL_WEAPONSET;
        helper.assertValueEqual(spawnWeapons(helper, Dwarf.DwarfType.MELEE), Set.of(set.warhammer().get(), set.greatsword().get(), set.greataxe().get(), set.halberd().get(),
                set.scythe().get(), set.mace().get(), set.spear().get(), set.rapier().get()), "melee dwarf weapons");
        helper.succeed();
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void archerDwarfSpawnsWithDwarvensteelBow(GameTestHelper helper) {
        var set = ItemRegistry.DWARVEN_STEEL_WEAPONSET;
        helper.assertValueEqual(spawnWeapons(helper, Dwarf.DwarfType.ARCHER), Set.of(set.shortbow().get(), set.recurve().get(), set.longbow().get()), "archer dwarf weapons");
        helper.succeed();
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 200)
    public static void warhammerSwing(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), 10.5f, 20, 40);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 200)
    public static void greatswordSwing(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.greatsword().asItem(), 6.5f, 14, 34);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 200)
    public static void greataxeSwing(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.greataxe().asItem(), 7.5f, 14, 32);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 200)
    public static void halberdSwing(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.halberd().asItem(), 5.5f, 13, 30);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 200)
    public static void scytheSwing(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.scythe().asItem(), 5.5f, 12, 30);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 200)
    public static void maceSwing(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.mace().asItem(), 4.5f, 9, 26);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 200)
    public static void spearSwing(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.spear().asItem(), 4.5f, 8, 26);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 200)
    public static void rapierSwing(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.rapier().asItem(), 1.5f, 5, 16);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 200)
    public static void pickaxeDwarfStillAttacks(GameTestHelper helper) {
        assertSwing(helper, Items.NETHERITE_PICKAXE, 0.5f, 14, 34);
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void swingMissesTargetThatLeft(GameTestHelper helper) {
        IronGolem golem = spawnGolem(helper, 10);
        Dwarf dwarf = spawnFighter(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), golem);
        int[] swingStart = new int[1];
        onFirstSwing(helper, dwarf, () -> {
            swingStart[0] = dwarf.tickCount;
            // a chasing dwarf covers these 8 blocks before the hit
            dwarf.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            golem.teleportTo(golem.getX() + 8, golem.getY(), golem.getZ());
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(swingStart[0] > 0 && dwarf.tickCount >= swingStart[0] + 25, "swing is over");
            helper.assertValueEqual(golem.getHealth(), golem.getMaxHealth(), "golem health");
        });
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void chasesDuringSwing(GameTestHelper helper) {
        IronGolem golem = spawnGolem(helper, 10);
        Dwarf dwarf = spawnFighter(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), golem);
        int[] swingStart = new int[1];
        float[] startDistance = new float[1];
        onFirstSwing(helper, dwarf, () -> {
            swingStart[0] = dwarf.tickCount;
            Vec3 away = golem.position().subtract(dwarf.position()).normalize().scale(2);
            golem.teleportTo(golem.getX() + away.x, golem.getY(), golem.getZ() + away.z);
            startDistance[0] = dwarf.distanceTo(golem);
        });
        helper.onEachTick(() -> {
            if (swingStart[0] > 0 && dwarf.tickCount == swingStart[0] + 20) {
                float closed = startDistance[0] - dwarf.distanceTo(golem);
                helper.assertTrue(closed > 1, "closed " + closed + " blocks during the swing");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void greatswordSweepHitsBothTargets(GameTestHelper helper) {
        assertSweep(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.greatsword().asItem(), 14, true);
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void warhammerHitsOnlyItsTarget(GameTestHelper helper) {
        assertSweep(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), 20, false);
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void noSwingWhileDrinking(GameTestHelper helper) {
        Dwarf dwarf = spawnFighter(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.rapier().asItem(), spawnGolem(helper, 10));
        dwarf.startDrinkingPotion();
        helper.onEachTick(() -> helper.assertFalse(dwarf.swinging, "swinging while drinking"));
        helper.runAfterDelay(34, helper::succeed);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 600)
    public static void hurtDwarfDrinksOutOfReach(GameTestHelper helper) {
        Dwarf dwarf = spawnDwarf(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), 2);
        dwarf.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        dwarf.setHealth(10);
        dwarf.setTarget(spawnGolem(helper, 18));
        holdSkills(dwarf, 1000);
        helper.succeedWhen(() -> helper.assertTrue(dwarf.isDrinkingPotion(), "dwarf drinks"));
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void attacksInWater(GameTestHelper helper) {
        assertAttacksIn(helper, Blocks.WATER);
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void attacksInLava(GameTestHelper helper) {
        assertAttacksIn(helper, Blocks.LAVA);
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void nextTargetAfterKill(GameTestHelper helper) {
        IronGolem first = spawnGolem(helper, 10);
        Dwarf dwarf = spawnFighter(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), first);
        int[] swingStart = new int[1];
        boolean[] hitSecond = new boolean[1];
        onFirstSwing(helper, dwarf, () -> swingStart[0] = dwarf.tickCount);
        onSwingHit(dwarf, event -> hitSecond[0] |= event.getEntity() != first);
        helper.onEachTick(() -> {
            if (swingStart[0] > 0 && dwarf.tickCount == swingStart[0] + 5) {
                first.kill();
                dwarf.setTarget(spawnGolem(helper, 9));
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(hitSecond[0], "second golem takes a swing hit"));
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 310)
    public static void warhammerCastsStun(GameTestHelper helper) {
        assertCastsOwnSkill(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), CQSpellRegistry.STUN_SPELL.get(), 0, 3);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 310)
    public static void greatswordCastsRupture(GameTestHelper helper) {
        assertCastsOwnSkill(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.greatsword().asItem(), CQSpellRegistry.RUPTURE_SPELL.get(), 0, 3);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 310)
    public static void greataxeCastsSpin(GameTestHelper helper) {
        assertCastsOwnSkill(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.greataxe().asItem(), CQSpellRegistry.SPIN_SPELL.get(), 0, 3);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 310)
    public static void halberdCastsExecute(GameTestHelper helper) {
        assertCastsOwnSkill(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.halberd().asItem(), CQSpellRegistry.EXECUTE_SPELL.get(), 0, 3);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 310)
    public static void maceCastsWindBurst(GameTestHelper helper) {
        assertCastsOwnSkill(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.mace().asItem(), CQSpellRegistry.WIND_BURST_SPELL.get(), 0, 3);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 310)
    public static void rapierCastsRiposte(GameTestHelper helper) {
        assertCastsOwnSkill(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.rapier().asItem(), CQSpellRegistry.RIPOSTE_SPELL.get(), 0, 3);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 310)
    public static void scytheCastsChainHook(GameTestHelper helper) {
        assertCastsOwnSkill(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.scythe().asItem(), CQSpellRegistry.CHAIN_HOOK_SPELL.get(), 3, 12);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 310)
    public static void spearCastsSkewer(GameTestHelper helper) {
        assertCastsOwnSkill(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.spear().asItem(), CQSpellRegistry.SKEWER_SPELL.get(), 4.5, 12);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 400)
    public static void shortbowShootsAndCastsRapidFire(GameTestHelper helper) {
        assertArcherFights(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.shortbow().asItem(), CQSpellRegistry.RAPID_FIRE_SPELL.get(), 10, 3, 40);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 400)
    public static void recurveBowShootsAndCastsBarrage(GameTestHelper helper) {
        assertArcherFights(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.recurve().asItem(), CQSpellRegistry.BARRAGE_SPELL.get(), 5, 7, 50);
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 400)
    public static void longbowShootsAndCastsPiercingArrow(GameTestHelper helper) {
        assertArcherFights(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.longbow().asItem(), CQSpellRegistry.PIERCING_ARROW_SPELL.get(), 10, 9, 60);
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void castsAtWeaponLevel(GameTestHelper helper) {
        Dwarf dwarf = spawnDwarf(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), 8);
        dwarf.setTarget(spawnGolem(helper, 10));
        List<Integer> levels = new ArrayList<>();
        onCastStart(dwarf, context -> levels.add(context.getSkillLevel()));
        helper.succeedWhen(() -> {
            helper.assertFalse(levels.isEmpty(), "dwarf casts");
            helper.assertValueEqual(levels.get(0), 2, "skill level");
        });
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 310)
    public static void castsEverySkillOfItsWeapon(GameTestHelper helper) {
        Dwarf dwarf = spawnDwarf(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), 8);
        CQSkillContainerUtils.set(dwarf.getMainHandItem(), ISkillContainer.create(false,
                new SkillData(CQSpellRegistry.STUN_SPELL, 1), new SkillData(CQSpellRegistry.SPIN_SPELL, 1)));
        dwarf.setTarget(spawnGolem(helper, 10));
        holdSkill(dwarf, CQSpellRegistry.LEAP_SPELL.get());
        Set<AbstractSkill> skills = new HashSet<>();
        onCastStart(dwarf, context -> skills.add(context.skill().value()));
        helper.succeedWhen(() -> helper.assertValueEqual(skills, Set.of(CQSpellRegistry.STUN_SPELL.get(), CQSpellRegistry.SPIN_SPELL.get()), "skills cast"));
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void leapsFromMidRange(GameTestHelper helper) {
        Dwarf dwarf = spawnDwarf(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), 2);
        IronGolem golem = spawnGolem(helper, 18);
        dwarf.setTarget(golem);
        holdSkill(dwarf, CQSpellRegistry.STUN_SPELL.get());
        List<AbstractSkill> skills = new ArrayList<>();
        List<Integer> levels = new ArrayList<>();
        List<Float> distances = new ArrayList<>();
        onCastStart(dwarf, context -> {
            skills.add(context.skill().value());
            levels.add(context.getSkillLevel());
            distances.add(dwarf.distanceTo(golem));
        });
        helper.succeedWhen(() -> {
            helper.assertFalse(skills.isEmpty(), "dwarf casts");
            helper.assertValueEqual(skills.get(0), CQSpellRegistry.LEAP_SPELL.get(), "first skill");
            helper.assertValueEqual(levels.get(0), 1, "leap level");
            helper.assertTrue(distances.get(0) >= 7 && distances.get(0) <= 12, "leapt from " + distances.get(0));
        });
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void leapLandsNineBlocksAhead(GameTestHelper helper) {
        Dwarf dwarf = helper.spawnWithNoFreeWill(EntityRegistry.DWARF.get(), 3, 2, 10);
        boolean[] airborne = new boolean[1];
        Vec3[] start = new Vec3[1];
        helper.runAfterDelay(5, () -> {
            float east = -90;
            dwarf.setYRot(east);
            dwarf.setYBodyRot(east);
            dwarf.setYHeadRot(east);
            start[0] = dwarf.position();
            helper.assertTrue(SkillcastingManager.initiateMobCast(dwarf, CQSpellRegistry.LEAP_SPELL, 1, null), "leap is cast");
        });
        helper.onEachTick(() -> {
            if (start[0] == null) {
                return;
            }
            airborne[0] |= !dwarf.onGround();
            if (airborne[0] && dwarf.onGround()) {
                double distance = dwarf.position().subtract(start[0]).horizontalDistance();
                helper.assertTrue(Math.abs(distance - 9) <= 1, "leapt " + distance + " blocks");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void castsTowardTarget(GameTestHelper helper) {
        Dwarf dwarf = spawnDwarf(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.spear().asItem(), 5);
        float west = 90;
        dwarf.setYRot(west);
        dwarf.setYBodyRot(west);
        dwarf.setYHeadRot(west);
        IronGolem golem = spawnGolem(helper, 14);
        dwarf.setTarget(golem);
        holdSkill(dwarf, CQSpellRegistry.LEAP_SPELL.get());
        List<Double> angles = new ArrayList<>();
        // the skill has just fired along the dwarf's facing
        onCastComplete(dwarf, context -> {
            Vec3 toGolem = golem.position().subtract(dwarf.position()).multiply(1, 0, 1).normalize();
            Vec3 facing = Vec3.directionFromRotation(0, dwarf.getYRot());
            angles.add(Math.toDegrees(Math.acos(Math.min(1, facing.dot(toGolem)))));
        });
        helper.succeedWhen(() -> {
            helper.assertFalse(angles.isEmpty(), "dwarf casts");
            helper.assertTrue(angles.get(0) <= 10, "cast " + angles.get(0) + " degrees off the golem");
        });
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 300)
    public static void stunWaitsFiveSeconds(GameTestHelper helper) {
        assertWaitsFiveSeconds(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), CQSpellRegistry.STUN_SPELL.get());
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 300)
    public static void spinWaitsFiveSeconds(GameTestHelper helper) {
        assertWaitsFiveSeconds(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.greataxe().asItem(), CQSpellRegistry.SPIN_SPELL.get());
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 300)
    public static void windBurstWaitsFiveSeconds(GameTestHelper helper) {
        assertWaitsFiveSeconds(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.mace().asItem(), CQSpellRegistry.WIND_BURST_SPELL.get());
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void skillWaitsForSwing(GameTestHelper helper) {
        Dwarf dwarf = spawnFighter(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), spawnGolem(helper, 10));
        int[] swingStart = new int[1];
        List<Integer> hitTicks = new ArrayList<>();
        List<Integer> castTicks = new ArrayList<>();
        onFirstSwing(helper, dwarf, () -> {
            swingStart[0] = dwarf.tickCount;
            SkillcastingData.get(dwarf).cooldowns().clear();
        });
        onSwingHit(dwarf, event -> hitTicks.add(dwarf.tickCount));
        onCastStart(dwarf, context -> castTicks.add(dwarf.tickCount));
        helper.succeedWhen(() -> {
            helper.assertFalse(castTicks.isEmpty(), "dwarf casts");
            helper.assertFalse(hitTicks.isEmpty(), "swing hits");
            helper.assertValueEqual(hitTicks.get(0) - swingStart[0], 20, "ticks from swing to hit");
            int wait = castTicks.get(0) - swingStart[0];
            helper.assertTrue(wait >= 34, "cast " + wait + " ticks into the swing");
        });
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 200)
    public static void noSwingDuringCast(GameTestHelper helper) {
        Dwarf dwarf = spawnDwarf(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.greataxe().asItem(), 8);
        dwarf.setTarget(spawnGolem(helper, 10));
        boolean[] completed = new boolean[1];
        onCastComplete(dwarf, context -> completed[0] = true);
        helper.onEachTick(() -> {
            if (completed[0]) {
                helper.succeed();
            } else {
                helper.assertFalse(dwarf.swinging, "swinging during a cast");
            }
        });
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 200)
    public static void usesNewWeaponAfterSwap(GameTestHelper helper) {
        Dwarf dwarf = spawnDwarf(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), 8);
        dwarf.setTarget(spawnGolem(helper, 10));
        holdSkill(dwarf, CQSpellRegistry.LEAP_SPELL.get());
        List<AbstractSkill> skills = new ArrayList<>();
        List<Float> damages = new ArrayList<>();
        boolean[] stunned = new boolean[1];
        boolean[] swapped = new boolean[1];
        onCastStart(dwarf, context -> skills.add(context.skill().value()));
        onCastComplete(dwarf, context -> stunned[0] = true);
        onSwingHit(dwarf, event -> {
            if (swapped[0]) {
                damages.add(event.getNewDamage());
            }
        });
        helper.onEachTick(() -> {
            if (stunned[0] && !swapped[0]) {
                swapped[0] = true;
                dwarf.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ItemRegistry.DWARVEN_STEEL_WEAPONSET.rapier().asItem()));
                // a Stun off cooldown shows that the warhammer's skill is gone
                SkillcastingData.get(dwarf).cooldowns().clear();
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(damages.size() >= 2, "two rapier swing hits");
            helper.assertValueEqual(damages.get(0), 1.5f, "swing damage");
            helper.assertValueEqual(skills, List.of(CQSpellRegistry.STUN_SPELL.get(), CQSpellRegistry.RIPOSTE_SPELL.get()), "skills cast");
        });
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 210)
    public static void dwarvesDoNotTurnOnEachOther(GameTestHelper helper) {
        IronGolem golem = spawnGolem(helper, 10);
        Dwarf warhammer = spawnDwarf(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), 9);
        Dwarf rapier = helper.spawn(EntityRegistry.DWARF.get(), 9, 2, 11);
        rapier.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ItemRegistry.DWARVEN_STEEL_WEAPONSET.rapier().asItem()));
        warhammer.setTarget(golem);
        rapier.setTarget(golem);
        holdSkills(rapier, 1000);
        boolean[] hurt = new boolean[1];
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, event -> {
            if (event.getEntity() == rapier && event.getSource().getEntity() == warhammer) {
                hurt[0] = true;
            }
        });
        helper.onEachTick(() -> {
            helper.assertTrue(warhammer.getTarget() != rapier, "warhammer dwarf targets the other");
            helper.assertTrue(rapier.getTarget() != warhammer, "rapier dwarf targets the other");
        });
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(hurt[0], "rapier dwarf is hurt by the other");
            helper.succeed();
        });
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void nothingStartsInTheAirAfterLeap(GameTestHelper helper) {
        Dwarf dwarf = spawnDwarf(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.scythe().asItem(), 2);
        dwarf.setTarget(spawnGolem(helper, 13));
        holdSkill(dwarf, CQSpellRegistry.CHAIN_HOOK_SPELL.get());
        // Chain Hook is ready and in range while the leap starts
        onCastStart(dwarf, context -> SkillcastingData.get(dwarf).cooldowns().clear());
        assertNothingStartsInTheAir(helper, dwarf, CQSpellRegistry.LEAP_SPELL.get());
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void nothingStartsInTheAirAfterWindBurst(GameTestHelper helper) {
        Dwarf dwarf = spawnDwarf(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.mace().asItem(), 8);
        dwarf.setTarget(spawnGolem(helper, 10));
        assertNothingStartsInTheAir(helper, dwarf, CQSpellRegistry.WIND_BURST_SPELL.get());
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 200)
    public static void hurtDwarfDoesNotDrinkInReach(GameTestHelper helper) {
        Dwarf dwarf = spawnFighter(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.rapier().asItem(), spawnGolem(helper, 10));
        // strafing would take the dwarf out of reach
        dwarf.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        dwarf.setHealth(10);
        helper.onEachTick(() -> helper.assertFalse(dwarf.isDrinkingPotion(), "drinking in reach"));
        helper.runAfterDelay(150, helper::succeed);
    }

    @GameTest(batch = "dwarf", template = "boss_arena")
    public static void attacksWhileRiding(GameTestHelper helper) {
        Boat boat = helper.spawn(EntityType.BOAT, 8, 2, 10);
        Dwarf dwarf = spawnFighter(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), spawnGolem(helper, 10));
        dwarf.startRiding(boat, true);
        onSwingHit(dwarf, event -> {
            helper.assertTrue(dwarf.isPassenger(), "dwarf is riding");
            helper.succeed();
        });
    }

    @GameTest(batch = "dwarf", template = "boss_arena", timeoutTicks = 150)
    public static void keepsPaceWhileHit(GameTestHelper helper) {
        IronGolem golem = spawnGolem(helper, 10);
        Dwarf dwarf = spawnFighter(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.rapier().asItem(), golem);
        // strafing would take the dwarf out of reach
        dwarf.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        List<Integer> hitTicks = new ArrayList<>();
        onSwingHit(dwarf, event -> hitTicks.add(dwarf.tickCount));
        helper.onEachTick(() -> {
            if (helper.getTick() % 13 == 0) {
                dwarf.hurt(helper.getLevel().damageSources().mobAttack(golem), 0.5f);
                // knocked straight up, so that it stays in reach
                dwarf.setDeltaMovement(0, 0.4, 0);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(hitTicks.size() >= 5, "five swing hits, " + hitTicks.size() + " landed");
            for (int i = 1; i < 5; i++) {
                helper.assertValueEqual(hitTicks.get(i) - hitTicks.get(i - 1), 16, "ticks between hits");
            }
        });
    }

    private static Set<Item> spawnWeapons(GameTestHelper helper, Dwarf.DwarfType type) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(10, 3, 10));
        Set<Item> weapons = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            Dwarf dwarf = new Dwarf(level, type);
            dwarf.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.COMMAND, null);
            weapons.add(dwarf.getMainHandItem().getItem());
        }
        return weapons;
    }

    private static Dwarf spawnDwarf(GameTestHelper helper, Item weapon, int x) {
        Dwarf dwarf = helper.spawn(EntityRegistry.DWARF.get(), x, 2, 10);
        dwarf.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
        return dwarf;
    }

    private static IronGolem spawnGolem(GameTestHelper helper, int x) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, x, 2, 10);
        // outlives the swings and skills of a whole test
        golem.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        golem.setHealth(1000);
        // a golem flung by Wind Burst takes the fight to the button that restarts the test run
        golem.getAttribute(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE).setBaseValue(1);
        return golem;
    }

    private static Dwarf spawnFighter(GameTestHelper helper, Item weapon, LivingEntity target) {
        Dwarf dwarf = spawnDwarf(helper, weapon, 8);
        dwarf.setTarget(target);
        holdSkills(dwarf, 1000);
        return dwarf;
    }

    private static void holdSkills(Dwarf dwarf, int ticks) {
        var cooldowns = SkillcastingData.get(dwarf).cooldowns();
        cooldowns.addCooldown(CQSpellRegistry.LEAP_SPELL.get(), CooldownInstance.of(ticks));
        ItemStack weapon = dwarf.getMainHandItem();
        if (CQSkillContainerUtils.has(weapon)) {
            for (var slot : CQSkillContainerUtils.get(weapon).getActiveSkills()) {
                cooldowns.addCooldown(slot.skillData().getHolder(), CooldownInstance.of(ticks));
            }
        }
    }

    private static void holdSkill(Dwarf dwarf, AbstractSkill skill) {
        SkillcastingData.get(dwarf).cooldowns().addCooldown(skill, CooldownInstance.of(1000));
    }

    private static void onCastStart(Dwarf dwarf, Consumer<CastContext> consumer) {
        NeoForge.EVENT_BUS.addListener(SkillCastEvent.PreCast.class, event -> {
            if (event.getCastContext().entityOwner() == dwarf) {
                consumer.accept(event.getCastContext());
            }
        });
    }

    private static void onCastComplete(Dwarf dwarf, Consumer<CastContext> consumer) {
        NeoForge.EVENT_BUS.addListener(SkillCastEvent.Complete.class, event -> {
            if (event.getCastContext().entityOwner() == dwarf) {
                consumer.accept(event.getCastContext());
            }
        });
    }

    private static void assertCastsOwnSkill(GameTestHelper helper, Item weapon, AbstractSkill skill, double minDistance, double maxDistance) {
        Dwarf dwarf = spawnDwarf(helper, weapon, 2);
        IronGolem golem = spawnGolem(helper, 18);
        dwarf.setTarget(golem);
        holdSkill(dwarf, CQSpellRegistry.LEAP_SPELL.get());
        List<AbstractSkill> skills = new ArrayList<>();
        List<Float> distances = new ArrayList<>();
        onCastStart(dwarf, context -> {
            skills.add(context.skill().value());
            distances.add(dwarf.distanceTo(golem));
        });
        helper.runAfterDelay(300, () -> {
            helper.assertFalse(skills.isEmpty(), "dwarf casts");
            helper.assertValueEqual(Set.copyOf(skills), Set.of(skill), "skills cast");
            for (float distance : distances) {
                helper.assertTrue(distance >= minDistance && distance <= maxDistance, "cast from " + distance);
            }
            helper.succeed();
        });
    }

    private static void assertArcherFights(GameTestHelper helper, Item bow, AbstractSkill skill, int distance, double arrowDamage, int interval) {
        // a stray arrow would fly on into another test
        for (int z = 0; z <= 20; z++) {
            for (int y = 2; y <= 9; y++) {
                helper.setBlock(20, y, z, Blocks.STONE);
            }
        }
        IronGolem golem = spawnGolem(helper, 17);
        Dwarf dwarf = spawnFighter(helper, bow, golem);
        dwarf.moveTo(golem.position().subtract(distance, 0, 0));
        dwarf.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        List<Integer> shots = new ArrayList<>();
        List<Float> damages = new ArrayList<>();
        List<CastContext> casts = new ArrayList<>();
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, event -> {
            if (casts.isEmpty() && event.getEntity() instanceof AbilityArrow arrow && arrow.getOwner() == dwarf) {
                shots.add(dwarf.tickCount);
                if (shots.size() == 3) {
                    SkillcastingData.get(dwarf).cooldowns().clear();
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, event -> {
            if (casts.isEmpty() && event.getEntity() == golem && event.getSource().getEntity() == dwarf) {
                damages.add(event.getNewDamage());
            }
        });
        onCastStart(dwarf, casts::add);
        helper.succeedWhen(() -> {
            helper.assertFalse(casts.isEmpty(), "dwarf casts");
            helper.assertValueEqual(casts.getFirst().skill().value(), skill, "skill cast");
            helper.assertValueEqual(casts.getFirst().getSkillLevel(), 2, "skill level");
            helper.assertValueEqual(shots.size(), 3, "shots before the skill");
            helper.assertValueEqual(shots.get(1) - shots.get(0), interval, "ticks between shots");
            helper.assertValueEqual(shots.get(2) - shots.get(1), interval, "ticks between shots");
            helper.assertFalse(damages.isEmpty(), "arrows hit");
            for (float damage : damages) {
                // an arrow that is not critical loses a little on its way
                helper.assertTrue(damage <= arrowDamage && damage > arrowDamage * 0.95, "arrow damage " + damage + " of " + arrowDamage);
            }
        });
    }

    private static void assertWaitsFiveSeconds(GameTestHelper helper, Item weapon, AbstractSkill skill) {
        Dwarf dwarf = spawnDwarf(helper, weapon, 8);
        dwarf.setTarget(spawnGolem(helper, 10));
        holdSkill(dwarf, CQSpellRegistry.LEAP_SPELL.get());
        int[] completed = new int[1];
        int[] wait = new int[1];
        onCastComplete(dwarf, context -> completed[0] = dwarf.tickCount);
        onCastStart(dwarf, context -> {
            if (completed[0] > 0 && wait[0] == 0) {
                wait[0] = dwarf.tickCount - completed[0];
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(wait[0] > 0, "skill is cast again");
            helper.assertTrue(wait[0] >= 100 && wait[0] <= 160, "cast again after " + wait[0] + " ticks");
        });
    }

    private static void assertNothingStartsInTheAir(GameTestHelper helper, Dwarf dwarf, AbstractSkill launch) {
        boolean[] flying = new boolean[1];
        boolean[] leftGround = new boolean[1];
        boolean[] wasSwinging = new boolean[1];
        List<AbstractSkill> castInAir = new ArrayList<>();
        onCastComplete(dwarf, context -> flying[0] |= context.skill().value() == launch);
        onCastStart(dwarf, context -> {
            if (flying[0]) {
                castInAir.add(context.skill().value());
            }
        });
        helper.onEachTick(() -> {
            if (flying[0]) {
                helper.assertTrue(castInAir.isEmpty(), "cast in the air");
                helper.assertFalse(dwarf.swinging && !wasSwinging[0], "swing in the air");
                leftGround[0] |= !dwarf.onGround();
                if (dwarf.onGround() || dwarf.isInLiquid()) {
                    helper.assertTrue(leftGround[0], "dwarf leaves the ground");
                    helper.succeed();
                }
            }
            wasSwinging[0] = dwarf.swinging;
        });
    }

    private static void onSwingHit(Dwarf dwarf, Consumer<LivingDamageEvent.Post> consumer) {
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, event -> {
            if (event.getSource().getDirectEntity() == dwarf && event.getSource().is(DamageTypes.MOB_ATTACK)) {
                consumer.accept(event);
            }
        });
    }

    private static void onFirstSwing(GameTestHelper helper, Dwarf dwarf, Runnable action) {
        boolean[] started = new boolean[1];
        helper.onEachTick(() -> {
            if (!started[0] && dwarf.swinging) {
                started[0] = true;
                action.run();
            }
        });
    }

    private static void assertSwing(GameTestHelper helper, Item weapon, float damage, int hitTick, int cycle) {
        Dwarf dwarf = spawnFighter(helper, weapon, spawnGolem(helper, 10));
        int[] swingStart = new int[1];
        List<Integer> hitTicks = new ArrayList<>();
        List<Float> damages = new ArrayList<>();
        onFirstSwing(helper, dwarf, () -> swingStart[0] = dwarf.tickCount);
        onSwingHit(dwarf, event -> {
            hitTicks.add(dwarf.tickCount);
            damages.add(event.getNewDamage());
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(hitTicks.size() >= 2, "two swing hits");
            helper.assertValueEqual(hitTicks.get(0) - swingStart[0], hitTick, "ticks from swing to hit");
            helper.assertValueEqual(hitTicks.get(1) - hitTicks.get(0), cycle, "ticks between hits");
            helper.assertValueEqual(damages.get(0), damage, "swing damage");
        });
    }

    private static void assertSweep(GameTestHelper helper, Item weapon, int hitTick, boolean hitsOther) {
        IronGolem target = spawnGolem(helper, 10);
        IronGolem other = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 11);
        Dwarf dwarf = spawnFighter(helper, weapon, target);
        // strafing and golems pushing each other would move the second golem out of the arc
        dwarf.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        target.setNoAi(true);
        other.setNoAi(true);
        int[] swingStart = new int[1];
        onFirstSwing(helper, dwarf, () -> swingStart[0] = dwarf.tickCount);
        helper.onEachTick(() -> {
            if (swingStart[0] > 0 && dwarf.tickCount == swingStart[0] + hitTick + 1) {
                helper.assertTrue(target.getHealth() < target.getMaxHealth(), "target is hurt");
                helper.assertValueEqual(other.getHealth() < other.getMaxHealth(), hitsOther, "other golem is hurt");
                helper.succeed();
            }
        });
    }

    private static void assertAttacksIn(GameTestHelper helper, Block fluid) {
        for (int x = 6; x <= 12; x++) {
            for (int z = 8; z <= 12; z++) {
                helper.setBlock(x, 2, z, fluid);
            }
        }
        Dwarf dwarf = spawnFighter(helper, ItemRegistry.DWARVEN_STEEL_WEAPONSET.warhammer().asItem(), spawnGolem(helper, 10));
        boolean[] hit = new boolean[1];
        onSwingHit(dwarf, event -> hit[0] = true);
        helper.succeedWhen(() -> helper.assertTrue(hit[0], "golem takes a swing hit"));
    }
}
