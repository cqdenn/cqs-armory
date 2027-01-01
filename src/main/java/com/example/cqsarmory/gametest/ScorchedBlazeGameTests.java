package com.example.cqsarmory.gametest;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.DamageData;
import com.example.cqsarmory.data.entity.ability.ThrownItemProjectile;
import com.example.cqsarmory.data.entity.living.ScorchedBlaze;
import com.example.cqsarmory.data.entity.living.ScorchedBlazeBounce;
import com.example.cqsarmory.data.entity.living.ScorchedBlazeDash;
import com.example.cqsarmory.data.entity.living.ScorchedBlazeFireTrail;
import com.example.cqsarmory.data.entity.living.ScorchedBlazeMove;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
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
        List<ScorchedBlazeSpecialType> manyRods = List.of(ScorchedBlazeSpecialType.FIRE_POOLS, ScorchedBlazeSpecialType.BULLET_HELL);
        List<ScorchedBlazeSpecialType> fewRods = List.of(ScorchedBlazeSpecialType.FIRE_POOLS, ScorchedBlazeSpecialType.CHARGED_FIREBALL);
        helper.assertValueEqual(blaze.castableSpecials(), manyRods, "specials with four rods");
        blaze.setRodHealth(0, 0);
        helper.assertValueEqual(blaze.castableSpecials(), manyRods, "specials with three rods");
        blaze.setRodHealth(1, 0);
        helper.assertValueEqual(blaze.castableSpecials(), fewRods, "specials with two rods");
        blaze.setRodHealth(2, 0);
        helper.assertValueEqual(blaze.castableSpecials(), fewRods, "specials with one rod");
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
            assertHealth(helper, blaze, 950f, "blaze health after a rod hit");
            blaze.hurt(blaze.damageSources().magic(), 100);
            assertHealth(helper, blaze, 910f, "blaze health after a blaze hit");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void overkillOnRodCostsBlazeHalfOfWhatWasLeft(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.setRodHealth(0, 30);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(40, () -> {
            rodEntity(blaze, 0).hurt(blaze.damageSources().magic(), 100);
            helper.assertFalse(blaze.isRodAlive(0), "rod is alive");
            assertHealth(helper, blaze, 985f, "blaze health");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void rodHitKillsBlaze(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.setHealth(10);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(40, () -> {
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            rodEntity(blaze, 0).hurt(blaze.damageSources().indirectMagic(player, player), 100);
            helper.assertTrue(blaze.isDeadOrDying(), "blaze is alive");
            helper.assertTrue(blaze.activeSpecial() == null, "special still active");
            helper.assertTrue(blaze.getKillCredit() == player, "kill credit is " + blaze.getKillCredit());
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
            assertHealth(helper, blaze, 995f, "blaze health");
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
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 160 + 2, () -> {
            helper.assertValueEqual(chargedFireballCount(helper, blaze), 1, "charged fireballs");
            helper.succeed();
        });
    }

    // Holds the blaze down like placeCeilingOverBlaze, clear of the fireball's path.
    private static void placeCeilingBehindFireball(GameTestHelper helper, int y) {
        for (BlockPos pos : BlockPos.betweenClosed(9, y, 8, 11, y, 10)) {
            helper.setBlock(pos, Blocks.STONE);
        }
    }

    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void chargedFireballDamageWithOneRod(GameTestHelper helper) {
        placeCeilingBehindFireball(helper, 6);
        assertChargedFireballDamage(helper, spawnBlaze(helper), 1);
    }

    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void chargedFireballDamageWithTwoRods(GameTestHelper helper) {
        placeCeilingBehindFireball(helper, 6);
        assertChargedFireballDamage(helper, spawnBlaze(helper), 2);
    }

    // From this height the fireball comes in over the golem's top edge.
    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void chargedFireballDamageFromAbove(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(9, 4, 9, 11, 4, 11)) {
            helper.setBlock(pos, Blocks.SOUL_SAND);
        }
        placeCeilingBehindFireball(helper, 9);
        assertChargedFireballDamage(helper, helper.spawnWithNoFreeWill(EntityRegistry.SCORCHED_BLAZE.get(), new Vec3(10.5, 4.875, 10.5)), 1);
    }

    private static void assertChargedFireballDamage(GameTestHelper helper, ScorchedBlaze blaze, int rods) {
        for (int rod = rods; rod < ScorchedBlaze.ROD_COUNT; rod++) {
            blaze.setRodHealth(rod, 0);
        }
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 16);
        golem.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        golem.setHealth(500);
        blaze.setTarget(golem);
        blaze.startSpecial(ScorchedBlazeSpecialType.CHARGED_FIREBALL);
        helper.runAfterDelay(ScorchedBlazeSpecialType.CHARGED_FIREBALL.durationTicks + 10, () -> {
            helper.assertValueEqual(golem.getHealth(), 400f, "golem health after the fireball");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void chargedFireballHitsItsTargetOnce(GameTestHelper helper) {
        placeCeilingBehindFireball(helper, 6);
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.setRodHealth(2, 0);
        blaze.setRodHealth(3, 0);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 16);
        blaze.setTarget(pig);
        List<Float> hits = new ArrayList<>();
        Consumer<LivingIncomingDamageEvent> dodge = event -> {
            if (event.getEntity() == pig) {
                hits.add(event.getOriginalAmount());
                event.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(dodge);
        blaze.startSpecial(ScorchedBlazeSpecialType.CHARGED_FIREBALL);
        helper.runAfterDelay(ScorchedBlazeSpecialType.CHARGED_FIREBALL.durationTicks + 10, () -> {
            NeoForge.EVENT_BUS.unregister(dodge);
            helper.assertValueEqual(hits, List.of(100f), "fireball hits on a target that dodges");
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
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 160 + 2, () -> {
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

    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void specialWaitsForAttack(GameTestHelper helper) {
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), 10, 2, 10);
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 14);
        golem.setInvulnerable(true);
        blaze.setTarget(golem);
        AtomicBoolean attackOver = new AtomicBoolean();
        helper.runAfterDelay(100, () -> blaze.startAttack(target -> attackOver.get()));
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(blaze.activeSpecial() == null, "special started during an attack");
            attackOver.set(true);
        });
        helper.runAfterDelay(204, () -> {
            helper.assertTrue(blaze.activeSpecial() != null, "no special after the attack");
            helper.assertTrue(blaze.activeAttack() == null, "attack still active");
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

    private static final int MOVE_START = 5;

    private static ScorchedBlaze spawnBlazeFacing(GameTestHelper helper, LivingEntity target, int z) {
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), 10, 2, z);
        blaze.setTarget(target);
        return blaze;
    }

    private static List<Float> recordTouchDamage(GameTestHelper helper, ScorchedBlaze blaze, LivingEntity target, int untilTick) {
        List<Float> hits = new ArrayList<>();
        Consumer<LivingIncomingDamageEvent> recorder = event -> {
            if (event.getEntity() == target && event.getSource().getDirectEntity() == blaze) {
                hits.add(event.getOriginalAmount());
            }
        };
        helper.runAfterDelay(MOVE_START, () -> NeoForge.EVENT_BUS.addListener(recorder));
        helper.runAfterDelay(untilTick, () -> NeoForge.EVENT_BUS.unregister(recorder));
        return hits;
    }

    private static List<FireField> recordFireFields(GameTestHelper helper, ScorchedBlaze blaze, ScorchedBlazeMove move, int untilTick) {
        List<FireField> fields = new ArrayList<>();
        Consumer<EntityJoinLevelEvent> recorder = event -> {
            if (event.getEntity() instanceof FireField field && field.getOwner() == blaze && blaze.activeAttack() == move) {
                fields.add(field);
            }
        };
        NeoForge.EVENT_BUS.addListener(recorder);
        helper.runAfterDelay(untilTick, () -> NeoForge.EVENT_BUS.unregister(recorder));
        return fields;
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void dashRunsAlongAxes(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlazeFacing(helper, helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 10), 4);
        ScorchedBlazeDash dash = new ScorchedBlazeDash(blaze);
        List<Vec3> positions = new ArrayList<>();
        helper.runAfterDelay(MOVE_START, () -> {
            positions.add(blaze.position());
            blaze.startAttack(dash);
        });
        helper.onEachTick(() -> {
            if (blaze.activeAttack() == dash) {
                positions.add(blaze.position());
            }
        });
        helper.runAfterDelay(120, () -> {
            List<Vec3> dashes = new ArrayList<>();
            boolean moving = false;
            for (int i = 1; i < positions.size(); i++) {
                Vec3 step = positions.get(i).subtract(positions.get(i - 1)).multiply(1, 0, 1);
                helper.assertTrue(Math.min(Math.abs(step.x), Math.abs(step.z)) < 1.0E-4, "diagonal step " + step);
                if (step.length() < 0.5) {
                    moving = false;
                } else if (moving) {
                    dashes.set(dashes.size() - 1, dashes.getLast().add(step));
                } else {
                    dashes.add(step);
                    moving = true;
                }
            }
            helper.assertTrue(dashes.size() >= 4 && dashes.size() <= 6, dashes.size() + " dashes");
            helper.assertTrue(dashes.getFirst().length() > 3.99, "first dash covers " + dashes.getFirst().length() + " blocks");
            helper.assertTrue(dashes.stream().mapToLong(length -> Math.round(length.length())).distinct().count() > 1, "every dash has the same length");
            for (int i = 0; i < dashes.size(); i++) {
                helper.assertTrue(dashes.get(i).length() < 12.01, "dash " + i + " covers " + dashes.get(i).length() + " blocks");
                helper.assertValueEqual(Math.abs(dashes.get(i).z) > 1, i % 2 == 0, "dash " + i + " runs north or south");
            }
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void dashTrailBecomesFireWall(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlazeFacing(helper, helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 10), 4);
        ScorchedBlazeDash dash = new ScorchedBlazeDash(blaze);
        List<FireField> trail = recordFireFields(helper, blaze, dash, 40);
        Vec3[] start = new Vec3[1];
        boolean[] firstDashOver = new boolean[1];
        helper.runAfterDelay(MOVE_START, () -> {
            start[0] = blaze.position();
            blaze.startAttack(dash);
        });
        helper.onEachTick(() -> {
            if (trail.isEmpty() || firstDashOver[0]) {
                return;
            }
            boolean dashing = blaze.position().subtract(new Vec3(blaze.xo, blaze.yo, blaze.zo)).horizontalDistance() > 0.5;
            for (int i = 0; i < trail.size(); i++) {
                ScorchedBlazeFireTrail piece = (ScorchedBlazeFireTrail) trail.get(i);
                double distance = piece.position().subtract(start[0]).horizontalDistance();
                helper.assertTrue(Math.abs(distance - (1 + 2 * i)) < 0.01, "piece " + i + " is " + distance + " blocks along the dash");
                helper.assertValueEqual(piece.getRadius(), 1f, "trail radius");
                helper.assertValueEqual(piece.isWall(), !dashing, "piece " + i + " is a wall");
                helper.assertValueEqual(piece.getDamage(), dashing ? 2f : 6f, "damage of piece " + i);
            }
            firstDashOver[0] = !dashing;
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(firstDashOver[0], "first dash still running");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void fireWallStandsThreeBlocksHighForFourSeconds(GameTestHelper helper) {
        ScorchedBlazeFireTrail trail = new ScorchedBlazeFireTrail(helper.getLevel(), spawnBlaze(helper));
        trail.setRadius(1);
        trail.setDamage(2);
        trail.setPos(helper.absoluteVec(new Vec3(16.5, 2, 16.5)));
        helper.getLevel().addFreshEntity(trail);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(16.5, 4, 16.5));
        pig.setNoGravity(true);
        helper.runAfterDelay(15, () -> {
            helper.assertFalse(wasHurt(pig), "pig above the trail was hurt");
            trail.becomeWall();
        });
        helper.runAfterDelay(30, () -> helper.assertTrue(wasHurt(pig), "pig in the wall was not hurt"));
        helper.runAfterDelay(90, () -> helper.assertFalse(trail.isRemoved(), "wall went out early"));
        helper.runAfterDelay(99, () -> {
            helper.assertTrue(trail.isRemoved(), "wall still burns");
            helper.succeed();
        });
    }

    private static List<PlayLevelSoundEvent.AtPosition> recordSounds(GameTestHelper helper, SoundEvent sound, int untilTick) {
        List<PlayLevelSoundEvent.AtPosition> sounds = new ArrayList<>();
        Consumer<PlayLevelSoundEvent.AtPosition> recorder = event -> {
            if (event.getSound().value() == sound && helper.getBounds().contains(event.getPosition())) {
                sounds.add(event);
            }
        };
        NeoForge.EVENT_BUS.addListener(recorder);
        helper.runAfterDelay(untilTick, () -> NeoForge.EVENT_BUS.unregister(recorder));
        return sounds;
    }

    @GameTest(template = "boss_arena")
    public static void dashSoundsLikeLowBreezeJump(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlazeFacing(helper, helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 10), 4);
        List<PlayLevelSoundEvent.AtPosition> sounds = recordSounds(helper, SoundEvents.BREEZE_JUMP, 12);
        helper.runAfterDelay(MOVE_START, () -> blaze.startAttack(new ScorchedBlazeDash(blaze)));
        helper.runAfterDelay(12, () -> {
            helper.assertValueEqual(sounds.stream().map(PlayLevelSoundEvent::getNewPitch).toList(), List.of(0.5f), "pitch of the first dash's sound");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void everyJumpSoundsLikeLowBreezeShot(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlazeFacing(helper, helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 10), 4);
        List<PlayLevelSoundEvent.AtPosition> sounds = recordSounds(helper, SoundEvents.BREEZE_SHOOT, 75);
        helper.runAfterDelay(MOVE_START, () -> blaze.startAttack(new ScorchedBlazeBounce(blaze)));
        helper.runAfterDelay(75, () -> {
            helper.assertValueEqual(sounds.stream().map(PlayLevelSoundEvent::getNewPitch).toList(), List.of(0.5f, 0.5f, 0.5f), "pitches of the jump sounds");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void bounceLandsWithExplosionSound(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlazeFacing(helper, helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 10), 4);
        ScorchedBlazeBounce bounce = new ScorchedBlazeBounce(blaze);
        List<FireField> pools = recordFireFields(helper, blaze, bounce, 35);
        List<PlayLevelSoundEvent.AtPosition> sounds = recordSounds(helper, SoundEvents.GENERIC_EXPLODE.value(), 35);
        helper.runAfterDelay(MOVE_START, () -> blaze.startAttack(bounce));
        helper.runAfterDelay(35, () -> {
            helper.assertValueEqual(sounds.size(), 1, "explosion sounds after one jump");
            helper.assertTrue(sounds.getFirst().getPosition().distanceTo(pools.getFirst().position()) < 0.5, "sound is away from the landing");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void dashLeavesNoFireInTheAir(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(8, 8, 2, 12, 8, 5)) {
            helper.setBlock(pos, Blocks.STONE_SLAB);
        }
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), new Vec3(10.5, 8.5, 4.5));
        blaze.setTarget(helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 14));
        ScorchedBlazeDash dash = new ScorchedBlazeDash(blaze);
        List<FireField> fields = recordFireFields(helper, blaze, dash, 14);
        helper.runAfterDelay(1, () -> blaze.startAttack(dash));
        helper.runAfterDelay(14, () -> {
            helper.assertFalse(fields.isEmpty(), "no trail");
            for (FireField field : fields) {
                helper.assertFalse(helper.getLevel().noCollision(field.getBoundingBox().move(0, -0.1, 0)), "trail in the air at " + helper.relativeVec(field.position()));
            }
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void dashHurtsOnTouch(GameTestHelper helper) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 7);
        ScorchedBlaze blaze = spawnBlazeFacing(helper, golem, 4);
        List<Float> hits = recordTouchDamage(helper, blaze, golem, 14);
        helper.runAfterDelay(MOVE_START, () -> blaze.startAttack(new ScorchedBlazeDash(blaze)));
        helper.runAfterDelay(14, () -> {
            helper.assertValueEqual(hits, List.of(25f), "touch damage in one dash");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void dashFromTheAirDoesNotHurtBlaze(GameTestHelper helper) {
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), 10, 8, 4);
        blaze.setTarget(helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 10));
        // Every fall is cancelled while the world is younger than 200 ticks.
        DamageData.get(blaze).cancelNextFall = -200;
        double floorTop = helper.absolutePos(new BlockPos(0, 2, 0)).getY();
        helper.runAfterDelay(2, () -> blaze.startAttack(new ScorchedBlazeDash(blaze)));
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(blaze.getY() - floorTop < 0.01, "dashing " + (blaze.getY() - floorTop) + " above the ground");
            helper.assertValueEqual(blaze.getHealth(), 1000f, "blaze health");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void dashStopsAtWall(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(5, 2, 8, 15, 6, 8)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        ScorchedBlaze blaze = spawnBlazeFacing(helper, helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 16), 4);
        double wall = helper.absolutePos(new BlockPos(0, 0, 8)).getZ();
        helper.runAfterDelay(MOVE_START, () -> blaze.startAttack(new ScorchedBlazeDash(blaze)));
        helper.runAfterDelay(MOVE_START + 6, () -> {
            helper.assertTrue(Math.abs(blaze.getBoundingBox().maxZ - wall) < 0.01, "blaze stopped " + (wall - blaze.getBoundingBox().maxZ) + " short of the wall");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void dashStepsUpOneBlock(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(5, 2, 8, 15, 2, 18)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        ScorchedBlaze blaze = spawnBlazeFacing(helper, helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 3, 16), 4);
        Vec3[] start = new Vec3[1];
        helper.runAfterDelay(MOVE_START, () -> {
            start[0] = blaze.position();
            blaze.startAttack(new ScorchedBlazeDash(blaze));
        });
        helper.runAfterDelay(MOVE_START + 8, () -> {
            helper.assertTrue(blaze.getZ() - start[0].z > 3.99, "dash over a step covers " + (blaze.getZ() - start[0].z) + " blocks");
            helper.assertValueEqual(blaze.getY(), (double) helper.absolutePos(new BlockPos(0, 3, 0)).getY(), "blaze height");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void bounceJumpsThreeTimes(GameTestHelper helper) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 10);
        golem.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        golem.setHealth(500);
        ScorchedBlaze blaze = spawnBlazeFacing(helper, golem, 5);
        double floorTop = helper.absolutePos(new BlockPos(0, 2, 0)).getY();
        ScorchedBlazeBounce bounce = new ScorchedBlazeBounce(blaze);
        List<FireField> pools = recordFireFields(helper, blaze, bounce, 95);
        double[] peak = new double[1];
        helper.runAfterDelay(MOVE_START, () -> blaze.startAttack(bounce));
        helper.onEachTick(() -> {
            if (blaze.activeAttack() == bounce) {
                peak[0] = Math.max(peak[0], blaze.getY() - floorTop);
            }
        });
        helper.runAfterDelay(95, () -> {
            helper.assertTrue(blaze.activeAttack() != bounce, "still bouncing");
            helper.assertValueEqual(pools.size(), 3, "pools");
            for (FireField pool : pools) {
                helper.assertValueEqual(pool.getRadius(), 3f, "pool radius");
                helper.assertValueEqual(pool.getDuration(), 100, "pool duration");
                helper.assertValueEqual(pool.getDamage(), 2f, "pool damage");
                helper.assertTrue(pool.isCircular(), "pool is square");
            }
            helper.assertTrue(peak[0] >= 3 && peak[0] <= 4, "jumped " + peak[0] + " blocks high");
            helper.assertValueEqual(blaze.getHealth(), 1000f, "blaze health");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void bounceKeepsItsHeightUnderHighTarget(GameTestHelper helper) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 11, 10);
        golem.setNoGravity(true);
        ScorchedBlaze blaze = spawnBlazeFacing(helper, golem, 4);
        double floorTop = helper.absolutePos(new BlockPos(0, 2, 0)).getY();
        double[] peak = new double[1];
        helper.runAfterDelay(MOVE_START, () -> blaze.startAttack(new ScorchedBlazeBounce(blaze)));
        helper.onEachTick(() -> peak[0] = Math.max(peak[0], blaze.getY() - floorTop));
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(Math.abs(peak[0] - 3.42) < 0.01, "jumped " + peak[0] + " blocks high");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void bounceLandsOnTarget(GameTestHelper helper) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 11);
        Vec3 aim = golem.position();
        ScorchedBlaze blaze = spawnBlazeFacing(helper, golem, 4);
        ScorchedBlazeBounce bounce = new ScorchedBlazeBounce(blaze);
        List<FireField> pools = recordFireFields(helper, blaze, bounce, 35);
        helper.runAfterDelay(MOVE_START, () -> blaze.startAttack(bounce));
        helper.runAfterDelay(35, () -> {
            helper.assertValueEqual(pools.size(), 1, "pools after one jump");
            double distance = pools.getFirst().position().subtract(aim).horizontalDistance();
            helper.assertTrue(distance < 0.5, "landed " + distance + " blocks from where the target stood");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void bounceLandsOnDiagonalTarget(GameTestHelper helper) {
        assertBounceLandsAt(helper, new Vec3(4.5, 2, 4.5), new Vec3(10.5, 2, 8.5));
    }

    @GameTest(template = "boss_arena")
    public static void bounceLandsOnTargetBehind(GameTestHelper helper) {
        assertBounceLandsAt(helper, new Vec3(14.5, 2, 15.5), new Vec3(9.5, 2, 6.5));
    }

    @GameTest(template = "boss_arena")
    public static void bounceLandsOnFarTarget(GameTestHelper helper) {
        assertBounceLandsAt(helper, new Vec3(3.5, 2, 3.5), new Vec3(17.5, 2, 14.5));
    }

    private static void assertBounceLandsAt(GameTestHelper helper, Vec3 start, Vec3 aim) {
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), start);
        blaze.setTarget(helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, aim));
        ScorchedBlazeBounce bounce = new ScorchedBlazeBounce(blaze);
        List<FireField> pools = recordFireFields(helper, blaze, bounce, 35);
        helper.runAfterDelay(MOVE_START, () -> blaze.startAttack(bounce));
        helper.runAfterDelay(35, () -> {
            helper.assertValueEqual(pools.size(), 1, "pools after one jump");
            Vec3 landing = helper.relativeVec(pools.getFirst().position());
            helper.assertTrue(landing.subtract(aim).horizontalDistance() < 0.5, "landed at " + landing + ", target stood at " + aim);
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void bounceHurtsOnTouch(GameTestHelper helper) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 11);
        ScorchedBlaze blaze = spawnBlazeFacing(helper, golem, 4);
        ScorchedBlazeBounce bounce = new ScorchedBlazeBounce(blaze);
        List<Float> hits = recordTouchDamage(helper, blaze, golem, 72);
        helper.runAfterDelay(MOVE_START, () -> blaze.startAttack(bounce));
        helper.runAfterDelay(72, () -> {
            helper.assertValueEqual(hits, List.of(40f, 40f, 40f), "touch damage in three jumps");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void blazeDashesOrBouncesThreeSecondsIn(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlazeFacing(helper, helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 10), 4);
        long[] firstMove = {-1};
        helper.onEachTick(() -> {
            if (firstMove[0] < 0 && blaze.activeAttack() instanceof ScorchedBlazeMove) {
                firstMove[0] = helper.getTick();
            }
        });
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(firstMove[0] >= 60 && firstMove[0] <= 90, "first dash or bounce at tick " + firstMove[0]);
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 300)
    public static void blazeWithoutRodsKeepsDashingAndBouncing(GameTestHelper helper) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 10, 2, 10);
        golem.setInvulnerable(true);
        ScorchedBlaze blaze = spawnBlazeFacing(helper, golem, 4);
        for (int rod = 0; rod < ScorchedBlaze.ROD_COUNT; rod++) {
            blaze.setRodHealth(rod, 0);
        }
        List<ScorchedBlazeMove> moves = new ArrayList<>();
        List<Long> starts = new ArrayList<>();
        helper.onEachTick(() -> {
            if (blaze.activeAttack() instanceof ScorchedBlazeMove move && !moves.contains(move)) {
                moves.add(move);
                starts.add(helper.getTick());
            }
        });
        helper.runAfterDelay(260, () -> {
            helper.assertValueEqual(moves.size(), 2, "dashes and bounces");
            long gap = starts.get(1) - starts.get(0);
            helper.assertTrue(gap >= 150 && gap <= 175, "second one started " + gap + " ticks after the first");
            helper.succeed();
        });
    }

    private static final List<TagKey<Item>> CURIO_TAGS = List.of(
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "booster")),
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "coating")),
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "quiver")),
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "brand")));

    static LootTable lootTable(GameTestHelper helper, String path) {
        return helper.getLevel().getServer().reloadableRegistries().getLootTable(
                ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, path)));
    }

    static int countCurios(List<ItemStack> drops) {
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
