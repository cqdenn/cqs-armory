package com.example.cqsarmory.gametest;

import com.example.cqsarmory.CqsArmory;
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
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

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

    private static int chargedFireballCount(GameTestHelper helper, ScorchedBlaze blaze) {
        return helper.getLevel().getEntitiesOfClass(MagicFireball.class, blaze.getBoundingBox().inflate(16), fireball -> fireball.getOwner() == blaze).size();
    }

    @GameTest(template = "boss_arena")
    public static void damageReductionScalesWithLiveRods(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.hurt(blaze.damageSources().magic(), 100);
        helper.assertValueEqual(blaze.getHealth(), 980f, "health after a hit with four rods");
        blaze.destroyRod(0);
        blaze.destroyRod(1);
        blaze.invulnerableTime = 0;
        helper.assertValueEqual(blaze.damageReduction(), 0.4f, "damage reduction with two rods");
        blaze.hurt(blaze.damageSources().magic(), 100);
        helper.assertValueEqual(blaze.getHealth(), 920f, "health after a hit with two rods");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void dockedRodHitDamagesBlaze(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.getParts()[0].hurt(blaze.damageSources().magic(), 100);
        helper.assertValueEqual(blaze.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH, "docked rod health");
        helper.assertValueEqual(blaze.getHealth(), 980f, "blaze health");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void blazeAndDockedRodSameTickHitOnce(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.hurt(blaze.damageSources().magic(), 100);
        blaze.getParts()[0].hurt(blaze.damageSources().magic(), 100);
        helper.assertValueEqual(blaze.getHealth(), 980f, "blaze health");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void destroyedRodHasNoHitbox(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.destroyRod(0);
        helper.assertFalse(blaze.getParts()[0].isPickable(), "destroyed rod is pickable");
        helper.assertFalse(blaze.getParts()[0].hurt(blaze.damageSources().magic(), 100), "destroyed rod took a hit");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void rodsSurviveSaveAndLoad(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.destroyRod(2);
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
        helper.assertValueEqual(blaze.bossBarTitle().getString(), "Scorched Blaze - 80% Damage Reduction", "boss bar title");
        blaze.destroyRod(0);
        helper.assertValueEqual(blaze.bossBarTitle().getString(), "Scorched Blaze - 60% Damage Reduction", "boss bar title");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void castableSpecialsFollowRodCount(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        helper.assertValueEqual(blaze.castableSpecials(), List.of(ScorchedBlazeSpecialType.values()), "specials with four rods");
        blaze.destroyRod(0);
        helper.assertTrue(blaze.castableSpecials().contains(ScorchedBlazeSpecialType.BULLET_HELL), "bullet hell not castable with three rods");
        blaze.destroyRod(1);
        helper.assertFalse(blaze.castableSpecials().contains(ScorchedBlazeSpecialType.BULLET_HELL), "bullet hell castable with two rods");
        helper.assertTrue(blaze.castableSpecials().contains(ScorchedBlazeSpecialType.FIRE_WALL), "fire wall not castable with two rods");
        blaze.destroyRod(2);
        helper.assertFalse(blaze.castableSpecials().contains(ScorchedBlazeSpecialType.FIRE_WALL), "fire wall castable with one rod");
        helper.assertTrue(blaze.castableSpecials().contains(ScorchedBlazeSpecialType.FIRE_FOUNTAIN), "fire fountain not castable with one rod");
        blaze.destroyRod(3);
        helper.assertTrue(blaze.castableSpecials().isEmpty(), "specials castable with no rods");
        helper.succeed();
    }

    @GameTest(template = "boss_arena", timeoutTicks = 400)
    public static void rodsFlyToRingAndBack(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        Vec3 center = blaze.position();
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(40, () -> {
            for (ScorchedBlazeRod rod : blaze.getParts()) {
                double distance = rod.position().subtract(center).horizontalDistance();
                helper.assertTrue(Math.abs(distance - ScorchedBlaze.RING_RADIUS) < 0.5, "rod " + rod.index + " is " + distance + " blocks from the center");
            }
        });
        helper.runAfterDelay(ScorchedBlazeSpecialType.FIRE_POOLS.durationTicks + 40, () -> {
            helper.assertTrue(blaze.activeSpecial() == null, "special still active");
            for (ScorchedBlazeRod rod : blaze.getParts()) {
                helper.assertTrue(rod.distanceTo(blaze) < 2, "rod " + rod.index + " did not dock");
            }
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void outRodTakesDamage(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(40, () -> {
            blaze.getParts()[0].hurt(blaze.damageSources().magic(), 100);
            helper.assertValueEqual(blaze.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH - 100, "rod health");
            helper.assertValueEqual(blaze.getHealth(), 1000f, "blaze health after a rod hit");
            blaze.hurt(blaze.damageSources().magic(), 100);
            helper.assertValueEqual(blaze.getHealth(), 980f, "blaze health after a blaze hit");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void rodHasInvulnerabilityTicks(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        ScorchedBlazeRod rod = blaze.getParts()[0];
        helper.runAfterDelay(40, () -> {
            rod.hurt(blaze.damageSources().magic(), 100);
            rod.hurt(blaze.damageSources().magic(), 150);
            helper.assertValueEqual(blaze.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH - 100, "rod health after a second hit within invulnerability ticks");
        });
        helper.runAfterDelay(40 + ScorchedBlazeRod.INVULNERABILITY_TICKS, () -> {
            rod.hurt(blaze.damageSources().magic(), 100);
            helper.assertValueEqual(blaze.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH - 200, "rod health after invulnerability ticks ran out");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void bleedingHitsRodEveryTime(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(40, () -> {
            ScorchedBlazeRod rod = blaze.getParts()[0];
            DamageSource bleeding = new DamageSource(blaze.damageSources().damageTypes.getHolderOrThrow(DamageTypes.BLEEDING));
            rod.hurt(bleeding, 100);
            rod.hurt(bleeding, 100);
            helper.assertValueEqual(blaze.getRodHealth(0), ScorchedBlaze.ROD_MAX_HEALTH - 200, "rod health after two bleeding hits");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void ownFireballPassesThroughRod(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        SmallMagicFireball[] fireball = new SmallMagicFireball[1];
        helper.runAfterDelay(40, () -> {
            ScorchedBlazeRod rod = blaze.getParts()[0];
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
            blaze.getParts()[0].hurt(blaze.damageSources().magic(), 100);
            ScorchedBlaze copy = new ScorchedBlaze(EntityRegistry.SCORCHED_BLAZE.get(), helper.getLevel());
            copy.load(blaze.saveWithoutId(new CompoundTag()));
            helper.assertTrue(copy.activeSpecial() == null, "special active after load");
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
            before[0] = blaze.getParts()[1].position();
            blaze.destroyRod(0);
        });
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(blaze.getParts()[1].position().distanceTo(before[0]) < 0.1, "rod 1 moved after rod 0 broke");
            helper.succeed();
        });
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
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void fireWallVanishesWithItsRod(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        Pig nextToDeadRod = helper.spawnWithNoFreeWill(EntityType.PIG, 14, 2, 14);
        Pig betweenLiveRods = helper.spawnWithNoFreeWill(EntityType.PIG, 14, 2, 6);
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_WALL);
        blaze.destroyRod(0);
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 20, () -> {
            helper.assertFalse(wasHurt(nextToDeadRod), "the wall to the destroyed rod burned a pig");
            helper.assertTrue(wasHurt(betweenLiveRods), "the wall between rods 1 and 2 did not burn a pig");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void fireWallTwoRodsOneWall(GameTestHelper helper) {
        ScorchedBlaze blaze = spawnBlaze(helper);
        blaze.destroyRod(0);
        blaze.destroyRod(1);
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
        helper.runAfterDelay(100, () -> blaze.destroyRod(0));
        helper.runAfterDelay(ScorchedBlaze.ROD_FLIGHT_TICKS + 200 + 2, () -> {
            helper.assertValueEqual(chargedFireballCount(helper, blaze), 0, "charged fireballs");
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
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 400)
    public static void blazeCyclesIntoSpecial(GameTestHelper helper) {
        ScorchedBlaze blaze = helper.spawn(EntityRegistry.SCORCHED_BLAZE.get(), 10, 2, 10);
        blaze.setTarget(helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 15));
        helper.succeedWhen(() -> helper.assertTrue(blaze.activeSpecial() != null, "no special started"));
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
    public static void rodsStandOnGroundBelowHoveringBlaze(GameTestHelper helper) {
        ScorchedBlaze blaze = helper.spawnWithNoFreeWill(EntityRegistry.SCORCHED_BLAZE.get(), 10, 5, 10);
        Vec3 center = blaze.position();
        double floorTop = helper.absolutePos(new BlockPos(0, 2, 0)).getY();
        blaze.startSpecial(ScorchedBlazeSpecialType.FIRE_POOLS);
        helper.runAfterDelay(40, () -> {
            for (ScorchedBlazeRod rod : blaze.getParts()) {
                helper.assertValueEqual(rod.getY(), floorTop, "rod " + rod.index + " height");
                double distance = rod.position().subtract(center).horizontalDistance();
                helper.assertTrue(Math.abs(distance - ScorchedBlaze.RING_RADIUS) < 0.5, "rod " + rod.index + " is " + distance + " blocks from the center");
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
            ScorchedBlazeRod rod = blaze.getParts()[0];
            double distance = rod.position().subtract(center).horizontalDistance();
            helper.assertTrue(distance < 4.5, "rod 0 is " + distance + " blocks out, past the wall");
            helper.assertTrue(helper.getLevel().noCollision(rod.getBoundingBox()), "rod 0 is inside a block");
            helper.assertTrue(Math.abs(blaze.getParts()[1].position().subtract(center).horizontalDistance() - ScorchedBlaze.RING_RADIUS) < 0.5, "rod 1 left its ring spot");
            helper.succeed();
        });
    }
}
