package com.example.cqsarmory.gametest;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.ability.ThrownItemProjectile;
import com.example.cqsarmory.data.entity.living.ScorchedBlaze;
import com.example.cqsarmory.data.entity.living.ScorchedBlazeRod;
import com.example.cqsarmory.data.entity.living.ScorchedBlazeSpecialType;
import com.example.cqsarmory.registry.DamageTypes;
import com.example.cqsarmory.registry.EntityRegistry;
import com.example.cqsarmory.registry.ItemRegistry;
import io.redspace.ironsspellbooks.entity.spells.fireball.MagicFireball;
import io.redspace.ironsspellbooks.entity.spells.fireball.SmallMagicFireball;
import io.redspace.ironsspellbooks.entity.spells.magma_ball.FireField;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

@GameTestHolder(CqsArmory.MODID)
@PrefixGameTestTemplate(false)
public class ScorchedBlazeGameTests {
    private static ScorchedBlaze spawnBlaze(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(EntityRegistry.SCORCHED_BLAZE.get(), 10, 2, 10);
    }

    private static ScorchedBlazeRod rodEntity(ScorchedBlaze blaze, int index) {
        return blaze.rodEntities().stream().filter(rod -> rod.getIndex() == index).findFirst().orElseThrow();
    }

    private static int chargedFireballCount(GameTestHelper helper, ScorchedBlaze blaze) {
        return helper.getLevel().getEntitiesOfClass(MagicFireball.class, blaze.getBoundingBox().inflate(16), fireball -> fireball.getOwner() == blaze).size();
    }

    private static void assertHealth(GameTestHelper helper, ScorchedBlaze blaze, float expected, String what) {
        helper.assertTrue(Math.abs(blaze.getHealth() - expected) < 0.01f, what + " is " + blaze.getHealth() + ", expected " + expected);
    }

    @GameTest(template = "boss_arena")
    public static void damageReductionScalesWithLiveRods(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.hurt(blaze.damageSources().magic(), 100);
        assertHealth(helper, blaze, 970.5f, "health after a hit with four rods");
        blaze.setRodHealth(0, 0);
        blaze.setRodHealth(1, 0);
        blaze.invulnerableTime = 0;
        helper.assertValueEqual(blaze.damageReduction(), 0.3f, "damage reduction with two rods");
        blaze.hurt(blaze.damageSources().magic(), 100);
        assertHealth(helper, blaze, 932f, "health after a hit with two rods");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void smallHitSkipsLimiter(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.hurt(blaze.damageSources().magic(), 50);
        assertHealth(helper, blaze, 980f, "blaze health");
        helper.succeed();
    }

    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void limiterStaysOffUntilSpecialEnds(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(40, () -> {
            blaze.rodEntities().forEach(ScorchedBlazeRod::kill);
            blaze.hurt(blaze.damageSources().magic(), 100);
            assertHealth(helper, blaze, 900f, "health after a hit during the special");
        });
        helper.runAfterDelay(ScorchedBlazeSpecialType.FIRE_POOLS.durationTicks + 5, () -> {
            blaze.hurt(blaze.damageSources().magic(), 100);
            assertHealth(helper, blaze, 852.5f, "health after a hit past the special");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void returningRodHitDamagesBlaze(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(ScorchedBlazeSpecialType.FIRE_POOLS.durationTicks + 3, () -> {
            ScorchedBlazeRod rod = rodEntity(blaze, 0);
            rod.hurt(blaze.damageSources().magic(), 100);
            helper.assertValueEqual(blaze.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH, "returning rod health");
            assertHealth(helper, blaze, 970.5f, "blaze health");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void killingReturningRodSparesBlaze(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(ScorchedBlazeSpecialType.FIRE_POOLS.durationTicks + 3, () -> {
            rodEntity(blaze, 0).kill();
            helper.assertFalse(blaze.isRodAlive(0), "killed rod is alive");
            assertHealth(helper, blaze, 1000f, "blaze health");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void blazeAndReturningRodSameTickHitOnce(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(ScorchedBlazeSpecialType.FIRE_POOLS.durationTicks + 3, () -> {
            blaze.hurt(blaze.damageSources().magic(), 100);
            rodEntity(blaze, 0).hurt(blaze.damageSources().magic(), 100);
            assertHealth(helper, blaze, 970.5f, "blaze health");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void onlyLiveRodsDeploy(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.setRodHealth(0, 0);
        helper.assertTrue(blaze.rodEntities().isEmpty(), "rods deployed outside a special");
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.assertValueEqual(blaze.rodEntities().stream().map(ScorchedBlazeRod::getIndex).sorted().toList(), List.of(1, 2, 3), "deployed rods");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void brokenRodVanishes(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        ScorchedBlazeRod rod = rodEntity(blaze, 0);
        helper.runAfterDelay(40, () -> {
            rod.hurt(blaze.damageSources().magic(), ScorchedBlaze.ROD_MAX_HEALTH);
            helper.assertFalse(blaze.isRodAlive(0), "rod 0 is alive");
            helper.assertValueEqual(blaze.liveRodCount(), 3, "live rods");
        });
        helper.runAfterDelay(42, () -> {
            helper.assertTrue(rod.isRemoved(), "broken rod still in the level");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void rodsVanishWithBlaze(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        List<ScorchedBlazeRod> rods = blaze.rodEntities();
        helper.runAfterDelay(40, blaze::discard);
        helper.runAfterDelay(42, () -> {
            helper.assertTrue(rods.stream().allMatch(ScorchedBlazeRod::isRemoved), "rods outlived the blaze");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void returningRodsJoinNextSpecial(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(ScorchedBlazeSpecialType.FIRE_POOLS.durationTicks + 3, () -> {
            blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
            helper.assertValueEqual(blaze.rodEntities().size(), ScorchedBlaze.ROD_COUNT, "deployed rods");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void nothingMovesRodOffItsSpot(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        ScorchedBlazeRod rod = rodEntity(blaze, 0);
        Vec3[] planted = new Vec3[1];
        helper.runAfterDelay(40, () -> {
            planted[0] = rod.position();
            rod.knockback(2, 1, 0);
            rod.setDeltaMovement(1, 1, 1);
            helper.assertFalse(rod.startRiding(helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 13), true), "rod rides a pig");
        });
        helper.runAfterDelay(41, () -> {
            helper.assertValueEqual(rod.position(), planted[0], "rod position");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void rodsSurviveSaveAndLoad(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.setRodHealth(2, 0);
        ScorchedBlaze copy = new ScorchedBlaze(EntityRegistry.SCORCHED_BLAZE.get(), helper.getLevel());
        copy.load(blaze.saveWithoutId(new CompoundTag()));
        helper.assertFalse(copy.isRodAlive(2), "destroyed rod alive after load");
        helper.assertTrue(copy.isRodAlive(0), "live rod dead after load");
        helper.assertValueEqual(copy.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH, "live rod health after load");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void bossBarShowsReduction(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        helper.assertValueEqual(blaze.bossBarTitle().getString(), "Scorched Blaze - 60% Damage Reduction", "boss bar title");
        blaze.setRodHealth(0, 0);
        helper.assertValueEqual(blaze.bossBarTitle().getString(), "Scorched Blaze - 45% Damage Reduction", "boss bar title");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void castableSpecialsFollowRodCount(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        helper.assertValueEqual(blaze.castableSpecials(), List.of(ScorchedBlazeSpecialType.FIRE_WALL, ScorchedBlazeSpecialType.FIRE_POOLS,
                ScorchedBlazeSpecialType.CHARGED_FIREBALL, ScorchedBlazeSpecialType.BULLET_HELL), "specials with four rods");
        blaze.setRodHealth(0, 0);
        helper.assertTrue(blaze.castableSpecials().contains(ScorchedBlazeSpecialType.BULLET_HELL), "bullet hell not castable with three rods");
        blaze.setRodHealth(1, 0);
        helper.assertFalse(blaze.castableSpecials().contains(ScorchedBlazeSpecialType.BULLET_HELL), "bullet hell castable with two rods");
        helper.assertTrue(blaze.castableSpecials().contains(ScorchedBlazeSpecialType.FIRE_WALL), "fire wall not castable with two rods");
        blaze.setRodHealth(2, 0);
        helper.assertValueEqual(blaze.castableSpecials(), List.of(ScorchedBlazeSpecialType.FIRE_POOLS, ScorchedBlazeSpecialType.CHARGED_FIREBALL), "specials with one rod");
        blaze.setRodHealth(3, 0);
        helper.assertTrue(blaze.castableSpecials().isEmpty(), "specials castable with no rods");
        helper.succeed();
    }

    @GameTest(template = "boss_arena", timeoutTicks = 400)
    public static void rodsFlyToRingAndBack(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        Vec3 center = blaze.position();
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(40, () -> {
            helper.assertValueEqual(blaze.rodEntities().size(), ScorchedBlaze.ROD_COUNT, "deployed rods");
            for (ScorchedBlazeRod rod : blaze.rodEntities()) {
                double distance = rod.position().subtract(center).horizontalDistance();
                helper.assertTrue(Math.abs(distance - ScorchedBlaze.RING_RADIUS) < 0.5, "rod " + rod.getIndex() + " is " + distance + " blocks from the center");
            }
        });
        helper.runAfterDelay(ScorchedBlazeSpecialType.FIRE_POOLS.durationTicks + 40, () -> {
            helper.assertTrue(blaze.activeSpecial() == null, "special still active");
            helper.assertTrue(blaze.rodEntities().isEmpty(), "rods did not dock");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void outRodTakesDamage(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(40, () -> {
            rodEntity(blaze, 0).hurt(blaze.damageSources().magic(), 100);
            helper.assertValueEqual(blaze.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH - 100, "rod health");
            helper.assertValueEqual(blaze.getHealth(), 1000f, "blaze health after a rod hit");
            blaze.hurt(blaze.damageSources().magic(), 100);
            assertHealth(helper, blaze, 960f, "blaze health after a blaze hit");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void rodDoesNotHeal(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        ScorchedBlazeRod rod = rodEntity(blaze, 0);
        rod.hurt(blaze.damageSources().magic(), 50);
        rod.heal(50);
        helper.assertValueEqual(blaze.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH - 50, "rod health");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void rodsVanishWhenBlazeTeleports(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        List<ScorchedBlazeRod> rods = blaze.rodEntities();
        helper.runAfterDelay(40, () -> blaze.teleportTo(blaze.getX(), blaze.getY() + 60, blaze.getZ()));
        helper.runAfterDelay(43, () -> {
            helper.assertTrue(rods.stream().allMatch(ScorchedBlazeRod::isRemoved), "rods stayed behind");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void rodsAreOnTheirSpotsWhenAttackStarts(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        ScorchedBlazeRod rod = rodEntity(blaze, 0);
        helper.runAfterDelay(10, () -> rod.setPos(rod.position().add(0, 12, 0)));
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 2, () -> {
            helper.assertValueEqual(rod.position(), blaze.ringPosition(0), "rod position");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void thrownSwordDamagesRod(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(40, () -> {
            ThrownItemProjectile sword = new ThrownItemProjectile(helper.getLevel(), new ItemStack(Items.IRON_SWORD), 0, 1);
            sword.setOwner(helper.spawnWithNoFreeWill(EntityType.PIG, 2, 2, 2));
            sword.setBaseDamage(10);
            sword.setWeaponItem(new ItemStack(Items.BOW));
            sword.setPos(rodEntity(blaze, 0).getBoundingBox().getCenter().add(2, 0, 0));
            sword.shoot(-1, 0, 0, 1, 0);
            helper.getLevel().addFreshEntity(sword);
        });
        helper.runAfterDelay(50, () -> {
            helper.assertValueEqual(blaze.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH - 10, "rod health");
            assertHealth(helper, blaze, 1000f, "blaze health");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void rodHasInvulnerabilityTicks(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        ScorchedBlazeRod rod = rodEntity(blaze, 0);
        helper.runAfterDelay(40, () -> {
            rod.hurt(blaze.damageSources().magic(), 50);
            rod.hurt(blaze.damageSources().magic(), 50);
            helper.assertValueEqual(blaze.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH - 50, "rod health after a second hit within invulnerability ticks");
        });
        helper.runAfterDelay(50, () -> {
            rod.hurt(blaze.damageSources().magic(), 50);
            helper.assertValueEqual(blaze.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH - 100, "rod health after invulnerability ticks ran out");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void bleedingHitsRodEveryTime(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(40, () -> {
            ScorchedBlazeRod rod = rodEntity(blaze, 0);
            DamageSource bleeding = new DamageSource(blaze.damageSources().damageTypes.getHolderOrThrow(DamageTypes.BLEEDING));
            rod.hurt(bleeding, 50);
            rod.hurt(bleeding, 50);
            helper.assertValueEqual(blaze.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH - 100, "rod health after two bleeding hits");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void ownFireballPassesThroughRod(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        SmallMagicFireball[] fireball = new SmallMagicFireball[1];
        helper.runAfterDelay(40, () -> {
            ScorchedBlazeRod rod = rodEntity(blaze, 0);
            Vec3 target = rod.getBoundingBox().getCenter();
            Vec3 start = target.add(2, 0, 0);
            fireball[0] = new SmallMagicFireball(helper.getLevel(), blaze);
            fireball[0].setPos(start);
            fireball[0].shoot(target.subtract(start).normalize(), 0.5f);
            helper.getLevel().addFreshEntity(fireball[0]);
        });
        helper.runAfterDelay(50, () -> {
            helper.assertValueEqual(blaze.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH, "rod health");
            helper.assertTrue(fireball[0].isAlive(), "fireball stopped at the rod");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void saveMidSpecialLoadsDocked(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(40, () -> {
            rodEntity(blaze, 0).hurt(blaze.damageSources().magic(), 100);
            ScorchedBlaze copy = new ScorchedBlaze(EntityRegistry.SCORCHED_BLAZE.get(), helper.getLevel());
            copy.load(blaze.saveWithoutId(new CompoundTag()));
            helper.assertTrue(copy.activeSpecial() == null, "special active after load");
            helper.assertFalse(rodEntity(blaze, 0).save(new CompoundTag()), "rod entity was saved");
            helper.assertValueEqual(copy.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH - 100, "rod health after load");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void destroyingRodMidSpecialKeepsOtherRodsInPlace(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        Vec3[] before = new Vec3[1];
        helper.runAfterDelay(40, () -> {
            before[0] = rodEntity(blaze, 1).position();
            rodEntity(blaze, 0).kill();
        });
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(rodEntity(blaze, 1).position().distanceTo(before[0]) < 0.1, "rod 1 moved after rod 0 broke");
            helper.succeed();
        });
    }

    private static void assertRodsUnhurt(GameTestHelper helper, ScorchedBlaze blaze) {
        for (int rod = 0; rod < ScorchedBlaze.ROD_COUNT; rod++) {
            helper.assertValueEqual(blaze.getRodHealth(rod), ScorchedBlaze.ROD_MAX_HEALTH, "rod " + rod + " health");
        }
    }

    private static boolean wasHurt(LivingEntity entity) {
        return entity.getHealth() < entity.getMaxHealth();
    }

    @GameTest(template = "boss_arena")
    public static void fireWallBurnsAlongRodLines(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        Pig onWall = helper.spawnWithNoFreeWill(EntityType.PIG, 14, 2, 14);
        Pig insideSquare = helper.spawnWithNoFreeWill(EntityType.PIG, 11, 2, 11);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_WALL);
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 20, () -> {
            helper.assertTrue(wasHurt(onWall), "pig on the wall between rods 0 and 1 was not burned");
            helper.assertFalse(wasHurt(insideSquare), "pig inside the square was burned");
            assertRodsUnhurt(helper, blaze);
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void fireWallVanishesWithItsRod(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        Pig nextToDeadRod = helper.spawnWithNoFreeWill(EntityType.PIG, 14, 2, 14);
        Pig betweenLiveRods = helper.spawnWithNoFreeWill(EntityType.PIG, 14, 2, 6);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_WALL);
        rodEntity(blaze, 0).kill();
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 20, () -> {
            helper.assertFalse(wasHurt(nextToDeadRod), "the wall to the destroyed rod burned a pig");
            helper.assertTrue(wasHurt(betweenLiveRods), "the wall between rods 1 and 2 did not burn a pig");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void fireWallTwoRodsOneWall(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.setRodHealth(0, 0);
        blaze.setRodHealth(1, 0);
        Pig onWall = helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 14);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_WALL);
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 20, () -> {
            helper.assertTrue(wasHurt(onWall), "pig on the wall between rods 2 and 3 was not burned");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void fireWallLetsArrowsThrough(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        Vec3 center = blaze.position();
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_WALL);
        Arrow[] arrow = new Arrow[1];
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 5, () -> {
            arrow[0] = new Arrow(EntityType.ARROW, helper.getLevel());
            arrow[0].setPos(center.add(2, 2, 2));
            arrow[0].shoot(1, 0, 1, 1.5f, 0);
            helper.getLevel().addFreshEntity(arrow[0]);
        });
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 9, () -> {
            Vec3 offset = arrow[0].position().subtract(center);
            helper.assertTrue(offset.x + offset.z > ScorchedBlaze.RING_RADIUS + 1, "arrow stopped at the wall, " + (offset.x + offset.z) + " along the diagonal");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void fountainBurnsNearbyMob(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_FOUNTAIN);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 15);
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "pig near rod 0 took no damage");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void poolsLeaveFireFields(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(ScorchedBlazeSpecialType.FIRE_POOLS.durationTicks, () -> {
            int fields = helper.getLevel().getEntitiesOfClass(FireField.class, blaze.getBoundingBox().inflate(16)).size();
            helper.assertTrue(fields >= 4, "only " + fields + " fire fields");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void chargedFireballFiresWhenNoRodBreaks(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.setTarget(helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 16));
        blaze.startSpecial(ScorchedBlazeSpecialType.CHARGED_FIREBALL);
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 200 + 2, () -> {
            helper.assertValueEqual(chargedFireballCount(helper, blaze), 1, "charged fireballs");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void chargedFireballFizzlesWhenRodBreaks(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.setTarget(helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 16));
        blaze.startSpecial(ScorchedBlazeSpecialType.CHARGED_FIREBALL);
        helper.runAfterDelay(100, () -> {
            rodEntity(blaze, 0).kill();
            helper.assertTrue(blaze.activeSpecial() == null, "special still active");
        });
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 200 + 2, () -> {
            helper.assertValueEqual(chargedFireballCount(helper, blaze), 0, "charged fireballs");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void chargedFireballEndsWhenRodBreaksInFlight(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.CHARGED_FIREBALL);
        helper.runAfterDelay(10, () -> {
            rodEntity(blaze, 0).kill();
            helper.assertTrue(blaze.activeSpecial() == null, "special still active");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void bulletHellFiresFromEachRod(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.setTarget(helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 13));
        AtomicInteger fireballs = new AtomicInteger();
        Consumer<EntityJoinLevelEvent> counter = event -> {
            if (event.getEntity() instanceof SmallMagicFireball fireball && fireball.getOwner() == blaze) {
                fireballs.incrementAndGet();
            }
        };
        NeoForge.EVENT_BUS.addListener(counter);
        blaze.startSpecial(ScorchedBlazeSpecialType.BULLET_HELL);
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 40, () -> {
            NeoForge.EVENT_BUS.unregister(counter);
            helper.assertTrue(fireballs.get() >= 4 * 8, "only " + fireballs.get() + " fireballs");
            assertRodsUnhurt(helper, blaze);
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 400)
    public static void blazeCyclesIntoSpecial(GameTestHelper helper) {
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), 10, 2, 10);
        blaze.setTarget(helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 15));
        helper.succeedWhen(() -> helper.assertTrue(blaze.activeSpecial() != null, "no special started"));
    }

    @GameTest(template = "boss_arena")
    public static void meleeLandsAfterWindup(GameTestHelper helper) {
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), 10, 2, 10);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 12);
        blaze.setTarget(pig);
        helper.runAfterDelay(6, () -> helper.assertFalse(wasHurt(pig), "pig hurt during the windup"));
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(wasHurt(pig), "pig not hurt after the windup");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void meleeMissesTargetThatLeft(GameTestHelper helper) {
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), 10, 2, 10);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 12);
        blaze.setTarget(pig);
        helper.runAfterDelay(6, () -> pig.moveTo(pig.position().add(0, 0, 6)));
        helper.runAfterDelay(16, () -> {
            helper.assertFalse(wasHurt(pig), "pig hurt out of reach");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void specialCancelsPendingHit(GameTestHelper helper) {
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), 10, 2, 10);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 12);
        blaze.setTarget(pig);
        helper.runAfterDelay(4, () -> blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS));
        helper.runAfterDelay(25, () -> {
            helper.assertFalse(wasHurt(pig), "pig hurt by an attack the special cancelled");
            helper.succeed();
        });
    }

    // Blazes hover up out of bite reach at random; a ceiling holds this one down.
    private static void placeCeilingOverBlaze(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(9, 6, 9, 11, 6, 11)) {
            helper.setBlock(pos, Blocks.STONE);
        }
    }

    @GameTest(template = "boss_arena")
    public static void burstFollowsSpinOutsideBiteReach(GameTestHelper helper) {
        placeCeilingOverBlaze(helper);
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), 10, 2, 10);
        blaze.setTarget(helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(10.5, 2, 14)));
        AtomicInteger fireballs = new AtomicInteger();
        Consumer<EntityJoinLevelEvent> counter = event -> {
            if (event.getEntity() instanceof SmallMagicFireball fireball && fireball.getOwner() == blaze) {
                fireballs.incrementAndGet();
            }
        };
        NeoForge.EVENT_BUS.addListener(counter);
        helper.runAfterDelay(50, () -> {
            NeoForge.EVENT_BUS.unregister(counter);
            helper.assertValueEqual(fireballs.get(), 3, "fireballs after the spin");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void biteFollowsSpin(GameTestHelper helper) {
        placeCeilingOverBlaze(helper);
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), 10, 2, 10);
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 12);
        blaze.setTarget(golem);
        helper.runAfterDelay(20, () -> helper.assertValueEqual(golem.getHealth(), 88f, "golem health after the spin"));
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(golem.getHealth() < 88f, "golem not bitten after the spin");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void burstWaitsForWindup(GameTestHelper helper) {
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), 10, 2, 4);
        blaze.setTarget(helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 17));
        AtomicInteger fireballs = new AtomicInteger();
        Consumer<EntityJoinLevelEvent> counter = event -> {
            if (event.getEntity() instanceof SmallMagicFireball fireball && fireball.getOwner() == blaze) {
                fireballs.incrementAndGet();
            }
        };
        NeoForge.EVENT_BUS.addListener(counter);
        helper.runAfterDelay(6, () -> helper.assertValueEqual(fireballs.get(), 0, "fireballs during the windup"));
        helper.runAfterDelay(30, () -> {
            NeoForge.EVENT_BUS.unregister(counter);
            helper.assertValueEqual(fireballs.get(), 3, "fireballs in the burst");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void fireballsLeaveFromMouth(GameTestHelper helper) {
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), 10, 2, 4);
        blaze.setTarget(helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 17));
        List<Double> distancesFromMouth = new ArrayList<>();
        Consumer<EntityJoinLevelEvent> recorder = event -> {
            if (event.getEntity() instanceof SmallMagicFireball fireball && fireball.getOwner() == blaze) {
                Vec3 mouth = blaze.position().add(0, 1.875, 0).add(Vec3.directionFromRotation(0, blaze.yBodyRot).scale(0.75));
                distancesFromMouth.add(fireball.getBoundingBox().getCenter().distanceTo(mouth));
            }
        };
        NeoForge.EVENT_BUS.addListener(recorder);
        helper.runAfterDelay(30, () -> {
            NeoForge.EVENT_BUS.unregister(recorder);
            helper.assertValueEqual(distancesFromMouth.size(), 3, "fireballs in the burst");
            helper.assertTrue(distancesFromMouth.stream().allMatch(distance -> distance < 0.01), "fireballs spawned " + distancesFromMouth + " blocks from the mouth");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void fireballBurstAtDistantTarget(GameTestHelper helper) {
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), 10, 2, 4);
        blaze.setTarget(helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 17));
        AtomicInteger fireballs = new AtomicInteger();
        Consumer<EntityJoinLevelEvent> counter = event -> {
            if (event.getEntity() instanceof SmallMagicFireball fireball && fireball.getOwner() == blaze) {
                fireballs.incrementAndGet();
            }
        };
        NeoForge.EVENT_BUS.addListener(counter);
        helper.succeedWhen(() -> {
            helper.assertTrue(fireballs.get() >= 3, "only " + fireballs.get() + " fireballs");
            NeoForge.EVENT_BUS.unregister(counter);
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void spinHitsMobOutsideBiteReach(GameTestHelper helper) {
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), 10, 2, 10);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(10.5, 2, 14));
        blaze.setTarget(pig);
        helper.succeedWhen(() -> helper.assertTrue(pig.getLastDamageSource() != null && pig.getLastDamageSource().getDirectEntity() == blaze && blaze.distanceTo(pig) > 3,
                "pig not hit directly by the blaze from outside bite reach"));
    }

    private static final List<TagKey<Item>> CURIO_TAGS = List.of(
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "booster")),
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "coating")),
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "quiver")),
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "brand")));

    private static LootTable lootTable(GameTestHelper helper, String path) {
        return helper.getLevel().getServer().reloadableRegistries().getLootTable(
                ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, path)));
    }

    private static int countCurios(List<ItemStack> drops) {
        return (int) drops.stream().filter(stack -> CURIO_TAGS.stream().anyMatch(stack::is)).count();
    }

    @GameTest(template = "boss_arena")
    public static void randomCurioPicksEachCategory(GameTestHelper helper) {
        LootTable table = lootTable(helper, "drop_random_cq_curio");
        Map<TagKey<Item>, Integer> picks = new HashMap<>();
        for (int roll = 0; roll < 400; roll++) {
            List<ItemStack> drops = table.getRandomItems(new LootParams.Builder(helper.getLevel()).create(LootContextParamSets.EMPTY));
            helper.assertValueEqual(drops.size(), 1, "items per roll");
            ItemStack drop = drops.getFirst();
            List<TagKey<Item>> tags = CURIO_TAGS.stream().filter(drop::is).toList();
            helper.assertValueEqual(tags.size(), 1, "curio categories of " + drop);
            picks.merge(tags.getFirst(), 1, Integer::sum);
        }
        for (TagKey<Item> tag : CURIO_TAGS) {
            helper.assertTrue(picks.getOrDefault(tag, 0) >= 50, tag.location() + " picked " + picks.getOrDefault(tag, 0) + " times in 400");
        }
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void scorchedBlazeDrops(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        LootTable table = lootTable(helper, "entities/scorched_blaze");
        for (int roll = 0; roll < 50; roll++) {
            List<ItemStack> drops = table.getRandomItems(new LootParams.Builder(helper.getLevel())
                    .withParameter(LootContextParams.THIS_ENTITY, blaze)
                    .withParameter(LootContextParams.ORIGIN, blaze.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, blaze.damageSources().magic())
                    .create(LootContextParamSets.ENTITY));
            int ingots = drops.stream().filter(stack -> stack.is(ItemRegistry.BLAZING_WEAPONSET.ingot().get().asItem())).mapToInt(ItemStack::getCount).sum();
            int rods = drops.stream().filter(stack -> stack.is(Items.BLAZE_ROD)).mapToInt(ItemStack::getCount).sum();
            int powder = drops.stream().filter(stack -> stack.is(Items.BLAZE_POWDER)).mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(ingots >= 3 && ingots <= 6, ingots + " blazing ingots");
            helper.assertTrue(rods >= 4 && rods <= 8, rods + " blaze rods");
            helper.assertTrue(powder >= 6 && powder <= 12, powder + " blaze powder");
            helper.assertValueEqual(countCurios(drops), 1, "curios per roll");
        }
        helper.succeed();
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void specialStopsWhenBlazeDies(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        AtomicInteger fireballsAfterDeath = new AtomicInteger();
        Consumer<EntityJoinLevelEvent> counter = event -> {
            if (event.getEntity() instanceof SmallMagicFireball fireball && fireball.getOwner() == blaze && blaze.isDeadOrDying()) {
                fireballsAfterDeath.incrementAndGet();
            }
        };
        NeoForge.EVENT_BUS.addListener(counter);
        blaze.startSpecial(ScorchedBlazeSpecialType.BULLET_HELL);
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 5, blaze::kill);
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 20, () -> {
            NeoForge.EVENT_BUS.unregister(counter);
            helper.assertTrue(blaze.activeSpecial() == null, "special active after death");
            helper.assertValueEqual(fireballsAfterDeath.get(), 0, "fireballs after death");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void blazeKilledByItsOwnFireWallHit(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        Pig onWall = helper.spawnWithNoFreeWill(EntityType.PIG, 14, 2, 14);
        Consumer<LivingIncomingDamageEvent> killAttacker = event -> {
            if (event.getEntity() == onWall) {
                blaze.kill();
            }
        };
        NeoForge.EVENT_BUS.addListener(killAttacker);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_WALL);
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 5, () -> {
            NeoForge.EVENT_BUS.unregister(killAttacker);
            helper.assertTrue(blaze.isDeadOrDying(), "blaze still alive");
            helper.assertTrue(blaze.activeSpecial() == null, "special still active");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void rodsStandOnGroundBelowHoveringBlaze(GameTestHelper helper) {
        ScorchedBlaze blaze = helper.spawnWithNoFreeWill(EntityRegistry.SCORCHED_BLAZE.get(), 10, 5, 10);
        Vec3 center = blaze.position();
        double floorTop = helper.absolutePos(new BlockPos(0, 2, 0)).getY();
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(40, () -> {
            for (ScorchedBlazeRod rod : blaze.rodEntities()) {
                helper.assertValueEqual(rod.getY(), floorTop, "rod " + rod.getIndex() + " height");
                double distance = rod.position().subtract(center).horizontalDistance();
                helper.assertTrue(Math.abs(distance - ScorchedBlaze.RING_RADIUS) < 0.5, "rod " + rod.getIndex() + " is " + distance + " blocks from the center");
            }
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void rodStopsShortOfWall(GameTestHelper helper) {
        for (int x = 4; x <= 16; x++) {
            for (int y = 2; y <= 8; y++) {
                helper.setBlock(x, y, 15, Blocks.STONE);
            }
        }
        ScorchedBlaze blaze = spawnBlaze(helper);
        Vec3 center = blaze.position();
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(40, () -> {
            ScorchedBlazeRod rod = rodEntity(blaze, 0);
            double distance = rod.position().subtract(center).horizontalDistance();
            helper.assertTrue(distance < 4.5, "rod 0 is " + distance + " blocks out, past the wall");
            helper.assertTrue(helper.getLevel().noCollision(rod.getBoundingBox()), "rod 0 is inside a block");
            helper.assertTrue(Math.abs(rodEntity(blaze, 1).position().subtract(center).horizontalDistance() - ScorchedBlaze.RING_RADIUS) < 0.5, "rod 1 left its ring spot");
            helper.succeed();
        });
    }
}
