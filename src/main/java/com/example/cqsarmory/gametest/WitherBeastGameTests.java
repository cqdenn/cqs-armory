package com.example.cqsarmory.gametest;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.goals.WitherBeastAbilityGoal;
import com.example.cqsarmory.data.entity.goals.WitherBeastCasterGoal;
import com.example.cqsarmory.data.entity.goals.WitherBeastMechAttackGoal;
import com.example.cqsarmory.data.entity.goals.WitherBeastMechAttackGoal.Attack;
import com.example.cqsarmory.data.entity.living.WitherBeast;
import com.example.cqsarmory.data.entity.living.WitherBeast.Stage;
import com.example.cqsarmory.data.entity.living.WitherBeastAbility;
import com.example.cqsarmory.data.entity.living.WitherBeastBonePile;
import com.example.cqsarmory.data.entity.living.WitherBeastRib;
import com.example.cqsarmory.data.entity.living.WitherBeastSkeleton;
import com.example.cqsarmory.registry.AttributeRegistry;
import com.example.cqsarmory.registry.EntityRegistry;
import com.example.cqsarmory.registry.ItemRegistry;
import com.example.cqsarmory.registry.MobEffectRegistry;
import com.mojang.authlib.GameProfile;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.util.CameraShakeData;
import io.redspace.ironsspellbooks.api.util.CameraShakeManager;
import io.redspace.ironsspellbooks.entity.spells.blood_slash.BloodSlashProjectile;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.skillcasting.api.event.SkillCastEvent;
import io.redspace.skillcasting.data.AbstractSkill;
import io.redspace.skillcasting.relation.Allyship;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static io.redspace.ironsspellbooks.api.registry.AttributeRegistry.BLOOD_SPELL_POWER;
import static io.redspace.ironsspellbooks.api.registry.AttributeRegistry.EVOCATION_SPELL_POWER;
import static io.redspace.ironsspellbooks.api.registry.AttributeRegistry.SPELL_POWER;

@GameTestHolder(CqsArmory.MODID)
@PrefixGameTestTemplate(false)
public class WitherBeastGameTests {
    private static final float LETHAL = 10000;

    private static WitherBeast spawnBeast(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 10, 2, 10);
    }

    private static void hit(WitherBeast beast, float damage) {
        beast.invulnerableTime = 0;
        beast.hurt(beast.damageSources().magic(), damage);
    }

    private static CompoundTag save(WitherBeast beast) {
        return beast.saveWithoutId(new CompoundTag());
    }

    private static WitherBeast load(GameTestHelper helper, CompoundTag tag) {
        WitherBeast beast = new WitherBeast(EntityRegistry.WITHER_BEAST.get(), helper.getLevel());
        beast.load(tag);
        return beast;
    }

    private static void assertHealth(GameTestHelper helper, WitherBeast beast, float expected, String what) {
        helper.assertTrue(Math.abs(beast.getHealth() - expected) < 0.01f, what + " is " + beast.getHealth() + ", expected " + expected);
    }

    @GameTest(template = "boss_arena")
    public static void limiterInBothStages(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        hit(beast, 100);
        assertHealth(helper, beast, 952.5f, "mech health");
        beast.setStage(Stage.CASTER);
        hit(beast, 100);
        assertHealth(helper, beast, 342f, "caster health");
        helper.succeed();
    }

    @GameTest(batch = "wither_beast_damage", template = "boss_arena")
    public static void bothStagesTakeAnOrdinaryHitAlike(GameTestHelper helper) {
        Pig attacker = helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 14);
        Map<Stage, Float> taken = new EnumMap<>(Stage.class);
        for (Stage stage : List.of(Stage.MECH, Stage.CASTER)) {
            WitherBeast beast = spawnBeast(helper);
            beast.setStage(stage);
            beast.hurt(beast.damageSources().mobAttack(attacker), 20);
            taken.put(stage, beast.getMaxHealth() - beast.getHealth());
        }
        helper.assertValueEqual(taken.get(Stage.CASTER), taken.get(Stage.MECH), "damage the caster takes from a hit of 20");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void mechBecomesCaster(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        hit(beast, LETHAL);
        helper.assertValueEqual(beast.getStage(), Stage.COLLAPSING, "stage at 0 health");
        helper.assertFalse(beast.isDeadOrDying(), "beast died with the mech");
        assertHealth(helper, beast, 400f, "health after the mech's end");
        helper.assertValueEqual(beast.getMaxHealth(), 400f, "max health after the mech's end");
        hit(beast, 100);
        assertHealth(helper, beast, 400f, "health after a hit during the collapse");
        helper.runAfterDelay(WitherBeast.COLLAPSE_TICKS - 5, () -> helper.assertValueEqual(beast.getStage(), Stage.COLLAPSING, "stage late in the collapse"));
        helper.runAfterDelay(WitherBeast.COLLAPSE_TICKS + 1, () -> {
            helper.assertValueEqual(beast.getStage(), Stage.CASTER, "stage after the collapse");
            helper.assertTrue(beast.isNoGravity(), "caster has gravity");
            helper.assertTrue(beast.getBoundingBox().getYsize() < 2, "caster is " + beast.getBoundingBox().getYsize() + " tall");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void everyCollapseTakesTwoSeconds(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        beast.setStage(Stage.COLLAPSING);
        int secondCollapse = WitherBeast.COLLAPSE_TICKS + 1;
        helper.runAfterDelay(secondCollapse, () -> {
            helper.assertValueEqual(beast.getStage(), Stage.CASTER, "stage after the first collapse");
            beast.setStage(Stage.COLLAPSING);
        });
        helper.runAfterDelay(secondCollapse + WitherBeast.COLLAPSE_TICKS - 5, () -> {
            helper.assertValueEqual(beast.getStage(), Stage.COLLAPSING, "stage late in the second collapse");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void bossBarShowsCustomName(GameTestHelper helper) throws ReflectiveOperationException {
        WitherBeast beast = spawnBeast(helper);
        beast.setCustomName(Component.literal("Bones"));
        Field bossEvent = WitherBeast.class.getDeclaredField("bossEvent");
        bossEvent.setAccessible(true);
        for (WitherBeast named : List.of(beast, load(helper, save(beast)))) {
            helper.assertValueEqual(((ServerBossEvent) bossEvent.get(named)).getName().getString(), "Bones", "name on the boss bar");
        }
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void loadedChargeStaysInRange(GameTestHelper helper) {
        CompoundTag tag = save(spawnBeast(helper));
        tag.putFloat("SoulCharge", 500);
        helper.assertValueEqual(load(helper, tag).getSoulCharge(), 100f, "charge loaded from 500");
        tag.putFloat("SoulCharge", -5);
        helper.assertValueEqual(load(helper, tag).getSoulCharge(), 0f, "charge loaded from -5");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void killEndsHimInEveryStage(GameTestHelper helper) {
        for (Stage stage : Stage.values()) {
            WitherBeast beast = spawnBeast(helper);
            beast.setStage(stage);
            beast.kill();
            helper.assertTrue(beast.isDeadOrDying(), "/kill spared him as " + stage);
        }
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void voidEndsTheMech(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        beast.setHealth(1);
        beast.hurt(beast.damageSources().fellOutOfWorld(), 4);
        helper.assertTrue(beast.isDeadOrDying(), "the void spared the mech");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void killLateInCollapseLasts(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        hit(beast, LETHAL);
        helper.runAfterDelay(WitherBeast.COLLAPSE_TICKS - 5, beast::kill);
        helper.runAfterDelay(WitherBeast.COLLAPSE_TICKS + 5, () -> {
            helper.assertTrue(beast.isDeadOrDying(), "the end of the collapse revived him");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void saveKeepsHim(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        beast.setHealth(650);
        CompoundTag tag = save(beast);
        tag.putFloat("SoulCharge", 60);
        tag.putInt("LostPieces", 3);
        WitherBeast mech = load(helper, save(load(helper, tag)));
        helper.assertValueEqual(mech.getStage(), Stage.MECH, "stage after load");
        assertHealth(helper, mech, 650f, "mech health after load");
        helper.assertValueEqual(mech.getSoulCharge(), 60f, "soul charge after load");
        helper.assertValueEqual(mech.lostPieces(), 3, "lost pieces after load");

        beast.setStage(Stage.CASTER);
        beast.setHealth(150);
        WitherBeast caster = load(helper, save(beast));
        helper.assertValueEqual(caster.getStage(), Stage.CASTER, "caster's stage after load");
        assertHealth(helper, caster, 150f, "caster health after load");

        beast.setStage(Stage.COLLAPSING);
        WitherBeast collapsed = load(helper, save(beast));
        helper.assertValueEqual(collapsed.getStage(), Stage.CASTER, "stage after a load during the collapse");
        assertHealth(helper, collapsed, 400f, "health after a load during the collapse");
        helper.assertTrue(collapsed.isNoGravity(), "caster has gravity after a load during the collapse");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void arrowsGoWithTheMech(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        beast.setArrowCount(12);
        beast.setStage(Stage.COLLAPSING);
        helper.assertValueEqual(beast.getArrowCount(), 12, "arrows in the falling mech");
        beast.setStage(Stage.CASTER);
        helper.assertValueEqual(beast.getArrowCount(), 0, "arrows in the caster");
        helper.succeed();
    }

    private static int count(List<ItemStack> drops, Item item) {
        return drops.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = "boss_arena")
    public static void drops(GameTestHelper helper) {
        // 5 standard deviations to each side of 250
        assertDrops(helper, 0, 181, 319);
    }

    @GameTest(template = "boss_arena")
    public static void lootingAddsToTheDrops(GameTestHelper helper) {
        // and of 400
        assertDrops(helper, 3, 323, 477);
    }

    private static void assertDrops(GameTestHelper helper, int looting, int fewestSkulls, int mostSkulls) {
        WitherBeast beast = spawnBeast(helper);
        FakePlayer killer = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "killer"));
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.LOOTING), looting);
        killer.setItemInHand(InteractionHand.MAIN_HAND, sword);
        LootTable table = ScorchedBlazeGameTests.lootTable(helper, "entities/wither_beast");
        IntSummaryStatistics ingots = new IntSummaryStatistics();
        IntSummaryStatistics vials = new IntSummaryStatistics();
        IntSummaryStatistics skulls = new IntSummaryStatistics();
        for (int roll = 0; roll < 1000; roll++) {
            List<ItemStack> drops = table.getRandomItems(new LootParams.Builder(helper.getLevel())
                    .withParameter(LootContextParams.THIS_ENTITY, beast)
                    .withParameter(LootContextParams.ORIGIN, beast.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, beast.damageSources().playerAttack(killer))
                    .withParameter(LootContextParams.ATTACKING_ENTITY, killer)
                    .create(LootContextParamSets.ENTITY));
            ingots.accept(count(drops, ItemRegistry.WITHERSTEEL_WEAPONSET.ingot().get().asItem()));
            vials.accept(count(drops, io.redspace.ironsspellbooks.registries.ItemRegistry.BLOOD_VIAL.get()));
            skulls.accept(count(drops, Items.WITHER_SKELETON_SKULL));
            helper.assertValueEqual(ScorchedBlazeGameTests.countCurios(drops), 1, "curios per roll");
        }
        helper.assertTrue(ingots.getMin() == 3 && ingots.getMax() == 6 + looting, "withersteel ingots " + ingots);
        helper.assertTrue(vials.getMin() == 4 && vials.getMax() == 8 + looting, "blood vials " + vials);
        helper.assertTrue(skulls.getSum() >= fewestSkulls && skulls.getSum() <= mostSkulls, "skulls " + skulls);
        helper.succeed();
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void onlyTheCasterDrops(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "killer"));
        beast.hurt(beast.damageSources().playerAttack(player), LETHAL);
        helper.runAfterDelay(WitherBeast.COLLAPSE_TICKS + 5, () -> {
            helper.assertValueEqual(beast.getStage(), Stage.CASTER, "stage after the collapse");
            helper.assertEntityNotPresent(EntityType.ITEM);
            beast.setHealth(1);
            beast.hurt(beast.damageSources().playerAttack(player), LETHAL);
            helper.succeedWhen(() -> helper.assertItemEntityPresent(io.redspace.ironsspellbooks.registries.ItemRegistry.BLOOD_VIAL.get()));
        });
    }

    @GameTest(template = "boss_arena")
    public static void bossBarRefills(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        beast.setHealth(500);
        helper.assertValueEqual(beast.bossBarProgress(), 0.5f, "boss bar at half the mech's health");
        beast.setStage(Stage.COLLAPSING);
        helper.assertValueEqual(beast.bossBarProgress(), 0f, "boss bar during the collapse");
        beast.setStage(Stage.CASTER);
        helper.assertValueEqual(beast.bossBarProgress(), 1f, "boss bar at the start of the caster");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void immunities(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        beast.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 4));
        beast.hurt(beast.damageSources().lava(), 10);
        beast.moveTo(beast.position().add(0, 2, 0));
        beast.fallDistance = 30;
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(beast.onGround(), "beast has not landed");
            assertHealth(helper, beast, 1000f, "mech health");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void resistsKnockback(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        beast.knockback(1, -1, 0);
        double speed = beast.getDeltaMovement().x;
        helper.assertTrue(Math.abs(speed - 0.1) < 1e-6, "knocked back at " + speed);
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void boatLeavesCasterAlone(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        beast.setStage(Stage.CASTER);
        helper.spawn(EntityType.BOAT, 10, 2, 10);
        helper.onEachTick(() -> helper.assertFalse(beast.isPassenger(), "rides the boat"));
        helper.runAfterDelay(40, helper::succeed);
    }

    @GameTest(template = "boss_arena")
    public static void portalLeavesMechAlone(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        helper.setBlock(10, 2, 10, Blocks.NETHER_PORTAL);
        helper.runAfterDelay(40, () -> {
            helper.assertBlockPresent(Blocks.NETHER_PORTAL, 10, 2, 10);
            helper.assertFalse(beast.isRemoved(), "gone through the portal");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void collapseWithoutTarget(GameTestHelper helper) {
        WitherBeast beast = helper.spawn(EntityRegistry.WITHER_BEAST.get(), 10, 2, 10);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, 10, 2, 15);
        beast.setTarget(pig);
        hit(beast, LETHAL);
        helper.runAfterDelay(10, pig::discard);
        helper.runAfterDelay(WitherBeast.COLLAPSE_TICKS + 1, () -> {
            helper.assertValueEqual(beast.getStage(), Stage.CASTER, "stage after the collapse");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void onlyTheMechIsSoulPowered(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        helper.assertFalse(beast.isSoulPowered(), "soul powered with no charge");
        beast.setHealth(199);
        helper.assertTrue(beast.isSoulPowered(), "not soul powered below 20% health");

        CompoundTag charged = save(spawnBeast(helper));
        charged.putFloat("SoulCharge", 100);
        WitherBeast mech = load(helper, charged);
        helper.assertTrue(mech.isSoulPowered(), "not soul powered at full charge");
        mech.setStage(Stage.CASTER);
        mech.setHealth(1);
        helper.assertValueEqual(mech.getSoulCharge(), 0f, "caster's soul charge");
        helper.assertFalse(mech.isSoulPowered(), "caster is soul powered");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void killedMechGoesDark(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        beast.setSoulCharge(60);
        beast.kill();
        helper.assertValueEqual(beast.getSoulCharge(), 0f, "charge of a killed mech");
        helper.assertFalse(beast.isSoulPowered(), "a killed mech is soul powered");
        helper.succeed();
    }

    private static final Map<Attack, Map<Integer, Float>> DAMAGE_BY_TICK = Map.of(
            Attack.OVERHEAD, Map.of(26, 40f),
            Attack.SWIPE, Map.of(16, 40f),
            Attack.BACKHAND, Map.of(16, 40f),
            Attack.THREE_HIT_COMBO, Map.of(20, 40f, 40, 40f, 60, 40f),
            Attack.CLAW, Map.of(13, 24f),
            Attack.KICK, Map.of(17, 40f),
            Attack.LEAPING_STRIKE, Map.of(28, 40f),
            Attack.SPIN, Map.of(20, 20f, 30, 20f, 40, 20f, 50, 20f, 60, 20f, 70, 20f, 80, 20f, 90, 20f, 100, 20f, 110, 20f)
    );

    private static final Set<Attack> IN_REACH = EnumSet.complementOf(EnumSet.of(Attack.LEAPING_STRIKE));

    private record Swing(Attack attack, int start, Map<Integer, Float> hits, Set<LivingEntity> victims) {
        int end() {
            return start + attack.animation.lengthInTicks;
        }
    }

    private static <T extends Mob> T spawnTarget(GameTestHelper helper, EntityType<T> type, int x, int y) {
        return spawnTarget(helper, type, x, y, 10);
    }

    static <T extends Mob> T spawnTarget(GameTestHelper helper, EntityType<T> type, int x, int y, int z) {
        T target = helper.spawnWithNoFreeWill(type, x, y, z);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        target.setHealth(1000);
        return target;
    }

    private static WitherBeast spawnFighter(GameTestHelper helper, int x, LivingEntity target) {
        WitherBeast beast = helper.spawn(EntityRegistry.WITHER_BEAST.get(), x, 2, 10);
        beast.setTarget(target);
        holdAbilities(beast);
        return beast;
    }

    private static void holdAbilities(WitherBeast beast) {
        for (WitherBeastAbility ability : WitherBeastAbility.values()) {
            beast.setAbilityCooldown(ability, Integer.MAX_VALUE);
        }
    }

    private static WitherBeastMechAttackGoal attackGoal(WitherBeast beast) {
        return (WitherBeastMechAttackGoal) beast.goalSelector.getAvailableGoals().stream()
                .filter(goal -> goal.getGoal() instanceof WitherBeastMechAttackGoal)
                .findFirst().orElseThrow().getGoal();
    }

    static void onEnd(GameTestHelper helper, Runnable action) {
        helper.testInfo.addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo test) {
            }

            @Override
            public void testPassed(GameTestInfo test, GameTestRunner runner) {
                action.run();
            }

            @Override
            public void testFailed(GameTestInfo test, GameTestRunner runner) {
                action.run();
            }

            @Override
            public void testAddedForRerun(GameTestInfo test, GameTestInfo rerun, GameTestRunner runner) {
            }
        });
    }

    private static List<Swing> recordSwings(GameTestHelper helper, WitherBeast beast) {
        WitherBeastMechAttackGoal goal = attackGoal(beast);
        List<Swing> swings = new ArrayList<>();
        boolean[] wasMeleeing = new boolean[1];
        helper.onEachTick(() -> {
            if (goal.isMeleeing() && !wasMeleeing[0]) {
                Attack attack = Arrays.stream(Attack.values()).filter(a -> a.animation == goal.currentAttack).findFirst().orElseThrow();
                swings.add(new Swing(attack, beast.tickCount, new TreeMap<>(), new HashSet<>()));
            }
            wasMeleeing[0] = goal.isMeleeing();
        });
        Consumer<LivingDamageEvent.Post> onDamage = event -> {
            if (event.getSource().getDirectEntity() == beast) {
                Swing swing = swings.getLast();
                swing.hits.merge(beast.tickCount - swing.start, event.getNewDamage(), Float::sum);
                swing.victims.add(event.getEntity());
                event.getEntity().setHealth(event.getEntity().getMaxHealth());
            }
        };
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, onDamage);
        onEnd(helper, () -> NeoForge.EVENT_BUS.unregister(onDamage));
        return swings;
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void attacksTakeTheirTime(GameTestHelper helper) {
        Map<Attack, Integer> lengths = Arrays.stream(Attack.values()).collect(Collectors.toMap(attack -> attack, attack -> attack.animation.lengthInTicks));
        helper.assertValueEqual(lengths, Map.of(Attack.OVERHEAD, 46, Attack.SWIPE, 32, Attack.BACKHAND, 32, Attack.THREE_HIT_COMBO, 76,
                Attack.CLAW, 26, Attack.KICK, 34, Attack.LEAPING_STRIKE, 100, Attack.SPIN, 182), "lengths");
        helper.succeed();
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 8000)
    public static void hitsOnlyOnHitTicks(GameTestHelper helper) {
        WitherBeast beast = spawnFighter(helper, 7, spawnTarget(helper, EntityType.IRON_GOLEM, 10, 2));
        List<Swing> swings = recordSwings(helper, beast);
        helper.succeedWhen(() -> {
            Set<Attack> seen = new HashSet<>();
            for (Swing swing : swings) {
                if (beast.tickCount >= swing.end()) {
                    seen.add(swing.attack);
                    helper.assertValueEqual(swing.hits, DAMAGE_BY_TICK.get(swing.attack), "damage by tick of " + swing.attack);
                }
            }
            helper.assertValueEqual(seen, IN_REACH, "attacks seen");
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 300)
    public static void otherDamageDoesNotCancelHis(GameTestHelper helper) {
        IronGolem golem = spawnTarget(helper, EntityType.IRON_GOLEM, 10, 2);
        WitherBeast beast = spawnFighter(helper, 7, golem);
        List<Swing> swings = recordSwings(helper, beast);
        helper.onEachTick(() -> {
            golem.setHealth(1000);
            golem.invulnerableTime = 0;
            golem.hurt(golem.damageSources().magic(), 50);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(swings.size() > 2, swings.size() + " attacks");
            for (Swing swing : swings.subList(0, 2)) {
                helper.assertValueEqual(swing.hits, DAMAGE_BY_TICK.get(swing.attack), "damage by tick of " + swing.attack);
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 8000)
    public static void hitsOnlyWhatHisAttackCovers(GameTestHelper helper) {
        IronGolem target = spawnTarget(helper, EntityType.IRON_GOLEM, 13, 2, 10);
        Pig inFront = spawnTarget(helper, EntityType.PIG, 13, 2, 12);
        Pig behind = spawnTarget(helper, EntityType.PIG, 7, 2, 10);
        Pig ally = spawnTarget(helper, EntityType.PIG, 12, 2, 8);
        WitherBeast beast = spawnFighter(helper, 10, target);
        Vec3 spot = beast.position();
        for (Mob mob : List.of(target, inFront, behind, ally)) {
            mob.setNoAi(true);
        }
        Scoreboard scoreboard = helper.getLevel().getScoreboard();
        PlayerTeam team = scoreboard.addPlayerTeam("wither_beast_allies");
        onEnd(helper, () -> scoreboard.removePlayerTeam(team));
        team.setAllowFriendlyFire(false);
        scoreboard.addPlayerToTeam(beast.getScoreboardName(), team);
        scoreboard.addPlayerToTeam(ally.getScoreboardName(), team);
        List<Swing> swings = recordSwings(helper, beast);
        Map<Attack, Set<LivingEntity>> expected = Map.of(
                Attack.OVERHEAD, Set.of(target),
                Attack.SWIPE, Set.of(target, inFront),
                Attack.BACKHAND, Set.of(target, inFront)
        );
        Set<Attack> seen = new HashSet<>();
        helper.onEachTick(() -> {
            beast.setPos(spot);
            if (swings.isEmpty()) {
                return;
            }
            Swing swing = swings.getLast();
            if (expected.containsKey(swing.attack) && beast.tickCount == swing.end()) {
                helper.assertValueEqual(swing.victims, expected.get(swing.attack), "victims of " + swing.attack);
                seen.add(swing.attack);
            }
            if (seen.equals(expected.keySet())) {
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 8000)
    public static void handsAndFeetSoundLikeBone(GameTestHelper helper) {
        WitherBeast beast = spawnFighter(helper, 7, spawnTarget(helper, EntityType.IRON_GOLEM, 10, 2));
        List<Swing> swings = recordSwings(helper, beast);
        Map<Attack, Set<String>> sounds = new EnumMap<>(Attack.class);
        WitherBeastSkeletonGameTests.listen(helper, PlayLevelSoundEvent.AtPosition.class, event -> {
            boolean isBone = event.getSound().value() == SoundEvents.SKELETON_HURT && event.getOriginalPitch() == 0.7f;
            boolean isBlade = event.getSound().value() == SoundRegistry.GENERIC_BLADE_SWING.get();
            if (event.getPosition().equals(beast.position()) && (isBone || isBlade)) {
                sounds.computeIfAbsent(swings.getLast().attack, key -> new HashSet<>()).add(isBone ? "bone" : "blade");
            }
        });
        helper.succeedWhen(() -> {
            for (Attack attack : IN_REACH) {
                boolean byHandOrFoot = Set.of(Attack.CLAW, Attack.KICK).contains(attack);
                helper.assertValueEqual(sounds.getOrDefault(attack, Set.of()), Set.of(byHandOrFoot ? "bone" : "blade"), "sounds of " + attack);
            }
        });
    }

    private record Heard(SoundEvent sound, float volume, float pitch, int tick) {
        boolean isAt(float volume, float pitch) {
            return this.volume == volume && this.pitch == pitch;
        }
    }

    private static List<Heard> recordSounds(GameTestHelper helper, WitherBeast beast) {
        List<Heard> sounds = new ArrayList<>();
        WitherBeastSkeletonGameTests.listen(helper, PlayLevelSoundEvent.AtPosition.class, event -> {
            if (helper.getBounds().contains(event.getPosition())) {
                sounds.add(new Heard(event.getSound().value(), event.getOriginalVolume(), event.getOriginalPitch(), beast.tickCount));
            }
        });
        return sounds;
    }

    private static List<Heard> heard(List<Heard> sounds, SoundEvent sound) {
        return sounds.stream().filter(heard -> heard.sound == sound).toList();
    }

    private static void assertHeard(GameTestHelper helper, List<Heard> sounds, SoundEvent sound, int times, float pitch) {
        List<Heard> heard = heard(sounds, sound);
        helper.assertValueEqual(heard.size(), times, "times " + sound.getLocation() + " is heard");
        helper.assertTrue(heard.stream().allMatch(one -> one.isAt(1, pitch)), heard + " is not at volume 1 and pitch " + pitch);
    }

    @GameTest(batch = "wither_beast_sounds", template = "boss_arena", timeoutTicks = 150)
    public static void stepsSoundWithHisStride(GameTestHelper helper) {
        WitherBeast beast = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 2, 2, 10);
        List<Heard> sounds = recordSounds(helper, beast);
        double[] walked = new double[1];
        helper.onEachTick(() -> {
            beast.getNavigation().moveTo(beast.getX() + 5, beast.getY(), beast.getZ(), 1);
            walked[0] += Mth.length(beast.getX() - beast.xo, beast.getZ() - beast.zo);
            if (walked[0] >= 12) {
                List<Heard> steps = heard(sounds, SoundEvents.WITHER_SKELETON_STEP);
                helper.assertTrue(Math.abs(steps.size() - 12 / 2.875) <= 1, steps.size() + " steps in 12 blocks");
                assertHeard(helper, sounds, SoundEvents.WITHER_SKELETON_STEP, steps.size(), 0.7f);
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_sounds", template = "boss_arena")
    public static void casterHasNoSteps(GameTestHelper helper) {
        WitherBeast beast = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 2, 2, 10);
        beast.setStage(Stage.CASTER);
        List<Heard> sounds = recordSounds(helper, beast);
        helper.onEachTick(() -> beast.setDeltaMovement(0.5, -0.1, 0));
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(beast.onGround(), "he does not brush the ground");
            helper.assertValueEqual(heard(sounds, SoundEvents.WITHER_SKELETON_STEP).size(), 0, "steps");
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_sounds", template = "boss_arena")
    public static void ambientSoundsOnlyInTheMech(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        List<Heard> sounds = recordSounds(helper, beast);
        beast.playAmbientSound();
        assertHeard(helper, sounds, SoundEvents.WITHER_SKELETON_AMBIENT, 1, 0.8f);
        for (Stage stage : List.of(Stage.COLLAPSING, Stage.CASTER)) {
            beast.setStage(stage);
            beast.playAmbientSound();
            helper.assertValueEqual(sounds.size(), 1, "sounds as " + stage);
        }
        helper.succeed();
    }

    @GameTest(batch = "wither_beast_souls", template = "boss_arena")
    public static void soulsSoundLikeBreezeInhale(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        List<Heard> sounds = recordSounds(helper, beast);
        helper.spawn(EntityType.PIG, 10, 2, 13).kill();
        assertHeard(helper, sounds, SoundEvents.BREEZE_INHALE, 1, 0.5f);
        beast.setStage(Stage.CASTER);
        helper.spawn(EntityType.PIG, 10, 2, 13).kill();
        assertHeard(helper, sounds, SoundEvents.BREEZE_INHALE, 1, 0.5f);
        helper.succeed();
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", timeoutTicks = 200)
    public static void ribSnapsAndLands(GameTestHelper helper) {
        assertRibSounds(helper, false);
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", timeoutTicks = 200)
    public static void soulRibSnapsAndLands(GameTestHelper helper) {
        assertRibSounds(helper, true);
    }

    private static void assertRibSounds(GameTestHelper helper, boolean soul) {
        WitherBeast beast = spawnFighter(helper, 3, spawnSteadyGolem(helper, 14));
        beast.setSoulCharge(soul ? 100 : 0);
        List<Heard> sounds = recordSounds(helper, beast);
        readyHive(beast);
        int soulTimes = soul ? 1 : 0;
        onTickSinceCast(helper, beast, tick -> {
            if (tick == 9) {
                sounds.clear();
            } else if (tick == 10) {
                assertHeard(helper, sounds, SoundEvents.WITHER_SKELETON_STEP, 1, 0.8f);
                assertHeard(helper, sounds, SoundEvents.BREEZE_HURT, soulTimes, 0.6f);
            } else if (tick > 22 && !skeletons(beast).isEmpty()) {
                assertHeard(helper, sounds, SoundEvents.POINTED_DRIPSTONE_LAND, 1, 0.8f);
                assertHeard(helper, sounds, SoundEvents.BREEZE_JUMP, soulTimes, 0.5f);
                assertHeard(helper, sounds, SoundRegistry.RAISE_DEAD_FINISH.get(), 1, 1);
                assertHeard(helper, sounds, SoundEvents.TRIDENT_HIT_GROUND, 0, 1);
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", timeoutTicks = 500)
    public static void everyRibSkeletonSoundsLikeRaiseDead(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        beast.setTarget(spawnSteadyGolem(helper, 17));
        List<Heard> sounds = recordSounds(helper, beast);
        throwRib(helper, beast, new Vec3(15.5, 2, 10.5), false);
        onTickSinceLanding(helper, beast, tick -> {
            if (tick == 290) {
                assertHeard(helper, sounds, SoundRegistry.RAISE_DEAD_FINISH.get(), 1, 1);
            } else if (tick == 301) {
                assertHeard(helper, sounds, SoundRegistry.RAISE_DEAD_FINISH.get(), 2, 1);
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_sounds", template = "boss_arena")
    public static void noRoomToRiseNoSound(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        List<Heard> sounds = recordSounds(helper, beast);
        BlockPos cell = new BlockPos(16, 2, 16);
        for (BlockPos pos : BlockPos.betweenClosed(cell.offset(-1, 0, -1), cell.offset(1, 1, 1))) {
            helper.setBlock(pos, pos.equals(cell) ? Blocks.AIR : Blocks.STONE);
        }
        WitherBeastSkeleton.spawn(helper.getLevel(), beast, helper.absoluteVec(new Vec3(16.5, 2, 16.5)), 1, false);
        helper.assertValueEqual(skeletons(beast).size(), 0, "skeletons without room");
        assertHeard(helper, sounds, SoundRegistry.RAISE_DEAD_FINISH.get(), 0, 1);
        helper.succeed();
    }

    @GameTest(batch = "wither_beast_sounds", template = "boss_arena")
    public static void pilesSoundAsTheyFormAndRise(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        List<Heard> sounds = recordSounds(helper, beast);
        hit(beast, 1109);
        assertHeard(helper, sounds, SoundEvents.SKELETON_DEATH, 3, 0.5f);
        assertHeard(helper, sounds, SoundRegistry.RAISE_DEAD_FINISH.get(), 0, 1);
        beast.setStage(Stage.COLLAPSING);
        helper.assertValueEqual(skeletons(beast).size(), 9, "skeletons");
        assertHeard(helper, sounds, SoundRegistry.RAISE_DEAD_FINISH.get(), 3, 1);
        helper.succeed();
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 500)
    public static void hoversInSilence(GameTestHelper helper) {
        // he can neither see nor reach the golem
        buildRoom(helper, 2);
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), golem);
        List<Heard> sounds = recordSounds(helper, beast);
        Map<Integer, Vec3> places = new HashMap<>();
        helper.onEachTick(() -> places.put(beast.tickCount, beast.position()));
        helper.runAfterDelay(400, () -> {
            for (Heard flight : heard(sounds, SoundEvents.BREEZE_DEFLECT)) {
                if (places.containsKey(flight.tick - 1) && places.containsKey(flight.tick + 5)) {
                    double flown = places.get(flight.tick - 1).distanceTo(places.get(flight.tick + 5));
                    helper.assertTrue(flown > 0.5, "sounds like a flight on tick " + flight.tick + " but moves " + flown + " blocks");
                }
            }
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 1500)
    public static void casterSoundsByPattern(GameTestHelper helper) {
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), golem);
        List<SpellCast> casts = recordSpells(helper, beast, golem);
        List<Heard> sounds = recordSounds(helper, beast);
        helper.runAfterDelay(1400, () -> {
            List<Heard> cackles = heard(sounds, SoundEvents.WITCH_AMBIENT);
            Set<Float> pitches = new HashSet<>();
            int lastCast = 0;
            for (List<SpellCast> pattern : patterns(casts)) {
                int before = lastCast;
                int first = pattern.getFirst().tick;
                int last = pattern.getLast().tick;
                List<Heard> own = cackles.stream().filter(cackle -> cackle.tick >= before && cackle.tick <= first).toList();
                helper.assertValueEqual(own.size(), 1, "cackles before the pattern on tick " + first);
                helper.assertTrue(own.getFirst().isAt(1, 2), own + " is not at volume 1 and pitch 2");
                int start = own.getFirst().tick;
                for (Heard flight : heard(sounds, SoundEvents.BREEZE_DEFLECT)) {
                    boolean isBetween = flight.tick > before && flight.tick < start;
                    if (isBetween || flight.tick > start && flight.tick < last) {
                        helper.assertTrue(flight.isAt(1, isBetween ? 0.5f : 1.5f), flight + ", with a pattern from tick " + start + " to " + last);
                        pitches.add(flight.pitch);
                    }
                }
                lastCast = last;
            }
            helper.assertValueEqual(pitches, Set.of(0.5f, 1.5f), "pitches of his flight");
            helper.succeed();
        });
    }

    private static void listenForShakes(GameTestHelper helper, WitherBeast beast, Consumer<CameraShakeData> onShake) {
        Set<CameraShakeData> seen = new HashSet<>(CameraShakeManager.cameraShakeData);
        helper.onEachTick(() -> {
            for (CameraShakeData shake : CameraShakeManager.cameraShakeData) {
                if (seen.add(shake) && ((Vec3) read(shake, "origin")).distanceTo(beast.position()) < 8) {
                    onShake.accept(shake);
                }
            }
        });
    }

    private static Object read(CameraShakeData shake, String name) {
        try {
            Field field = CameraShakeData.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(shake);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 8000)
    public static void heavyHitsShakeTheGround(GameTestHelper helper) {
        WitherBeast beast = spawnFighter(helper, 7, spawnTarget(helper, EntityType.IRON_GOLEM, 10, 2));
        List<Swing> swings = recordSwings(helper, beast);
        Map<Swing, Map<Integer, Float>> shakes = new HashMap<>();
        listenForShakes(helper, beast, shake -> shakes.computeIfAbsent(swings.getLast(), key -> new HashMap<>())
                .put(beast.tickCount - swings.getLast().start, (Float) read(shake, "magnitude")));
        Map<Attack, Map<Integer, Float>> expected = Map.of(Attack.OVERHEAD, Map.of(26, 3f), Attack.THREE_HIT_COMBO, Map.of(60, 3f));
        helper.succeedWhen(() -> {
            Set<Attack> seen = new HashSet<>();
            for (Swing swing : swings) {
                if (beast.tickCount >= swing.end()) {
                    seen.add(swing.attack);
                    helper.assertValueEqual(shakes.getOrDefault(swing, Map.of()), expected.getOrDefault(swing.attack, Map.of()), "shakes by tick of " + swing.attack);
                }
            }
            helper.assertValueEqual(seen, IN_REACH, "attacks seen");
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 450)
    public static void onlyHisAxeReachesPastFourBlocks(GameTestHelper helper) {
        WitherBeast beast = spawnFighter(helper, 7, spawnTarget(helper, EntityType.IRON_GOLEM, 12, 2));
        beast.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        List<Swing> swings = recordSwings(helper, beast);
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(hasHit(swings), "his axe does not reach 5 blocks");
            Set<Attack> attacks = swings.stream().map(Swing::attack).collect(Collectors.toSet());
            attacks.retainAll(Set.of(Attack.CLAW, Attack.KICK));
            helper.assertValueEqual(attacks, Set.of(), "attacks at 5 blocks by hand or foot");
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 200)
    public static void leavesCorpseAlone(GameTestHelper helper) {
        IronGolem golem = spawnTarget(helper, EntityType.IRON_GOLEM, 10, 2);
        // goals are checked every second tick, on even ticks for one of the two and on odd ones for the other
        for (int x : new int[]{5, 15}) {
            WitherBeast beast = spawnFighter(helper, x, golem);
            beast.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            List<Swing> swings = recordSwings(helper, beast);
            helper.runAfterDelay(130, () -> helper.assertValueEqual(swings.size(), 1, "attacks"));
        }
        helper.runAfterDelay(10, golem::kill);
        helper.runAfterDelay(131, helper::succeed);
    }

    // the last combo may still be under way, so it is left out
    private static List<List<Attack>> combos(List<Swing> swings) {
        List<List<Attack>> combos = new ArrayList<>();
        for (int i = 0; i < swings.size(); i++) {
            if (i == 0 || swings.get(i).start - swings.get(i - 1).end() > 1) {
                combos.add(new ArrayList<>());
            }
            combos.getLast().add(swings.get(i).attack);
        }
        return combos.subList(0, Math.max(0, combos.size() - 1));
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 1050)
    public static void combosFollowTheList(GameTestHelper helper) {
        WitherBeast beast = spawnFighter(helper, 7, spawnTarget(helper, EntityType.IRON_GOLEM, 10, 2));
        List<Swing> swings = recordSwings(helper, beast);
        helper.runAfterDelay(1000, () -> {
            helper.assertFalse(swings.isEmpty(), "no attack in 1000 ticks");
            for (int i = 1; i < swings.size(); i++) {
                int pause = swings.get(i).start - swings.get(i - 1).end();
                helper.assertTrue(pause <= 1 || pause >= 15 && pause <= 25, pause + " ticks between combos");
            }
            List<List<Attack>> combos = combos(swings);
            // at a target in reach no leap follows the kick
            Set<List<Attack>> listed = WitherBeastMechAttackGoal.COMBOS.stream()
                    .map(combo -> combo.stream().filter(IN_REACH::contains).toList())
                    .collect(Collectors.toSet());
            listed.add(List.of(Attack.SPIN));
            helper.assertTrue(combos.size() >= 4, "only " + combos.size() + " combos in 1000 ticks");
            for (int i = 0; i < combos.size(); i++) {
                helper.assertTrue(listed.contains(combos.get(i)), combos.get(i) + " is not a combo");
                helper.assertTrue(i == 0 || !combos.get(i).equals(combos.get(i - 1)), combos.get(i) + " twice in a row");
            }
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 900)
    public static void waitsTwentySecondsBetweenLeaps(GameTestHelper helper) {
        WitherBeast beast = spawnFighter(helper, 3, spawnTarget(helper, EntityType.IRON_GOLEM, 12, 2));
        Vec3 spot = beast.position();
        List<Swing> swings = recordSwings(helper, beast);
        helper.onEachTick(() -> {
            // only a leap reaches the golem from there
            if (!attackGoal(beast).isMeleeing()) {
                beast.setPos(spot);
            }
        });
        helper.succeedWhen(() -> {
            List<Swing> leaps = swings.stream().filter(swing -> swing.attack == Attack.LEAPING_STRIKE).toList();
            helper.assertTrue(leaps.size() >= 2, leaps.size() + " leaps");
            int wait = leaps.get(1).start - leaps.get(0).start;
            // held in place, he takes himself for stuck and may have to end a smash first
            helper.assertTrue(wait >= 400 && wait <= 450, "leaps again after " + wait + " ticks");
        });
    }

    private record Fight(WitherBeast beast, LivingEntity target, List<Swing> swings) {
        int tick() {
            return swings.isEmpty() ? -1 : beast.tickCount - swings.getFirst().start;
        }
    }

    private static Fight leapAt(GameTestHelper helper, int distance) {
        return leapAt(helper, 3, 2, 3 + distance, 2);
    }

    private static Fight leapAt(GameTestHelper helper, int x, int y, int targetX, int targetY) {
        LivingEntity target = spawnTarget(helper, EntityType.IRON_GOLEM, targetX, targetY);
        WitherBeast beast = spawnFighter(helper, x, target);
        beast.moveTo(beast.position().add(0, y - 2, 0));
        return new Fight(beast, target, recordSwings(helper, beast));
    }

    private static void fill(GameTestHelper helper, int fromX, int toX, int fromY, int toY, Block block) {
        BlockPos.betweenClosed(fromX, fromY, 0, toX, toY, 20).forEach(pos -> helper.setBlock(pos, block));
    }

    private static void onTickOfLeap(GameTestHelper helper, Fight leap, IntConsumer action) {
        onTickOfFirst(helper, leap, Attack.LEAPING_STRIKE, action);
    }

    private static void onTickOfFirst(GameTestHelper helper, Fight fight, Attack attack, IntConsumer action) {
        helper.onEachTick(() -> {
            if (fight.tick() >= 0) {
                helper.assertValueEqual(fight.swings.getFirst().attack, attack, "first attack");
                action.accept(fight.tick());
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapsSevenBlocks(GameTestHelper helper) {
        assertLeapLandsAxe(helper, leapAt(helper, 7));
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapsThirteenBlocks(GameTestHelper helper) {
        assertLeapLandsAxe(helper, leapAt(helper, 13));
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapsThreeBlocksUp(GameTestHelper helper) {
        fill(helper, 9, 20, 2, 4, Blocks.STONE);
        assertLeapLandsAxe(helper, leapAt(helper, 3, 2, 13, 5));
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapsThreeBlocksDownFromALedge(GameTestHelper helper) {
        fill(helper, 0, 5, 2, 4, Blocks.STONE);
        assertLeapLandsAxe(helper, leapAt(helper, 5, 5, 16, 2));
    }

    private static void assertLeapLandsAxe(GameTestHelper helper, Fight leap) {
        Vec3 start = leap.beast.position();
        double ground = leap.target.getY();
        double[] top = new double[1];
        onTickOfLeap(helper, leap, tick -> {
            top[0] = Math.max(top[0], leap.beast.getY() - Math.max(start.y, ground));
            // a client draws him without delay in this pose
            helper.assertValueEqual(leap.beast.getPose(), tick < 28 ? Pose.LONG_JUMPING : Pose.STANDING, "his pose on tick " + tick);
            if (tick < 14) {
                helper.assertValueEqual(leap.beast.position(), start, "his place while he crouches");
            } else if (tick == 26) {
                helper.assertTrue(leap.beast.getY() > ground + 0.2, "he lands before his strike");
            } else if (tick == 27) {
                helper.assertTrue(Math.abs(leap.beast.getY() - ground) < 0.01, "he is " + (leap.beast.getY() - ground) + " blocks above the ground");
                helper.assertTrue(leap.swings.getFirst().hits.isEmpty(), "he strikes before he has landed");
            } else if (tick == 28) {
                helper.assertTrue(top[0] > 2.99, "he rises only " + top[0] + " blocks");
                double off = attackGoal(leap.beast).axeHead().distanceTo(leap.target.position());
                helper.assertTrue(off <= 1, "the axe lands " + off + " blocks from the golem");
                helper.assertValueEqual(leap.swings.getFirst().hits, Map.of(28, 40f), "damage by tick");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapsAtMostTwentyBlocks(GameTestHelper helper) {
        Fight leap = leapAt(helper, 13);
        Vec3 start = leap.beast.position();
        onTickOfLeap(helper, leap, tick -> {
            if (tick == 10) {
                leap.target.setNoGravity(true);
                leap.target.moveTo(start.add(25, 0, 0));
            } else if (tick == 28) {
                double distance = attackGoal(leap.beast).axeHead().distanceTo(start);
                helper.assertTrue(Math.abs(distance - 20) < 0.1, "the axe lands " + distance + " blocks away");
                helper.succeed();
            }
        });
    }

    private static final double SPRINT = 0.28;

    private static void run(LivingEntity target, Vec3 step) {
        target.move(MoverType.SELF, step);
        target.setDeltaMovement(step);
    }

    // the target runs from the start of the crouch
    private static Fight leapAtRunner(GameTestHelper helper, int targetX, int targetZ, IntFunction<Vec3> stepOnTick) {
        IronGolem target = spawnTarget(helper, EntityType.IRON_GOLEM, targetX, 2, targetZ);
        target.setNoAi(true);
        WitherBeast beast = spawnFighter(helper, 3, target);
        Fight leap = new Fight(beast, target, recordSwings(helper, beast));
        onTickOfLeap(helper, leap, tick -> run(target, stepOnTick.apply(tick)));
        return leap;
    }

    private static void assertAxeLandsAt(GameTestHelper helper, Fight leap, Supplier<Vec3> spot) {
        onTickOfLeap(helper, leap, tick -> {
            if (tick == 28) {
                double off = attackGoal(leap.beast).axeHead().distanceTo(spot.get());
                helper.assertTrue(off <= 1, "the axe lands " + off + " blocks off");
                helper.assertValueEqual(leap.swings.getFirst().hits, Map.of(28, 40f), "damage by tick");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapHitsARunnerAcross(GameTestHelper helper) {
        Fight leap = leapAtRunner(helper, 13, 5, tick -> new Vec3(0, 0, SPRINT));
        assertAxeLandsAt(helper, leap, leap.target::position);
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapHitsARunnerAway(GameTestHelper helper) {
        Fight leap = leapAtRunner(helper, 11, 10, tick -> new Vec3(SPRINT, 0, 0));
        assertAxeLandsAt(helper, leap, leap.target::position);
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapHitsARunnerTowardHim(GameTestHelper helper) {
        Fight leap = leapAtRunner(helper, 18, 10, tick -> new Vec3(-SPRINT, 0, 0));
        assertAxeLandsAt(helper, leap, leap.target::position);
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapHitsARunnerAtAWall(GameTestHelper helper) {
        fill(helper, 16, 20, 2, 6, Blocks.OBSIDIAN);
        Fight leap = leapAtRunner(helper, 11, 10, tick -> new Vec3(SPRINT, 0, 0));
        assertAxeLandsAt(helper, leap, leap.target::position);
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapStrikesWhereARunnerOffALedgeStood(GameTestHelper helper) {
        fill(helper, 0, 16, 2, 6, Blocks.STONE);
        Fight leap = leapAtRunner(helper, 11, 10, tick -> new Vec3(tick <= 14 ? SPRINT : 0, 0, 0));
        List.of(leap.beast, leap.target).forEach(entity -> entity.moveTo(entity.position().add(0, 5, 0)));
        assertAxeLandsAt(helper, leap, leap.target::position);
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapMissesARunnerWhoTurns(GameTestHelper helper) {
        Fight leap = leapAtRunner(helper, 13, 7, tick -> new Vec3(0, 0, tick <= 14 ? SPRINT : -SPRINT));
        onTickOfLeap(helper, leap, tick -> {
            if (tick == 30) {
                helper.assertValueEqual(leap.swings.getFirst().hits, Map.of(), "damage by tick");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapHitsATargetThatStopsItsCharge(GameTestHelper helper) {
        // he would pass its place by then if it ran on
        Fight leap = leapAtRunner(helper, 10, 10, tick -> new Vec3(tick <= 14 ? -SPRINT : 0, 0, 0));
        onTickOfLeap(helper, leap, tick -> {
            if (tick == 30) {
                helper.assertValueEqual(leap.swings.getFirst().hits, Map.of(28, 40f), "damage by tick");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_player", template = "boss_arena")
    public static void leapHitsARunningPlayer(GameTestHelper helper) {
        assertLeapHitsRunningPlayer(helper, new Vec3(13.5, 2, 5.5), new Vec3(0, 0, SPRINT));
    }

    @GameTest(batch = "wither_beast_player", template = "boss_arena")
    public static void leapHitsAPlayerWhoRunsUpAStep(GameTestHelper helper) {
        fill(helper, 16, 20, 2, 2, Blocks.STONE);
        assertLeapHitsRunningPlayer(helper, new Vec3(11.5, 2, 10.5), new Vec3(SPRINT, 0, 0));
    }

    private static void assertLeapHitsRunningPlayer(GameTestHelper helper, Vec3 start, Vec3 step) {
        boolean[] hit = new boolean[1];
        FakePlayer player = addHittablePlayer(helper, start, () -> hit[0] = true);
        WitherBeast beast = spawnFighter(helper, 3, player);
        Fight leap = new Fight(beast, player, recordSwings(helper, beast));
        onTickOfLeap(helper, leap, tick -> {
            Vec3 next = player.position().add(step);
            boolean isBlocked = !helper.getLevel().noCollision(player.getDimensions(Pose.STANDING).makeBoundingBox(next));
            player.moveTo(isBlocked ? next.add(0, 1, 0) : next);
            player.setKnownMovement(step);
            if (tick == 28) {
                helper.assertTrue(hit[0], "the player is not hit");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapsFromSixteenBlocksAway(GameTestHelper helper) {
        assertLeapLandsAxe(helper, leapAt(helper, 16));
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapsNotFromSeventeenBlocksAway(GameTestHelper helper) {
        assertDoesNotAttack(helper, leapAt(helper, 2, 2, 19, 2));
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapsNotFiveBlocksDown(GameTestHelper helper) {
        fill(helper, 0, 5, 2, 6, Blocks.STONE);
        assertDoesNotAttack(helper, leapAt(helper, 5, 7, 14, 2));
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapsNotFromWater(GameTestHelper helper) {
        fill(helper, 0, 7, 2, 2, Blocks.WATER);
        assertDoesNotAttack(helper, leapAt(helper, 10));
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapsNotIntoWater(GameTestHelper helper) {
        fill(helper, 8, 20, 2, 2, Blocks.WATER);
        assertDoesNotAttack(helper, leapAt(helper, 10));
    }

    private static void assertDoesNotAttack(GameTestHelper helper, Fight leap) {
        leap.beast.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        // until then he has not stood still long enough to be stuck
        helper.runAfterDelay(35, () -> {
            helper.assertValueEqual(leap.swings.size(), 0, "attacks");
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapsStraightUpAtATargetThatClosesIn(GameTestHelper helper) {
        Fight leap = leapAt(helper, 10);
        Vec3 start = leap.beast.position();
        onTickOfLeap(helper, leap, tick -> {
            if (tick == 10) {
                leap.target.moveTo(start.add(3, 0, 0));
            } else if (tick == 21) {
                helper.assertTrue(leap.beast.getY() > start.y + 2.9, "he is not in the air");
            } else if (tick == 28) {
                helper.assertTrue(leap.beast.position().distanceTo(start) < 0.01, "lands " + leap.beast.position().subtract(start) + " from where he stood");
                helper.assertValueEqual(leap.swings.getFirst().hits, Map.of(28, 40f), "damage by tick");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 8000)
    public static void leapsNotAtATargetInReach(GameTestHelper helper) {
        // a golem stays where a kick hits it
        WitherBeast beast = spawnFighter(helper, 7, spawnTarget(helper, EntityType.IRON_GOLEM, 10, 2));
        List<Swing> swings = recordSwings(helper, beast);
        helper.succeedWhen(() -> {
            Set<Attack> seen = swings.stream().map(Swing::attack).collect(Collectors.toSet());
            helper.assertFalse(seen.contains(Attack.LEAPING_STRIKE), "leaps at a target 3 blocks away");
            helper.assertTrue(combos(swings).contains(List.of(Attack.KICK)), "no combo ended with its first kick");
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapSoundsAndShakes(GameTestHelper helper) {
        Fight leap = leapAt(helper, 10);
        List<Heard> sounds = recordSounds(helper, leap.beast);
        List<Float> shakes = new ArrayList<>();
        listenForShakes(helper, leap.beast, shake -> shakes.add((Float) read(shake, "magnitude")));
        onTickOfLeap(helper, leap, tick -> {
            if (tick == 29) {
                int start = leap.beast.tickCount - tick;
                Map<SoundEvent, Integer> expected = Map.of(SoundEvents.WITHER_SKELETON_DEATH, 14, SoundRegistry.GENERIC_BLADE_SWING.get(), 28, SoundEvents.SKELETON_HURT, 28);
                Map<SoundEvent, Integer> ticks = sounds.stream().filter(heard -> expected.containsKey(heard.sound))
                        .collect(Collectors.toMap(Heard::sound, heard -> heard.tick - start));
                helper.assertValueEqual(ticks, expected, "ticks of his sounds");
                assertHeard(helper, sounds, SoundEvents.WITHER_SKELETON_DEATH, 1, 0.7f);
                assertHeard(helper, sounds, SoundEvents.SKELETON_HURT, 1, 0.6f);
                helper.assertValueEqual(shakes, List.of(5f), "shakes");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void leapHurtsOnlyWhereTheAxeLands(GameTestHelper helper) {
        Fight leap = leapAt(helper, 10);
        Pig beside = spawnTarget(helper, EntityType.PIG, 13, 2, 12);
        Pig aside = spawnTarget(helper, EntityType.PIG, 13, 2, 14);
        List.of(beside, aside).forEach(pig -> pig.setNoAi(true));
        onTickOfLeap(helper, leap, tick -> {
            if (tick == 15) {
                leap.target.moveTo(leap.target.position().add(0, 0, -5));
            } else if (tick == 30) {
                helper.assertValueEqual(leap.swings.getFirst().victims, Set.of(beside), "victims");
                helper.succeed();
            }
        });
    }

    private static Fight spinAt(GameTestHelper helper, int x, LivingEntity target) {
        WitherBeast beast = spawnFighter(helper, x, target);
        setNextTick(beast, "nextSpinTick", 0);
        return new Fight(beast, target, recordSwings(helper, beast));
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 300)
    public static void spinHitsTenTimes(GameTestHelper helper) {
        Fight spin = spinAt(helper, 7, spawnTarget(helper, EntityType.IRON_GOLEM, 10, 2));
        onTickOfFirst(helper, spin, Attack.SPIN, tick -> {
            if (tick == 181) {
                helper.assertValueEqual(spin.swings.getFirst().hits, DAMAGE_BY_TICK.get(Attack.SPIN), "damage by tick");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 300)
    public static void spinHitsAllAround(GameTestHelper helper) {
        IronGolem target = spawnTarget(helper, EntityType.IRON_GOLEM, 14, 2);
        Pig beside = spawnTarget(helper, EntityType.PIG, 10, 2, 15);
        Pig behind = spawnTarget(helper, EntityType.PIG, 5, 2);
        Pig tooFar = spawnTarget(helper, EntityType.PIG, 15, 2, 15);
        Pig walledOff = spawnTarget(helper, EntityType.PIG, 10, 2, 5);
        for (BlockPos pos : BlockPos.betweenClosed(8, 2, 7, 12, 8, 7)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        List.of(target, beside, behind, tooFar, walledOff).forEach(mob -> mob.setNoAi(true));
        Fight spin = spinAt(helper, 10, target);
        spin.beast.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        onTickOfFirst(helper, spin, Attack.SPIN, tick -> {
            if (tick == 112) {
                helper.assertValueEqual(spin.swings.getFirst().victims, Set.of(target, beside, behind), "victims");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 200)
    public static void walksWhileSpinning(GameTestHelper helper) {
        IronGolem golem = spawnTarget(helper, EntityType.IRON_GOLEM, 6, 2);
        golem.setNoAi(true);
        Fight spin = spinAt(helper, 2, golem);
        Vec3 start = spin.beast.position();
        double[] startX = {start.x};
        onTickOfFirst(helper, spin, Attack.SPIN, tick -> {
            golem.setPos(spin.beast.position().add(5.5, 0, 0));
            if (tick <= 9) {
                startX[0] = spin.beast.getX();
            } else if (tick == 60) {
                double walked = spin.beast.getX() - startX[0];
                helper.assertTrue(walked > 11 && walked < 13, "walks " + walked + " blocks in 50 ticks");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 300)
    public static void dizzyAfterTheSpin(GameTestHelper helper) {
        IronGolem golem = spawnTarget(helper, EntityType.IRON_GOLEM, 14, 2);
        golem.setNoAi(true);
        Fight spin = spinAt(helper, 10, golem);
        WitherBeast beast = spin.beast;
        beast.setSoulCharge(100);
        Vec3[] stand = new Vec3[1];
        float[] turn = new float[1];
        onTickOfFirst(helper, spin, Attack.SPIN, tick -> {
            golem.setPos(helper.absoluteVec(new Vec3(10.5, 2, 10.5)).add(new Vec3(5, 0, 0).yRot(tick * 0.05f)));
            if (tick == 60 || tick == 140) {
                beast.setHealth(1000);
                hit(beast, 20);
                assertHealth(helper, beast, 980, "health after 20 damage on tick " + tick);
            }
            // he slides on for a moment
            if (tick == 115) {
                stand[0] = beast.position();
                turn[0] = beast.getYRot();
                readyHive(beast);
            } else if (tick > 115 && tick < 170) {
                helper.assertTrue(beast.position().distanceTo(stand[0]) < 0.01, "moved " + beast.position().subtract(stand[0]) + " on tick " + tick);
                helper.assertValueEqual(beast.getYRot(), turn[0], "his turn on tick " + tick);
            } else if (tick == 181) {
                helper.assertValueEqual(spin.swings.size(), 1, "attacks");
                helper.assertFalse(isCasting(beast), "throws a rib before he has straightened");
                helper.assertValueEqual(beast.getSoulCharge(), 100f, "charge after the spin");
            } else if (tick > 181 && isCasting(beast)) {
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 300)
    public static void isNotStuckAfterTheSpin(GameTestHelper helper) {
        IronGolem golem = spawnTarget(helper, EntityType.IRON_GOLEM, 6, 2);
        golem.setNoAi(true);
        Fight spin = spinAt(helper, 3, golem);
        setNextTick(spin.beast, "nextLeapTick", Integer.MAX_VALUE);
        onTickOfFirst(helper, spin, Attack.SPIN, tick -> {
            if (tick == 112) {
                golem.moveTo(spin.beast.position().add(14, 0, 0));
            } else if (tick == 200) {
                helper.assertValueEqual(spin.swings.size(), 1, "attacks with no target in reach");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void spinsOnlyAtATargetInReach(GameTestHelper helper) {
        Fight spin = spinAt(helper, 3, spawnTarget(helper, EntityType.IRON_GOLEM, 11, 2));
        setNextTick(spin.beast, "nextLeapTick", Integer.MAX_VALUE);
        assertDoesNotAttack(helper, spin);
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 1700)
    public static void waitsThirtySecondsBetweenSpins(GameTestHelper helper) {
        WitherBeast beast = spawnFighter(helper, 7, spawnTarget(helper, EntityType.IRON_GOLEM, 10, 2));
        List<Swing> swings = recordSwings(helper, beast);
        helper.succeedWhen(() -> {
            List<Integer> starts = swings.stream().filter(swing -> swing.attack == Attack.SPIN).map(Swing::start).toList();
            helper.assertTrue(starts.size() == 2, starts.size() + " spins");
            // a combo that has begun ends first
            helper.assertTrue(starts.getFirst() >= 600 && starts.getFirst() <= 800, "first spin on tick " + starts.getFirst());
            int wait = starts.getLast() - starts.getFirst();
            helper.assertTrue(wait >= 600 && wait <= 800, "spins again after " + wait + " ticks");
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 200)
    public static void stunEndsTheSpin(GameTestHelper helper) {
        assertEndsTheSpin(helper, beast -> beast.addEffect(new MobEffectInstance(MobEffectRegistry.STUNNED, 60)));
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 200)
    public static void collapseEndsTheSpin(GameTestHelper helper) {
        assertEndsTheSpin(helper, beast -> beast.setStage(Stage.COLLAPSING));
    }

    private static void assertEndsTheSpin(GameTestHelper helper, Consumer<WitherBeast> onTick45) {
        Fight spin = spinAt(helper, 7, spawnTarget(helper, EntityType.IRON_GOLEM, 10, 2));
        List<Heard> sounds = recordSounds(helper, spin.beast);
        onTickOfFirst(helper, spin, Attack.SPIN, tick -> {
            if (tick == 45) {
                onTick45.accept(spin.beast);
            } else if (tick == 80) {
                helper.assertValueEqual(spin.swings.getFirst().hits, Map.of(20, 20f, 30, 20f, 40, 20f), "damage by tick");
                helper.assertValueEqual(heard(sounds, SoundRegistry.GENERIC_BLADE_SWING.get()).size(), 3, "blade swings");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 200)
    public static void axeStaysStuckForThreeSeconds(GameTestHelper helper) {
        assertStaysStuck(helper, Blocks.AIR);
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 200)
    public static void axeStaysStuckInShallowWater(GameTestHelper helper) {
        assertStaysStuck(helper, Blocks.WATER);
    }

    private static void assertStaysStuck(GameTestHelper helper, Block floodedWith) {
        Fight leap = leapAt(helper, 10);
        WitherBeast beast = leap.beast;
        Vec3[] landing = new Vec3[1];
        float[] turn = new float[1];
        onTickOfLeap(helper, leap, tick -> {
            if (tick == 29) {
                landing[0] = beast.position();
                turn[0] = beast.getYRot();
                fill(helper, 4, 16, 2, 2, floodedWith);
                readyHive(beast);
                leap.target.moveTo(beast.position().add(0, 0, 3));
            } else if (tick > 29 && tick < 88) {
                helper.assertTrue(beast.position().distanceTo(landing[0]) < 0.01, "moved to " + beast.position().subtract(landing[0]) + " on tick " + tick);
                helper.assertValueEqual(beast.getYRot(), turn[0], "his turn on tick " + tick);
                helper.assertValueEqual(leap.swings.size(), 1, "attacks by tick " + tick);
                helper.assertFalse(isCasting(beast), "throws a rib on tick " + tick);
                beast.knockback(5, 0, 1);
                beast.push(0.5, 0.5, 0.5);
            } else if (tick > 100 && isCasting(beast)) {
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 300)
    public static void leapUnderALowCeiling(GameTestHelper helper) {
        for (int x = 0; x <= 20; x++) {
            for (int z = 0; z <= 20; z++) {
                helper.setBlock(x, 7, z, Blocks.STONE);
            }
        }
        assertStrikesAndGoesOn(helper, leapAt(helper, 12), false);
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 300)
    public static void leapAgainstAWall(GameTestHelper helper) {
        fill(helper, 6, 6, 2, 5, Blocks.OBSIDIAN);
        // a window to see through, too small for him
        helper.setBlock(6, 5, 10, Blocks.AIR);
        assertStrikesAndGoesOn(helper, leapAt(helper, 10), true);
    }

    private static void assertStrikesAndGoesOn(GameTestHelper helper, Fight leap, boolean isWalled) {
        List<CameraShakeData> strikes = new ArrayList<>();
        listenForShakes(helper, leap.beast, strikes::add);
        onTickOfLeap(helper, leap, tick -> {
            helper.assertTrue(helper.getLevel().noCollision(leap.beast), "in a block on tick " + tick);
            if (tick == 29) {
                helper.assertValueEqual(strikes.size(), 1, "strikes by tick 29");
            }
            helper.assertTrue(!isWalled || tick > 28 || leap.beast.getX() < helper.absoluteVec(new Vec3(5, 2, 0)).x, "past the wall on tick " + tick);
            if (leap.swings.size() > 1) {
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 3000)
    public static void sidestepAvoidsOverhead(GameTestHelper helper) {
        IronGolem golem = spawnTarget(helper, EntityType.IRON_GOLEM, 10, 2);
        WitherBeast beast = spawnFighter(helper, 7, golem);
        List<Swing> swings = recordSwings(helper, beast);
        helper.onEachTick(() -> {
            if (swings.isEmpty() || swings.getLast().attack != Attack.OVERHEAD) {
                return;
            }
            int tick = beast.tickCount - swings.getLast().start;
            if (tick == 20) {
                Vec3 side = golem.position().subtract(beast.position()).yRot((float) Math.PI / 2);
                golem.moveTo(beast.position().add(side));
            } else if (tick == 27) {
                helper.assertTrue(swings.getLast().hits.isEmpty(), "overhead hit a target beside him");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 3000)
    public static void kickSendsTargetFlying(GameTestHelper helper) {
        Pig pig = spawnTarget(helper, EntityType.PIG, 6, 2);
        WitherBeast beast = spawnFighter(helper, 3, pig);
        List<Swing> swings = recordSwings(helper, beast);
        Vec3[] kickedFrom = new Vec3[1];
        helper.onEachTick(() -> {
            if (kickedFrom[0] == null) {
                boolean kick = !swings.isEmpty() && swings.getLast().attack == Attack.KICK && beast.tickCount < swings.getLast().start + 17;
                // holds the pig in place until the kick
                pig.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(kick ? 0 : 1);
                if (kick && beast.tickCount == swings.getLast().start + 16) {
                    kickedFrom[0] = pig.position();
                }
            } else if (beast.tickCount > swings.getLast().start + 19 && pig.onGround()) {
                double flown = pig.position().distanceTo(kickedFrom[0]);
                helper.assertTrue(flown >= 8 && flown <= 12, "pig landed " + flown + " blocks away");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 3000)
    public static void leapFollowsKick(GameTestHelper helper) {
        kickAway(helper, (kick, swings) -> {
            Swing leap = swings.getLast();
            helper.assertValueEqual(leap.attack, Attack.LEAPING_STRIKE, "attack after the kick");
            helper.assertValueEqual(leap.start, kick.end() + 1, "start of the leap");
            helper.assertFalse(leap.hits.isEmpty(), "leap missed");
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 3000)
    public static void kickEndsTheComboWhileTheLeapCoolsDown(GameTestHelper helper) {
        WitherBeast beast = kickAway(helper, (kick, swings) -> helper.assertValueEqual(swings.getLast(), kick, "last attack 30 ticks after the kick"));
        setNextTick(beast, "nextLeapTick", Integer.MAX_VALUE);
    }

    private static void setNextTick(WitherBeast beast, String field, int tick) {
        try {
            Field nextTick = WitherBeastMechAttackGoal.class.getDeclaredField(field);
            nextTick.setAccessible(true);
            nextTick.setInt(attackGoal(beast), tick);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static WitherBeast kickAway(GameTestHelper helper, BiConsumer<Swing, List<Swing>> assertAfterKick) {
        Pig pig = spawnTarget(helper, EntityType.PIG, 6, 2);
        WitherBeast beast = spawnFighter(helper, 3, pig);
        double speed = beast.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        List<Swing> swings = recordSwings(helper, beast);
        Swing[] kick = new Swing[1];
        helper.onEachTick(() -> {
            if (kick[0] == null && !swings.isEmpty()) {
                Swing swing = swings.getLast();
                boolean opensCombo = swings.size() == 1 || swing.start > swings.get(swings.size() - 2).end() + 1;
                if (swing.attack == Attack.KICK && opensCombo) {
                    kick[0] = swing;
                }
            }
            // both keep their places, 3 blocks apart, until the kick
            pig.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(kick[0] == null ? 1 : 0);
            beast.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(kick[0] == null ? 0 : speed);
            if (kick[0] != null && beast.tickCount == kick[0].end() + 30) {
                assertAfterKick.accept(kick[0], swings);
                helper.succeed();
            }
        });
        return beast;
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 200)
    public static void stunStopsHim(GameTestHelper helper) {
        WitherBeast beast = spawnFighter(helper, 7, spawnTarget(helper, EntityType.IRON_GOLEM, 10, 2));
        List<Swing> swings = recordSwings(helper, beast);
        int[] stunned = new int[1];
        helper.onEachTick(() -> {
            if (stunned[0] == 0) {
                if (!swings.isEmpty() && beast.tickCount == swings.getFirst().start + 3) {
                    stunned[0] = beast.tickCount;
                    beast.addEffect(new MobEffectInstance(MobEffectRegistry.STUNNED, 40));
                }
                return;
            }
            int tick = beast.tickCount - stunned[0];
            if (tick > 2 && tick < 40) {
                helper.assertFalse(attackGoal(beast).isMeleeing(), "swinging " + tick + " ticks into the stun");
            }
            helper.assertTrue(swings.getFirst().hits.isEmpty(), "the stunned swing hit");
            helper.assertTrue(tick <= 60, "no swing after the stun");
            if (swings.size() > 1) {
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena")
    public static void walksSlowerThanAPlayer(GameTestHelper helper) {
        WitherBeast beast = spawnFighter(helper, 1, spawnTarget(helper, EntityType.IRON_GOLEM, 19, 2, 19));
        setNextTick(beast, "nextLeapTick", Integer.MAX_VALUE);
        helper.onEachTick(() -> {
            if (helper.getTick() > 15) {
                double speed = 20 * Mth.length(beast.getX() - beast.xo, beast.getZ() - beast.zo);
                helper.assertTrue(Math.abs(speed - 4.16) < 0.02, "walks " + speed + " blocks a second");
            }
        });
        helper.runAfterDelay(30, helper::succeed);
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 400)
    public static void smashesNothingWhileClosingIn(GameTestHelper helper) {
        IronGolem golem = spawnTarget(helper, EntityType.IRON_GOLEM, 4, 2);
        WitherBeast beast = spawnFighter(helper, 1, golem);
        // slow enough to walk for more than 2 seconds before he can leap
        beast.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.2);
        List<Swing> swings = recordSwings(helper, beast);
        helper.runAfterDelay(5, () -> golem.moveTo(golem.position().add(15, 0, 0)));
        helper.succeedWhen(() -> {
            helper.assertTrue(swings.size() >= 2, swings.size() + " attacks");
            helper.assertValueEqual(swings.get(1).attack, Attack.LEAPING_STRIKE, "attack after closing in");
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 300)
    public static void breaksNothingInAChase(GameTestHelper helper) {
        // a ceiling just over his head, so that a smash anywhere breaks some of it
        for (int x = 0; x <= 20; x++) {
            for (int z = 0; z <= 20; z++) {
                helper.setBlock(x, 7, z, Blocks.STONE);
            }
        }
        IronGolem golem = spawnTarget(helper, EntityType.IRON_GOLEM, 19, 2);
        spawnFighter(helper, 5, golem);
        Vec3 center = helper.absoluteVec(new Vec3(10.5, 2, 10.5));
        helper.onEachTick(() -> {
            // circles the arena at 11 blocks a second
            golem.moveTo(center.add(new Vec3(9, 0, 0).yRot(helper.getTick() * 0.06f)));
            for (int x = 0; x <= 20; x++) {
                for (int z = 0; z <= 20; z++) {
                    helper.assertBlockPresent(Blocks.STONE, x, 7, z);
                }
            }
        });
        helper.runAfterDelay(280, helper::succeed);
    }

    private static void buildWall(GameTestHelper helper) {
        for (int x = 11; x <= 17; x++) {
            for (int z = 7; z <= 13; z++) {
                boolean inside = Math.abs(x - 14) <= 1 && Math.abs(z - 10) <= 1;
                for (int y = 2; y <= 8 && !inside; y++) {
                    helper.setBlock(x, y, z, Blocks.STONE);
                }
            }
        }
    }

    private static List<Swing> fightThroughWall(GameTestHelper helper) {
        buildWall(helper);
        return recordSwings(helper, spawnFighter(helper, 5, spawnTarget(helper, EntityType.IRON_GOLEM, 14, 2)));
    }

    private static boolean hasHit(List<Swing> swings) {
        return swings.stream().anyMatch(swing -> !swing.hits.isEmpty());
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 400)
    public static void breaksThroughWall(GameTestHelper helper) {
        List<Swing> swings = fightThroughWall(helper);
        helper.succeedWhen(() -> helper.assertTrue(hasHit(swings), "golem behind the wall is not hit"));
    }

    @GameTest(batch = "wither_beast_player", template = "boss_arena", timeoutTicks = 600)
    public static void breaksThroughToHiddenPlayer(GameTestHelper helper) {
        boolean[] hit = new boolean[1];
        FakePlayer player = addHittablePlayer(helper, new Vec3(14.5, 2, 10.5), () -> hit[0] = true);
        WitherBeast beast = helper.spawn(EntityRegistry.WITHER_BEAST.get(), 5, 2, 10);
        holdAbilities(beast);
        boolean[] hidden = new boolean[1];
        helper.onEachTick(() -> {
            if (!hidden[0] && beast.getTarget() == player) {
                hidden[0] = true;
                buildWall(helper);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(hidden[0], "he never saw the player");
            helper.assertTrue(hit[0], "player behind the wall is not hit");
        });
    }

    private static IronGolem spawnFarArcher(GameTestHelper helper) {
        IronGolem archer = spawnTarget(helper, EntityType.IRON_GOLEM, 10, 2, 41);
        archer.setNoGravity(true);
        onEnd(helper, archer::discard);
        return archer;
    }

    private static void shoot(WitherBeast beast, LivingEntity archer) {
        beast.invulnerableTime = 0;
        beast.hurt(beast.damageSources().arrow(new Arrow(beast.level(), archer, new ItemStack(Items.ARROW), null), archer), 5);
    }

    @GameTest(batch = "wither_beast_far", template = "boss_arena")
    public static void closesInOnAFarArcher(GameTestHelper helper) {
        WitherBeast beast = helper.spawn(EntityRegistry.WITHER_BEAST.get(), 10, 2, 1);
        IronGolem archer = spawnFarArcher(helper);
        helper.runAfterDelay(5, () -> shoot(beast, archer));
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(beast.getTarget() == archer, "his target is " + beast.getTarget());
            helper.assertTrue(beast.distanceTo(archer) < 30, "still " + beast.distanceTo(archer) + " blocks away");
            helper.succeed();
        });
    }

    private static FakePlayer addHittablePlayer(GameTestHelper helper, Vec3 spot, Runnable onHit) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "hittable")) {
            @Override
            public boolean hurt(DamageSource source, float amount) {
                onHit.run();
                return false;
            }
        };
        player.moveTo(helper.absoluteVec(spot));
        helper.getLevel().addNewPlayer(player);
        onEnd(helper, player::discard);
        return player;
    }

    @GameTest(batch = "wither_beast_player", template = "boss_arena", timeoutTicks = 200)
    public static void farArcherDoesNotEndTheFight(GameTestHelper helper) {
        FakePlayer player = addHittablePlayer(helper, new Vec3(10.5, 2, 5.5), () -> {
        });
        IronGolem archer = spawnFarArcher(helper);
        WitherBeast beast = helper.spawn(EntityRegistry.WITHER_BEAST.get(), 10, 2, 1);
        int[] shotTick = new int[1];
        helper.onEachTick(() -> {
            if (shotTick[0] == 0 && beast.getTarget() == player) {
                shotTick[0] = beast.tickCount;
                shoot(beast, archer);
            } else if (shotTick[0] > 0 && beast.tickCount > shotTick[0] + 2) {
                helper.assertTrue(beast.getTarget() != null, "no target " + (beast.tickCount - shotTick[0]) + " ticks after the far arrow");
                if (beast.tickCount == shotTick[0] + 40) {
                    helper.succeed();
                }
            }
        });
    }

    @GameTest(batch = "wither_beast_two_players", template = "boss_arena", timeoutTicks = 500)
    public static void turnsToTheNextPlayer(GameTestHelper helper) {
        boolean[] hit = new boolean[2];
        FakePlayer first = addHittablePlayer(helper, new Vec3(9.5, 2, 10.5), () -> hit[0] = true);
        FakePlayer second = addHittablePlayer(helper, new Vec3(5.5, 2, 18.5), () -> hit[1] = true);
        WitherBeast beast = helper.spawn(EntityRegistry.WITHER_BEAST.get(), 5, 2, 10);
        holdAbilities(beast);
        helper.onEachTick(() -> {
            if (hit[0] && first.isAlive()) {
                helper.assertTrue(beast.getTarget() == first, "his first target is " + beast.getTarget());
                first.setHealth(0);
                hit[1] = false;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertFalse(first.isAlive(), "the first player is not hit");
            helper.assertTrue(beast.getTarget() == second, "his target is " + beast.getTarget());
            helper.assertTrue(hit[1], "the second player is not hit");
        });
    }

    @GameTest(batch = "wither_beast", template = "boss_arena", timeoutTicks = 500)
    public static void bringsDownPillar(GameTestHelper helper) {
        for (int y = 2; y < 10; y++) {
            helper.setBlock(12, y, 10, Blocks.STONE);
        }
        IronGolem golem = spawnTarget(helper, EntityType.IRON_GOLEM, 12, 10);
        double top = golem.getY();
        spawnFighter(helper, 5, golem);
        helper.succeedWhen(() -> helper.assertTrue(golem.getY() < top - 1, "golem still stands on the pillar"));
    }

    @GameTest(batch = "wither_beast_no_griefing", template = "boss_arena", timeoutTicks = 250)
    public static void sparesWallWithoutMobGriefing(GameTestHelper helper) {
        var mobGriefing = helper.getLevel().getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        mobGriefing.set(false, helper.getLevel().getServer());
        List<Swing> swings = fightThroughWall(helper);
        helper.runAfterDelay(200, () -> {
            mobGriefing.set(true, helper.getLevel().getServer());
            helper.assertFalse(swings.isEmpty(), "he never swung at the wall");
            helper.assertFalse(hasHit(swings), "golem is hit through the wall");
            for (int x = 11; x <= 12; x++) {
                for (int y = 2; y <= 8; y++) {
                    helper.assertBlockPresent(Blocks.STONE, x, y, 10);
                }
            }
            helper.succeed();
        });
    }

    // the limiter makes 275 take 100 off the mech
    private static final float TENTH_OF_MECH = 275;
    // and this 950
    private static final float ALL_MARKS = 3108;

    private static List<WitherBeastBonePile> piles(WitherBeast beast) {
        return beast.owned(WitherBeastBonePile.class);
    }

    private static Set<Integer> marks(WitherBeast beast) {
        return piles(beast).stream().map(WitherBeastBonePile::getMark).collect(Collectors.toSet());
    }

    private static WitherBeastBonePile dropPile(WitherBeast beast) {
        hit(beast, TENTH_OF_MECH);
        return piles(beast).getFirst();
    }

    private static void assertOutsideHim(GameTestHelper helper, WitherBeast beast, WitherBeastBonePile pile) {
        helper.assertFalse(pile.getBoundingBox().intersects(beast.getBoundingBox()), "pile inside him at " + pile.position().subtract(beast.position()));
    }

    @GameTest(template = "boss_arena")
    public static void pileAtEachTenPercent(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        for (int i = 1; i <= 9; i++) {
            hit(beast, TENTH_OF_MECH);
            helper.assertValueEqual(piles(beast).size(), i, "piles at " + beast.getHealth() + " health");
            helper.assertValueEqual(beast.lostPieces(), i, "lost pieces at " + beast.getHealth() + " health");
            helper.assertTrue(marks(beast).contains(100 - 10 * i), "marks at " + beast.getHealth() + " health are " + marks(beast));
        }
        for (WitherBeastBonePile pile : piles(beast)) {
            double distance = pile.position().subtract(beast.position()).horizontalDistance();
            helper.assertTrue(distance <= 3, "pile is " + distance + " blocks away");
            assertOutsideHim(helper, beast, pile);
            helper.assertValueEqual(pile.getY(), beast.getY(), "pile's height");
            helper.assertValueEqual(pile.getHealth(), 100f, "pile's health");
            helper.assertValueEqual(pile.getArmorValue(), 0, "pile's armor");
        }
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void bigHitDropsSeveral(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        hit(beast, 1109);
        helper.assertTrue(beast.getHealth() > 600 && beast.getHealth() <= 650, "mech health is " + beast.getHealth());
        helper.assertValueEqual(piles(beast).size(), 3, "piles");
        helper.assertValueEqual(marks(beast), Set.of(90, 80, 70), "marks");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void lethalHitRaisesAll(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        hit(beast, LETHAL);
        helper.assertValueEqual(beast.getStage(), Stage.COLLAPSING, "stage");
        helper.assertValueEqual(beast.lostPieces(), 9, "lost pieces");
        helper.assertValueEqual(piles(beast).size(), 0, "piles after they rose");
        helper.assertValueEqual(skeletons(beast).size(), 27, "skeletons");
        beast.setStage(Stage.CASTER);
        hit(beast, 100);
        helper.assertValueEqual(piles(beast).size(), 0, "piles after a hit on the caster");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void pilesRiseWithCollapse(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        for (int i = 0; i < 5; i++) {
            hit(beast, TENTH_OF_MECH);
        }
        piles(beast).getFirst().kill();
        List<Vec3> spots = piles(beast).stream().filter(LivingEntity::isAlive).map(WitherBeastBonePile::position).toList();
        helper.assertValueEqual(spots.size(), 4, "piles left");
        beast.setStage(Stage.COLLAPSING);
        helper.assertTrue(piles(beast).stream().noneMatch(LivingEntity::isAlive), "piles left after they rose");
        helper.assertValueEqual(skeletons(beast).size(), 12, "skeletons");
        for (WitherBeastSkeleton skeleton : skeletons(beast)) {
            helper.assertFalse(skeleton.isSoul(), "a soul skeleton");
            helper.assertTrue(spots.stream().anyMatch(spot -> skeleton.position().distanceTo(spot) <= 3), "skeleton away from the piles");
        }
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void pilesLandWhereThereIsRoom(GameTestHelper helper) {
        for (int x = 12; x <= 14; x++) {
            for (int z = 7; z <= 13; z++) {
                for (int y = 2; y <= 4; y++) {
                    helper.setBlock(x, y, z, Blocks.STONE);
                }
            }
        }
        WitherBeast beast = spawnBeast(helper);
        hit(beast, ALL_MARKS);
        helper.assertValueEqual(piles(beast).size(), 9, "piles");
        for (WitherBeastBonePile pile : piles(beast)) {
            helper.assertTrue(helper.getLevel().noCollision(pile), "pile in a block at " + pile.position());
            assertOutsideHim(helper, beast, pile);
            helper.assertValueEqual(pile.getY(), beast.getY(), "pile's height");
        }
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void pilesLandOnHisSideOfAWall(GameTestHelper helper) {
        BlockState bars = Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true);
        for (int z = 0; z <= 20; z++) {
            for (int y = 2; y <= 4; y++) {
                helper.setBlock(12, y, z, bars);
            }
        }
        // close enough to the bars that a pile fits behind them within reach
        for (int z : new int[]{5, 15}) {
            WitherBeast beast = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), new Vec3(11.1, 2, z + 0.5));
            hit(beast, ALL_MARKS);
            helper.assertValueEqual(piles(beast).size(), 9, "piles");
            for (WitherBeastBonePile pile : piles(beast)) {
                helper.assertTrue(pile.getX() < helper.absoluteVec(new Vec3(12, 2, z)).x, "pile behind the wall at " + pile.position());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void pilesLandOnAStep(GameTestHelper helper) {
        for (int x = 5; x <= 15; x++) {
            for (int z = 5; z <= 15; z++) {
                if (Math.abs(x - 10) > 1 || Math.abs(z - 10) > 1) {
                    helper.setBlock(x, 2, z, Blocks.STONE);
                }
            }
        }
        WitherBeast beast = spawnBeast(helper);
        hit(beast, ALL_MARKS);
        helper.assertValueEqual(piles(beast).size(), 9, "piles");
        for (WitherBeastBonePile pile : piles(beast)) {
            helper.assertValueEqual(pile.getY(), beast.getY() + 1, "pile's height");
        }
        helper.succeed();
    }

    private static WitherBeast spawnOnPlatform(GameTestHelper helper, int radius, int top) {
        for (int x = 10 - radius; x <= 10 + radius; x++) {
            for (int z = 10 - radius; z <= 10 + radius; z++) {
                helper.setBlock(x, top, z, Blocks.STONE);
            }
        }
        return helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 10, top + 1, 10);
    }

    @GameTest(template = "boss_arena")
    public static void pilesDropThreeBlocksOffALedge(GameTestHelper helper) {
        // the floor is 3 blocks below him, and the platform is too small to hold a pile beside him
        WitherBeast beast = spawnOnPlatform(helper, 1, 4);
        hit(beast, ALL_MARKS);
        helper.assertValueEqual(piles(beast).size(), 9, "piles");
        for (WitherBeastBonePile pile : piles(beast)) {
            helper.assertValueEqual(pile.getY(), beast.getY() - 3, "pile's height");
        }
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void pilesStayOutOfADeeperDrop(GameTestHelper helper) {
        WitherBeast beast = spawnOnPlatform(helper, 2, 5);
        hit(beast, ALL_MARKS);
        helper.assertValueEqual(piles(beast).size(), 9, "piles");
        for (WitherBeastBonePile pile : piles(beast)) {
            helper.assertValueEqual(pile.getY(), beast.getY(), "pile's height");
        }
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void pileFallsWhenItsGroundBreaks(GameTestHelper helper) {
        helper.setBlock(5, 8, 5, Blocks.STONE);
        Vec3 top = helper.absoluteVec(new Vec3(5.5, 9, 5.5));
        WitherBeastBonePile pile = new WitherBeastBonePile(spawnBeast(helper), 90, top);
        helper.getLevel().addFreshEntity(pile);
        helper.runAfterDelay(10, () -> {
            helper.assertValueEqual(pile.position(), top, "pile's position on its block");
            helper.destroyBlock(new BlockPos(5, 8, 5));
        });
        helper.runAfterDelay(60, () -> {
            helper.assertValueEqual(pile.position(), top.subtract(0, 7, 0), "pile's position after its block broke");
            helper.assertValueEqual(pile.getHealth(), 100f, "health after the fall");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void pileBreaks(GameTestHelper helper) {
        WitherBeastBonePile pile = dropPile(spawnBeast(helper));
        Vec3 spot = pile.position();
        pile.hurt(pile.damageSources().magic(), 99);
        pile.heal(50);
        pile.push(1, 0, 0);
        pile.knockback(1, 1, 0);
        helper.assertValueEqual(pile.getHealth(), 1f, "health after 99 damage");
        helper.assertTrue(pile.hurtTime > 0, "pile does not flash");
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(pile.isAlive(), "pile broke at 99 damage");
            helper.assertValueEqual(pile.position(), spot, "pile's position");
            pile.hurt(pile.damageSources().magic(), 1);
        });
        helper.runAfterDelay(22, () -> {
            helper.assertTrue(pile.isRemoved(), "broken pile is still there");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void ownThingsAreSafe(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        hit(beast, 2 * TENTH_OF_MECH + 100);
        WitherBeastBonePile pile = piles(beast).getFirst();
        WitherBeastBonePile other = piles(beast).getLast();
        helper.assertFalse(pile.hurt(beast.damageSources().mobAttack(beast), 20), "his swing hurt his pile");
        Arrow arrow = new Arrow(helper.getLevel(), beast, new ItemStack(Items.ARROW), null);
        helper.assertFalse(pile.hurt(beast.damageSources().arrow(arrow, beast), 20), "his projectile hurt his pile");
        helper.assertFalse(pile.hurt(beast.damageSources().mobAttack(other), 20), "his pile hurt his pile");
        helper.assertFalse(beast.hurt(beast.damageSources().mobAttack(pile), 20), "his pile hurt him");
        helper.assertFalse(Allyship.canHurt(beast, pile), "his sweep covers his pile");
        helper.assertTrue(beast.isAlliedTo(pile) && pile.isAlliedTo(beast) && pile.isAlliedTo(other), "not allied");

        WitherBeast stranger = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 4, 2, 4);
        helper.assertFalse(pile.isAlliedTo(stranger), "allied to another beast");
        helper.assertTrue(pile.hurt(stranger.damageSources().mobAttack(stranger), 20), "another beast cannot hurt the pile");
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void ownershipSurvivesSave(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        WitherBeastBonePile pile = dropPile(beast);
        beast.setStage(Stage.CASTER);
        CompoundTag beastTag = save(beast);
        CompoundTag pileTag = pile.saveWithoutId(new CompoundTag());
        beast.discard();
        pile.discard();

        WitherBeastBonePile loadedPile = new WitherBeastBonePile(EntityRegistry.WITHER_BEAST_BONE_PILE.get(), helper.getLevel());
        loadedPile.load(pileTag);
        helper.getLevel().addFreshEntity(loadedPile);
        helper.assertTrue(loadedPile.getOwner() == null, "owner of a pile whose beast is not loaded");
        helper.assertValueEqual(loadedPile.getMark(), 90, "mark after load");
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(loadedPile.isAlive(), "pile without a loaded owner is gone");
            WitherBeast loaded = load(helper, beastTag);
            helper.getLevel().addFreshEntity(loaded);
            helper.assertTrue(loadedPile.getOwner() == loaded, "owner is not the loaded beast");
            loaded.kill();
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(loadedPile.isRemoved(), "pile outlived him");
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void pilesGiveNoBackstab(GameTestHelper helper) {
        WitherBeastBonePile pile = dropPile(spawnBeast(helper));
        pile.setYRot(0);
        pile.setYHeadRot(0);
        pile.setXRot(0);
        FakePlayer attacker = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "behind"));
        attacker.getAttribute(AttributeRegistry.BACKSTAB_DAMAGE).setBaseValue(2);
        attacker.moveTo(pile.position().add(0, 0, -2));
        pile.hurt(pile.damageSources().playerAttack(attacker), 10);
        helper.assertValueEqual(pile.getHealth(), 90f, "health after a hit from behind");
        helper.succeed();
    }

    private static void killBelow(WitherBeast beast, LivingEntity entity, double distance) {
        beast.moveTo(entity.position().add(0, distance, 0));
        entity.kill();
    }

    @GameTest(batch = "wither_beast_souls", template = "boss_arena")
    public static void deathsFillCharge(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        beast.setNoGravity(true);
        killBelow(beast, helper.spawn(EntityType.PIG, 10, 2, 10), 51);
        helper.assertValueEqual(beast.getSoulCharge(), 0f, "charge after a pig 51 blocks away");
        for (LivingEntity bones : List.of(new WitherBeastBonePile(beast, 90, beast.position()), new WitherBeastRib(beast, beast.position(), false))) {
            helper.getLevel().addFreshEntity(bones);
            killBelow(beast, bones, 0);
            helper.assertTrue(bones.isDeadOrDying(), bones + " lives");
            helper.assertValueEqual(beast.getSoulCharge(), 0f, "charge after " + bones);
        }
        killBelow(beast, helper.spawn(EntityType.PIG, 10, 2, 10), 49);
        helper.assertValueEqual(beast.getSoulCharge(), 10f, "charge after a pig 49 blocks away");
        WitherBeastSkeleton skeleton = new WitherBeastSkeleton(beast, WitherBeastSkeleton.randomWeapon(), false);
        skeleton.setPos(beast.position());
        helper.getLevel().addFreshEntity(skeleton);
        killBelow(beast, skeleton, 0);
        helper.assertValueEqual(beast.getSoulCharge(), 30f, "charge after his skeleton");
        killBelow(beast, helper.spawn(EntityType.IRON_GOLEM, 10, 2, 10), 0);
        helper.assertValueEqual(beast.getSoulCharge(), 100f, "charge after an iron golem");
        helper.succeed();
    }

    @GameTest(batch = "wither_beast_souls", template = "boss_arena")
    public static void casterHasNoCharge(GameTestHelper helper) {
        for (Stage stage : List.of(Stage.COLLAPSING, Stage.CASTER)) {
            WitherBeast beast = spawnBeast(helper);
            beast.setStage(stage);
            killBelow(beast, helper.spawn(EntityType.PIG, 10, 2, 10), 5);
            helper.assertValueEqual(beast.getSoulCharge(), 0f, "charge as " + stage);
        }
        helper.succeed();
    }

    private static List<WitherBeastRib> ribs(WitherBeast beast) {
        return beast.owned(WitherBeastRib.class);
    }

    private static List<WitherBeastSkeleton> skeletons(WitherBeast beast) {
        return beast.owned(WitherBeastSkeleton.class);
    }

    private static WitherBeastRib throwRib(GameTestHelper helper, WitherBeast beast, Vec3 spot, boolean soul) {
        WitherBeastRib rib = new WitherBeastRib(beast, helper.absoluteVec(spot), soul);
        helper.getLevel().addFreshEntity(rib);
        return rib;
    }

    private static void onTickSince(GameTestHelper helper, WitherBeast beast, BooleanSupplier start, IntConsumer action) {
        int[] startTick = {-1};
        helper.onEachTick(() -> {
            if (startTick[0] < 0 && start.getAsBoolean()) {
                startTick[0] = beast.tickCount;
            }
            if (startTick[0] >= 0) {
                action.accept(beast.tickCount - startTick[0]);
            }
        });
    }

    // its first skeleton shows that a rib has landed
    private static void onTickSinceLanding(GameTestHelper helper, WitherBeast beast, IntConsumer action) {
        onTickSince(helper, beast, () -> !skeletons(beast).isEmpty(), action);
    }

    private static void onTickSinceCast(GameTestHelper helper, WitherBeast beast, IntConsumer action) {
        onTickSince(helper, beast, () -> isCasting(beast), action);
    }

    private static IronGolem spawnSteadyGolem(GameTestHelper helper, int x) {
        IronGolem golem = spawnTarget(helper, EntityType.IRON_GOLEM, x, 2);
        helper.onEachTick(() -> golem.setHealth(golem.getMaxHealth()));
        return golem;
    }

    private static boolean isCasting(WitherBeast beast) {
        return beast.goalSelector.getAvailableGoals().stream().anyMatch(goal -> goal.isRunning() && goal.getGoal() instanceof WitherBeastAbilityGoal);
    }

    private static void readyHive(WitherBeast beast) {
        beast.setAbilityCooldown(WitherBeastAbility.WITHERED_HIVE, 0);
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", timeoutTicks = 500)
    public static void ribBreaks(GameTestHelper helper) {
        WitherBeast beast = spawnBeast(helper);
        beast.setTarget(spawnSteadyGolem(helper, 17));
        WitherBeastRib rib = throwRib(helper, beast, new Vec3(15.5, 2, 10.5), false);
        onTickSinceLanding(helper, beast, tick -> {
            if (tick == 0) {
                rib.hurt(rib.damageSources().magic(), 199);
                helper.assertValueEqual(rib.getHealth(), 1f, "health after 199 damage");
                helper.assertTrue(rib.hurtTime > 0, "rib does not flash");
            } else if (tick == 20) {
                helper.assertTrue(rib.isAlive(), "rib broke at 199 damage");
                rib.hurt(rib.damageSources().magic(), 1);
            } else if (tick == 22) {
                helper.assertTrue(rib.isRemoved(), "broken rib is still there");
            } else if (tick == 350) {
                helper.assertValueEqual(skeletons(beast).size(), 1, "skeletons of a broken rib");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", timeoutTicks = 800)
    public static void hiveSpawns(GameTestHelper helper) {
        assertHiveSpawns(helper, false);
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", timeoutTicks = 800)
    public static void soulHiveSpawnsSoulSkeletons(GameTestHelper helper) {
        assertHiveSpawns(helper, true);
    }

    private static void assertHiveSpawns(GameTestHelper helper, boolean soul) {
        WitherBeast beast = spawnBeast(helper);
        beast.setTarget(spawnSteadyGolem(helper, 17));
        throwRib(helper, beast, new Vec3(15.5, 2, 10.5), soul);
        onTickSinceLanding(helper, beast, tick -> {
            if (tick < 300) {
                helper.assertValueEqual(skeletons(beast).size(), 1, "skeletons " + tick + " ticks after landing");
            } else if (tick == 301) {
                helper.assertValueEqual(skeletons(beast).size(), 2, "skeletons after 15 seconds");
                beast.setTarget(null);
            } else if (tick == 650) {
                helper.assertValueEqual(skeletons(beast).size(), 2, "skeletons without a target");
                helper.assertTrue(skeletons(beast).stream().allMatch(skeleton -> skeleton.isSoul() == soul), "soul is not " + soul);
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena")
    public static void ribHurtsWhatItPassesOnce(GameTestHelper helper) {
        WitherBeast beast = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 2, 2, 10);
        IronGolem golem = spawnTarget(helper, EntityType.IRON_GOLEM, 15, 2);
        Pig pig = spawnTarget(helper, EntityType.PIG, 17, 2);
        Pig aside = spawnTarget(helper, EntityType.PIG, 15, 2, 13);
        WitherBeastBonePile pile = new WitherBeastBonePile(beast, 90, helper.absoluteVec(new Vec3(16.3, 2, 10.5)));
        helper.getLevel().addFreshEntity(pile);
        // a bigger hit just before does not swallow the rib's
        golem.hurt(golem.damageSources().magic(), 50);
        throwRib(helper, beast, new Vec3(17.5, 2, 10.5), false);
        helper.runAfterDelay(30, () -> {
            helper.assertValueEqual(golem.getHealth(), 910f, "golem's health");
            helper.assertValueEqual(pig.getHealth(), 960f, "pig's health");
            helper.assertValueEqual(aside.getHealth(), 1000f, "health of a pig beside the path");
            helper.assertValueEqual(pile.getHealth(), 100f, "his pile's health");
            helper.succeed();
        });
    }

    private static void assertStandsAt(GameTestHelper helper, WitherBeastRib rib, Vec3 spot, double within) {
        Vec3 off = rib.position().subtract(helper.absoluteVec(spot));
        helper.assertTrue(Math.abs(off.y) < 0.01 && off.horizontalDistance() <= within, "rib stands " + off + " from " + spot);
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena")
    public static void ribPlantsAtItsSpot(GameTestHelper helper) {
        WitherBeast beast = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 2, 2, 10);
        Vec3 spot = new Vec3(15.5, 2, 14.5);
        WitherBeastRib rib = throwRib(helper, beast, spot, false);
        helper.runAfterDelay(20, () -> {
            assertStandsAt(helper, rib, spot, 0.1);
            helper.setBlock(BlockPos.containing(spot.add(0, 1, 0)), Blocks.STONE);
        });
        helper.runAfterDelay(60, () -> {
            assertStandsAt(helper, rib, spot, 0.1);
            helper.assertValueEqual(rib.getHealth(), 200f, "health with a block over it");
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena")
    public static void ribDropsAtAWall(GameTestHelper helper) {
        for (int z = 0; z <= 20; z++) {
            for (int y = 2; y <= 9; y++) {
                helper.setBlock(12, y, z, Blocks.STONE);
            }
        }
        WitherBeast beast = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 2, 2, 10);
        WitherBeast beside = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 10, 2, 5);
        WitherBeastRib thrown = throwRib(helper, beast, new Vec3(18.5, 2, 10.5), false);
        WitherBeastRib thrownByTheWall = throwRib(helper, beside, new Vec3(18.5, 2, 5.5), false);
        helper.runAfterDelay(40, () -> {
            for (WitherBeastRib rib : List.of(thrown, thrownByTheWall)) {
                helper.assertTrue(rib.getX() < helper.absoluteVec(new Vec3(12, 2, 0)).x, "rib in or behind the wall at " + rib.position());
                helper.assertValueEqual(rib.getY(), helper.absoluteVec(new Vec3(0, 2, 0)).y, "rib's height");
            }
            helper.assertValueEqual(skeletons(beast).size(), 1, "skeletons");
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", skyAccess = true)
    public static void ribDropsAfterTwentyBlocks(GameTestHelper helper) {
        WitherBeast beast = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 5, 2, 10);
        WitherBeastRib rib = throwRib(helper, beast, new Vec3(17.5, 52, 10.5), false);
        double[] highest = new double[1];
        helper.onEachTick(() -> highest[0] = Math.max(highest[0], rib.getY() - beast.getY()));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(highest[0] > 20 && highest[0] < 26, "rib rose " + highest[0] + " blocks");
            helper.assertValueEqual(rib.getY(), beast.getY(), "rib's height");
            helper.assertValueEqual(skeletons(beast).size(), 1, "skeletons");
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena")
    public static void ribFallsWhenItsGroundBreaks(GameTestHelper helper) {
        helper.setBlock(15, 4, 10, Blocks.STONE);
        WitherBeast beast = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 5, 2, 10);
        WitherBeastRib rib = throwRib(helper, beast, new Vec3(15.5, 5, 10.5), false);
        onTickSinceLanding(helper, beast, tick -> {
            if (tick == 0) {
                assertStandsAt(helper, rib, new Vec3(15.5, 5, 10.5), 0.1);
                helper.destroyBlock(new BlockPos(15, 4, 10));
            }
        });
        helper.runAfterDelay(60, () -> {
            assertStandsAt(helper, rib, new Vec3(15.5, 2, 10.5), 0.1);
            helper.assertValueEqual(rib.getHealth(), 200f, "health after the fall");
            helper.assertValueEqual(skeletons(beast).size(), 1, "skeletons after the fall");
            helper.succeed();
        });
    }

    private static WitherBeastRib reload(GameTestHelper helper, WitherBeastRib rib) {
        CompoundTag tag = rib.saveWithoutId(new CompoundTag());
        rib.discard();
        WitherBeastRib loaded = new WitherBeastRib(EntityRegistry.WITHER_BEAST_RIB.get(), helper.getLevel());
        loaded.load(tag);
        helper.getLevel().addFreshEntity(loaded);
        return loaded;
    }

    // not among the hive tests: his death would charge their beasts
    @GameTest(batch = "wither_beast_souls", template = "boss_arena")
    public static void saveKeepsRib(GameTestHelper helper) {
        WitherBeast beast = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 2, 2, 10);
        Vec3 spot = new Vec3(17.5, 2, 10.5);
        WitherBeastRib[] rib = {throwRib(helper, beast, spot, true)};
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(skeletons(beast).isEmpty(), "the rib has landed already");
            rib[0] = reload(helper, rib[0]);
        });
        helper.runAfterDelay(30, () -> {
            assertStandsAt(helper, rib[0], spot, 0.2);
            helper.assertValueEqual(skeletons(beast).size(), 1, "skeletons of a rib loaded in flight");
            rib[0] = reload(helper, rib[0]);
        });
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(rib[0].isSoul(), "not a soul rib after load");
            helper.assertTrue(rib[0].getOwner() == beast, "owner after load is " + rib[0].getOwner());
            helper.assertValueEqual(skeletons(beast).size(), 1, "skeletons after a standing rib is loaded");
            beast.kill();
        });
        helper.runAfterDelay(55, () -> {
            helper.assertTrue(rib[0].isRemoved(), "rib outlived him");
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena")
    public static void ribOwesHimItsFirstSkeleton(GameTestHelper helper) {
        WitherBeast beast = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 2, 2, 10);
        IronGolem golem = spawnTarget(helper, EntityType.IRON_GOLEM, 15, 2);
        WitherBeastRib rib = throwRib(helper, beast, new Vec3(17.5, 2, 10.5), false);
        CompoundTag saved = save(beast);
        helper.runAfterDelay(2, beast::discard);
        helper.runAfterDelay(30, () -> {
            assertStandsAt(helper, rib, new Vec3(17.5, 2, 10.5), 0.1);
            helper.assertValueEqual(golem.getHealth(), 1000f, "golem's health");
            WitherBeastRib loaded = reload(helper, rib);
            helper.getLevel().addFreshEntity(load(helper, saved));
            helper.runAfterDelay(5, () -> {
                helper.assertValueEqual(skeletons(loaded.getOwner()).size(), 1, "skeletons once he is back");
                helper.succeed();
            });
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", timeoutTicks = 400)
    public static void atMostFiveRibs(GameTestHelper helper) {
        WitherBeast beast = spawnFighter(helper, 7, spawnSteadyGolem(helper, 10));
        List<Swing> swings = recordSwings(helper, beast);
        for (int i = 0; i < 5; i++) {
            helper.assertTrue(WitherBeastAbility.WITHERED_HIVE.canUse(beast), "no more ribs with " + i + " standing");
            throwRib(helper, beast, new Vec3(3.5 + 3 * i, 2, 18.5), false);
        }
        helper.assertFalse(WitherBeastAbility.WITHERED_HIVE.canUse(beast), "a sixth rib");
        readyHive(beast);
        helper.runAfterDelay(80, () -> {
            helper.assertFalse(isCasting(beast), "casts with five ribs standing");
            helper.assertFalse(swings.isEmpty(), "does not swing with five ribs standing");
            ribs(beast).getFirst().kill();
            helper.succeedWhen(() -> helper.assertTrue(isCasting(beast), "no cast after a rib broke"));
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", timeoutTicks = 400)
    public static void soulCastSpendsCharge(GameTestHelper helper) {
        WitherBeast beast = spawnFighter(helper, 3, spawnSteadyGolem(helper, 14));
        beast.setSoulCharge(100);
        readyHive(beast);
        onTickSinceCast(helper, beast, tick -> {
            if (tick == 0) {
                helper.assertValueEqual(beast.getSoulCharge(), 0f, "charge at the start of the cast");
                helper.assertFalse(beast.isSoulPowered(), "soul powered once the cast began");
                helper.assertTrue(beast.isSoulCast(), "not a soul cast at its start");
            } else if (tick == 30) {
                helper.assertTrue(beast.isSoulCast(), "not a soul cast after the throw");
                helper.assertValueEqual(ribs(beast).size(), 1, "ribs");
                helper.assertTrue(ribs(beast).getFirst().isSoul(), "not a soul rib");
            } else if (tick == 40) {
                helper.assertFalse(beast.isSoulCast(), "a soul cast after its end");
                readyHive(beast);
            } else if (ribs(beast).size() == 2) {
                helper.assertFalse(beast.isSoulCast(), "a soul cast without charge");
                helper.assertValueEqual(ribs(beast).stream().filter(WitherBeastRib::isSoul).count(), 1L, "soul ribs of two");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", timeoutTicks = 300)
    public static void lowHealthIsSoulPowered(GameTestHelper helper) {
        WitherBeast beast = spawnFighter(helper, 3, spawnSteadyGolem(helper, 14));
        beast.setHealth(199);
        readyHive(beast);
        onTickSinceCast(helper, beast, tick -> {
            helper.assertTrue(beast.isSoulPowered(), "not soul powered " + tick + " ticks into the cast");
            if (tick == 22) {
                helper.assertTrue(ribs(beast).getFirst().isSoul(), "not a soul rib");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", timeoutTicks = 200)
    public static void ribLeavesOnTick22(GameTestHelper helper) {
        IronGolem golem = spawnSteadyGolem(helper, 14);
        WitherBeast beast = spawnFighter(helper, 3, golem);
        List<Swing> swings = recordSwings(helper, beast);
        readyHive(beast);
        Vec3[] stand = new Vec3[1];
        float[] yaw = new float[1];
        onTickSinceCast(helper, beast, tick -> {
            if (tick < 22) {
                helper.assertTrue(ribs(beast).isEmpty(), "rib on tick " + tick);
            }
            if (tick == 10) {
                stand[0] = beast.position();
                golem.moveTo(helper.absoluteVec(new Vec3(10.5, 2, 17.5)));
            } else if (tick == 22) {
                helper.assertValueEqual(ribs(beast).size(), 1, "ribs on tick 22");
                yaw[0] = beast.getYRot();
                golem.moveTo(helper.absoluteVec(new Vec3(14.5, 2, 3.5)));
            } else if (tick > 22 && tick < 36) {
                helper.assertValueEqual(beast.getYRot(), yaw[0], "his turn after the throw");
                helper.assertTrue(swings.isEmpty(), "swung during the cast");
            } else if (tick == 36) {
                helper.assertTrue(beast.position().distanceTo(stand[0]) < 0.01, "walked during the cast");
                assertStandsAt(helper, ribs(beast).getFirst(), new Vec3(10.5, 2, 17.5), 0.2);
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", timeoutTicks = 200)
    public static void ribWithoutTarget(GameTestHelper helper) {
        IronGolem golem = spawnSteadyGolem(helper, 14);
        WitherBeast beast = spawnFighter(helper, 3, golem);
        readyHive(beast);
        onTickSinceCast(helper, beast, tick -> {
            if (tick == 10) {
                golem.discard();
            } else if (tick == 22) {
                helper.assertValueEqual(ribs(beast).size(), 1, "ribs on tick 22");
            } else if (tick == 45) {
                assertStandsAt(helper, ribs(beast).getFirst(), new Vec3(14.5, 2, 10.5), 0.2);
                helper.assertFalse(isCasting(beast), "still casts");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", timeoutTicks = 200)
    public static void stunStopsCast(GameTestHelper helper) {
        WitherBeast beast = spawnFighter(helper, 7, spawnSteadyGolem(helper, 10));
        List<Swing> swings = recordSwings(helper, beast);
        readyHive(beast);
        onTickSinceCast(helper, beast, tick -> {
            if (tick == 21) {
                beast.addEffect(new MobEffectInstance(MobEffectRegistry.STUNNED, 30));
            }
            helper.assertTrue(ribs(beast).isEmpty(), "rib of a stunned beast");
            if (tick > 23 && tick < 50) {
                helper.assertFalse(isCasting(beast), "casts while stunned");
            }
            if (tick > 50 && !swings.isEmpty()) {
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", timeoutTicks = 2000)
    public static void abilityWaitsForSwing(GameTestHelper helper) {
        IronGolem golem = spawnSteadyGolem(helper, 10);
        WitherBeast beast = spawnFighter(helper, 7, golem);
        List<Swing> swings = recordSwings(helper, beast);
        Set<Integer> parities = new HashSet<>();
        Swing[] last = new Swing[1];
        helper.onEachTick(() -> {
            if (last[0] == null) {
                if (!swings.isEmpty() && beast.tickCount == swings.getLast().start + 3 && !parities.contains(swings.getLast().start % 2)) {
                    last[0] = swings.getLast();
                    readyHive(beast);
                }
                return;
            }
            helper.assertTrue(swings.getLast() == last[0], "another attack before the ability");
            int sinceEnd = beast.tickCount - last[0].end();
            if (isCasting(beast)) {
                helper.assertTrue(sinceEnd > 0, "cast began " + -sinceEnd + " ticks before the swing's end");
                parities.add(last[0].start % 2);
                last[0] = null;
            } else {
                helper.assertTrue(sinceEnd < 2, "no cast " + sinceEnd + " ticks after the swing");
            }
            if (parities.size() == 2) {
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_hive", template = "boss_arena", timeoutTicks = 1200)
    public static void abilitiesKeepTheirPace(GameTestHelper helper) {
        WitherBeast beast = helper.spawn(EntityRegistry.WITHER_BEAST.get(), 7, 2, 10);
        beast.setTarget(spawnSteadyGolem(helper, 10));
        List<Integer> casts = new ArrayList<>();
        boolean[] wasCasting = new boolean[1];
        int longestAttack = Attack.LEAPING_STRIKE.animation.lengthInTicks;
        helper.onEachTick(() -> {
            if (isCasting(beast) && !wasCasting[0]) {
                casts.add(beast.tickCount);
            }
            wasCasting[0] = isCasting(beast);
            if (casts.size() == 2) {
                int first = casts.getFirst();
                helper.assertTrue(first >= 160 && first <= 165 + longestAttack, "first ability after " + first + " ticks");
                int wait = casts.getLast() - first;
                helper.assertTrue(wait >= 500 && wait <= 705 + longestAttack, "second ability after " + wait + " ticks");
                helper.succeed();
            }
        });
    }

    private static final Set<AbstractSkill> BLOOD_SPELLS = Set.of(SpellRegistry.BLOOD_SLASH_SPELL.get(), SpellRegistry.BLOOD_NEEDLES_SPELL.get(),
            SpellRegistry.WITHER_SKULL_SPELL.get());

    private record SpellCast(AbstractSkill spell, int level, int tick, double distance) {
    }

    private static WitherBeast spawnCaster(GameTestHelper helper, Vec3 spot, LivingEntity target) {
        WitherBeast beast = helper.spawn(EntityRegistry.WITHER_BEAST.get(), spot);
        beast.setStage(Stage.CASTER);
        beast.setTarget(target);
        return beast;
    }

    private static List<SpellCast> recordSpells(GameTestHelper helper, WitherBeast beast, LivingEntity target) {
        List<SpellCast> casts = new ArrayList<>();
        WitherBeastSkeletonGameTests.listen(helper, SkillCastEvent.PreCast.class, event -> {
            if (event.getCastContext().entityOwner() == beast) {
                casts.add(new SpellCast(event.getCastContext().skill().value(), event.getCastContext().getSkillLevel(), beast.tickCount, beast.distanceTo(target)));
            }
        });
        return casts;
    }

    private static Set<AbstractSkill> spells(List<SpellCast> casts) {
        return casts.stream().map(SpellCast::spell).collect(Collectors.toSet());
    }

    // the last pattern may still be under way, so it is left out
    private static List<List<SpellCast>> patterns(List<SpellCast> casts) {
        List<List<SpellCast>> patterns = new ArrayList<>();
        for (SpellCast cast : casts) {
            if (patterns.isEmpty() || cast.spell != patterns.getLast().getFirst().spell) {
                patterns.add(new ArrayList<>());
            }
            patterns.getLast().add(cast);
        }
        return patterns.subList(0, Math.max(0, patterns.size() - 1));
    }

    private static void assertKeepsCasting(GameTestHelper helper, WitherBeast beast, List<SpellCast> casts) {
        int last = casts.isEmpty() ? 0 : casts.getLast().tick;
        helper.assertTrue(beast.tickCount - last <= 80, "no spell for " + (beast.tickCount - last) + " ticks");
    }

    private static void assertClearOfBlocks(GameTestHelper helper, WitherBeast beast) {
        helper.assertTrue(helper.getLevel().noCollision(beast), "in a block at " + helper.relativeVec(beast.position()));
    }

    private static void buildRoom(GameTestHelper helper, int reach) {
        for (int x = 9 - reach; x <= 11 + reach; x++) {
            for (int z = 9 - reach; z <= 11 + reach; z++) {
                boolean wall = Math.abs(x - 10) > reach || Math.abs(z - 10) > reach;
                for (int y = wall ? 2 : 5; y <= 5; y++) {
                    helper.setBlock(x, y, z, Blocks.STONE);
                }
            }
        }
    }

    private static IronGolem spawnStillGolem(GameTestHelper helper, int x) {
        IronGolem golem = spawnSteadyGolem(helper, x);
        golem.setNoAi(true);
        return golem;
    }

    private static WitherBeastCasterGoal casterGoal(WitherBeast beast) {
        return (WitherBeastCasterGoal) beast.goalSelector.getAvailableGoals().stream()
                .filter(goal -> goal.getGoal() instanceof WitherBeastCasterGoal)
                .findFirst().orElseThrow().getGoal();
    }

    private static List<Integer> recordWindups(GameTestHelper helper, WitherBeast beast) {
        List<Integer> windups = new ArrayList<>();
        boolean[] windingUp = new boolean[1];
        helper.onEachTick(() -> {
            boolean winds = casterGoal(beast).isWindingUp();
            if (winds && !windingUp[0]) {
                windups.add(beast.tickCount);
            }
            windingUp[0] = winds;
        });
        return windups;
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 400)
    public static void windsUpBeforeEachSpell(GameTestHelper helper) {
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), golem);
        List<SpellCast> casts = recordSpells(helper, beast, golem);
        List<Integer> windups = recordWindups(helper, beast);
        helper.runAfterDelay(300, () -> {
            helper.assertTrue(casts.size() >= 5, "only " + casts.size() + " spells in 300 ticks");
            for (int i = 0; i < casts.size(); i++) {
                helper.assertValueEqual(casts.get(i).tick - windups.get(i), 12, "ticks from windup to " + casts.get(i).spell);
            }
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 200)
    public static void stunInTheWindupCastsNothing(GameTestHelper helper) {
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), golem);
        List<SpellCast> casts = recordSpells(helper, beast, golem);
        List<Integer> windups = recordWindups(helper, beast);
        int[] stunned = new int[1];
        helper.onEachTick(() -> {
            if (stunned[0] == 0) {
                if (!windups.isEmpty() && beast.tickCount == windups.getFirst() + 6) {
                    beast.addEffect(new MobEffectInstance(MobEffectRegistry.STUNNED, 30));
                    stunned[0] = beast.tickCount;
                }
            } else if (!casts.isEmpty()) {
                helper.assertTrue(casts.getFirst().tick >= stunned[0] + 30 + 12, "a spell " + (casts.getFirst().tick - stunned[0]) + " ticks after the stun");
                helper.assertValueEqual(casts.getFirst().tick - windups.getLast(), 12, "ticks from windup to spell");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 200)
    public static void deadTargetEndsTheWindup(GameTestHelper helper) {
        IronGolem first = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), first);
        List<SpellCast> casts = recordSpells(helper, beast, first);
        List<Integer> windups = recordWindups(helper, beast);
        int[] died = new int[1];
        helper.onEachTick(() -> {
            if (died[0] == 0) {
                if (!windups.isEmpty() && beast.tickCount == windups.getFirst() + 6) {
                    first.kill();
                    died[0] = beast.tickCount;
                }
            } else if (beast.tickCount == died[0] + 20) {
                helper.assertTrue(casts.isEmpty(), "a spell at a dead target");
                beast.setTarget(spawnStillGolem(helper, 12));
            } else if (!casts.isEmpty()) {
                helper.assertValueEqual(casts.getFirst().tick - windups.getLast(), 12, "ticks from windup to spell");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 200)
    public static void finishesAWindupAtATargetBehindAWall(GameTestHelper helper) {
        IronGolem golem = spawnStillGolem(helper, 16);
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), golem);
        List<SpellCast> casts = recordSpells(helper, beast, golem);
        List<Integer> windups = recordWindups(helper, beast);
        boolean[] walled = new boolean[1];
        helper.onEachTick(() -> {
            if (!walled[0] && !windups.isEmpty() && beast.tickCount == windups.getFirst() + 6) {
                walled[0] = true;
                for (int x = 14; x <= 18; x++) {
                    for (int z = 8; z <= 12; z++) {
                        for (int y = 2; y <= 6; y++) {
                            if (x == 14 || x == 18 || z == 8 || z == 12 || y == 6) {
                                helper.setBlock(x, y, z, Blocks.OBSIDIAN);
                            }
                        }
                    }
                }
                helper.runAfterDelay(30, () -> {
                    helper.assertValueEqual(casts.size(), 1, "spells at a target behind a wall");
                    helper.assertValueEqual(casts.getFirst().tick - windups.getFirst(), 12, "ticks from windup to spell");
                    helper.succeed();
                });
            }
        });
    }

    private static void assertWalkCycleRests(GameTestHelper helper, WitherBeast beast) {
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(beast.walkAnimation.speed() < 0.01, "walk cycle still at " + beast.walkAnimation.speed());
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena")
    public static void walkCycleComesToRestAfterAHit(GameTestHelper helper) {
        WitherBeast beast = spawnCaster(helper, new Vec3(10.5, 3, 10.5), null);
        helper.runAfterDelay(5, () -> {
            beast.hurt(beast.damageSources().generic(), 5);
            helper.assertTrue(beast.walkAnimation.speed() > 1, "a hit does not start the walk cycle");
            assertWalkCycleRests(helper, beast);
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 200)
    public static void walkCycleRestsAfterTheCollapse(GameTestHelper helper) {
        WitherBeast beast = helper.spawn(EntityRegistry.WITHER_BEAST.get(), new Vec3(10.5, 2, 10.5));
        helper.runAfterDelay(5, () -> hit(beast, LETHAL));
        boolean[] stood = new boolean[1];
        helper.onEachTick(() -> {
            if (!stood[0] && beast.getStage() == Stage.CASTER) {
                stood[0] = true;
                beast.walkAnimation.setSpeed(1.5f);
                assertWalkCycleRests(helper, beast);
            }
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 3000)
    public static void keepsCasting(GameTestHelper helper) {
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), golem);
        List<SpellCast> casts = recordSpells(helper, beast, golem);
        helper.onEachTick(() -> assertKeepsCasting(helper, beast, casts));
        helper.runAfterDelay(400, () -> helper.succeedWhen(() -> {
            List<List<SpellCast>> patterns = patterns(casts);
            helper.assertValueEqual(patterns.stream().map(pattern -> pattern.getFirst().spell).collect(Collectors.toSet()), BLOOD_SPELLS, "patterns seen");
        }));
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 1000)
    public static void patternsFollowTheList(GameTestHelper helper) {
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), golem);
        List<SpellCast> casts = recordSpells(helper, beast, golem);
        helper.runAfterDelay(900, () -> {
            List<List<SpellCast>> patterns = patterns(casts);
            helper.assertTrue(patterns.size() >= 8, "only " + patterns.size() + " patterns in 900 ticks");
            for (int i = 0; i < patterns.size(); i++) {
                List<SpellCast> pattern = patterns.get(i);
                AbstractSkill opener = pattern.getFirst().spell;
                int size = pattern.size();
                // a pattern twice in a row would be longer
                boolean right = opener == SpellRegistry.WITHER_SKULL_SPELL.get() ? size == 3 : size == 2 || size == 3 && opener == SpellRegistry.BLOOD_SLASH_SPELL.get();
                helper.assertTrue(right, size + " casts from " + opener);
                for (int j = 1; j < size; j++) {
                    helper.assertValueEqual(pattern.get(j).tick - pattern.get(j - 1).tick, 15, "ticks between casts from " + opener);
                }
                if (i > 0) {
                    int pause = pattern.getFirst().tick - patterns.get(i - 1).getLast().tick;
                    helper.assertTrue(pause >= 50 && pause <= 70, pause + " ticks between patterns");
                }
                helper.assertValueEqual(pattern.getFirst().level, 1, "spell level");
            }
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 3000)
    public static void fliesFartherBetweenPatterns(GameTestHelper helper) {
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), golem);
        List<Heard> sounds = recordSounds(helper, beast);
        Map<Integer, Vec3> places = new HashMap<>();
        helper.onEachTick(() -> {
            places.put(beast.tickCount, beast.position());
            // the longest flight takes under 50 ticks
            List<Double> flights = heard(sounds, SoundEvents.BREEZE_DEFLECT).stream()
                    .filter(flight -> flight.pitch == 0.5f && places.containsKey(flight.tick - 1) && places.containsKey(flight.tick + 50))
                    .map(flight -> places.get(flight.tick - 1).distanceTo(places.get(flight.tick + 50)))
                    .toList();
            if (flights.size() == 8) {
                // he bobs by up to 0.15 blocks
                long farFlights = flights.stream().filter(flight -> flight >= 7.7).count();
                helper.assertTrue(farFlights >= 5, "flies far in " + farFlights + " of 8 flights: " + flights);
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 800)
    public static void hoversFourSecondsBetweenMoves(GameTestHelper helper) {
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), golem);
        List<Integer> waits = new ArrayList<>();
        int[] lastMove = new int[1];
        helper.onEachTick(() -> {
            // he bobs by less
            boolean isMoving = beast.position().distanceTo(new Vec3(beast.xo, beast.yo, beast.zo)) > 0.3;
            if (isMoving) {
                int wait = beast.tickCount - lastMove[0];
                if (lastMove[0] > 0 && wait > 1) {
                    waits.add(wait);
                }
                lastMove[0] = beast.tickCount;
            }
        });
        helper.runAfterDelay(700, () -> {
            helper.assertTrue(waits.size() >= 5, "only " + waits.size() + " waits in 700 ticks");
            helper.assertTrue(waits.stream().allMatch(wait -> wait >= 80), "ticks between moves: " + waits);
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 3000)
    public static void spellDamage(GameTestHelper helper) {
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), golem);
        helper.assertValueEqual(beast.getAttributeValue(BLOOD_SPELL_POWER), 1.5, "blood spell power");
        helper.assertValueEqual(beast.getAttributeValue(SPELL_POWER), 1.0, "spell power");
        // without a player on the server Iron's has not read the spells' schools, and takes every spell for evocation
        beast.getAttribute(EVOCATION_SPELL_POWER).setBaseValue(1.5);
        Map<String, Set<Float>> damages = new TreeMap<>();
        WitherBeastSkeletonGameTests.listen(helper, LivingIncomingDamageEvent.class, event -> {
            Entity shot = event.getSource().getDirectEntity();
            // the bleeding that this mod adds to blood spells has none
            if (event.getEntity() == golem && shot != null) {
                damages.computeIfAbsent(EntityType.getKey(shot.getType()).getPath(), key -> new HashSet<>()).add(event.getOriginalAmount());
            }
        });
        helper.succeedWhen(() -> helper.assertValueEqual(damages, Map.of("blood_slash", Set.of(15f), "blood_needle", Set.of(3f),
                "wither_skull", Set.of(9f)), "damage of each spell"));
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 6000)
    public static void everySlashHurts(GameTestHelper helper) {
        // far from the middle, so that he has room to be far from it
        IronGolem golem = spawnStillGolem(helper, 3);
        WitherBeast beast = spawnCaster(helper, new Vec3(15.5, 2, 10.5), golem);
        List<SpellCast> casts = recordSpells(helper, beast, golem);
        List<Entity> slashes = new ArrayList<>();
        Set<Entity> hurtful = new HashSet<>();
        Set<SpellCast> beforeADart = new HashSet<>();
        WitherBeastSkeletonGameTests.listen(helper, EntityJoinLevelEvent.class, event -> {
            if (event.getEntity() instanceof BloodSlashProjectile slash && slash.getOwner() == beast) {
                slashes.add(slash);
            }
        });
        WitherBeastSkeletonGameTests.listen(helper, LivingDamageEvent.Post.class, event -> {
            if (event.getEntity() == golem && event.getNewDamage() > 0) {
                hurtful.add(event.getSource().getDirectEntity());
            }
        });
        helper.onEachTick(() -> {
            boolean hasJustCast = !casts.isEmpty() && casts.getLast().tick == beast.tickCount;
            if (hasJustCast && casts.getLast().distance >= 10 && isFirstSlash(casts)) {
                beforeADart.add(casts.getLast());
                dartTo(beast, golem.position().lerp(beast.position(), 0.3));
            }
        });
        helper.succeedWhen(() -> {
            int cast = 0;
            int dartsSeen = 0;
            for (List<SpellCast> pattern : patterns(casts)) {
                if (pattern.getFirst().spell != SpellRegistry.BLOOD_SLASH_SPELL.get()) {
                    continue;
                }
                for (int i = 0; i < pattern.size(); i++) {
                    Entity slash = slashes.get(cast++);
                    if (beast.tickCount > pattern.get(i).tick + 30 && !hurtful.contains(slash)) {
                        helper.fail("slash " + (i + 1) + " of " + pattern + " did not hurt");
                    }
                }
                if (beforeADart.contains(pattern.getFirst())) {
                    dartsSeen++;
                }
            }
            helper.assertTrue(dartsSeen >= 3, dartsSeen + " darts toward the golem after a slash");
        });
    }

    private static boolean isFirstSlash(List<SpellCast> casts) {
        AbstractSkill before = casts.size() == 1 ? null : casts.get(casts.size() - 2).spell;
        return casts.getLast().spell == SpellRegistry.BLOOD_SLASH_SPELL.get() && before != SpellRegistry.BLOOD_SLASH_SPELL.get();
    }

    private static void dartTo(WitherBeast beast, Vec3 spot) {
        WitherBeastCasterGoal goal = (WitherBeastCasterGoal) beast.goalSelector.getAvailableGoals().stream()
                .filter(wrapped -> wrapped.getGoal() instanceof WitherBeastCasterGoal)
                .findFirst().orElseThrow().getGoal();
        try {
            Field goalSpot = WitherBeastCasterGoal.class.getDeclaredField("spot");
            goalSpot.setAccessible(true);
            goalSpot.set(goal, spot);
            Field nextDartTick = WitherBeastCasterGoal.class.getDeclaredField("nextDartTick");
            nextDartTick.setAccessible(true);
            nextDartTick.setInt(goal, beast.tickCount + 30);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 700)
    public static void keepsDistance(GameTestHelper helper) {
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(8.5, 2, 10.5), golem);
        int[] inRange = new int[1];
        helper.onEachTick(() -> {
            helper.assertTrue(beast.getY() >= golem.getY(), "below the floor");
            assertClearOfBlocks(helper, beast);
            double distance = beast.distanceTo(golem);
            helper.assertTrue(distance <= 16, distance + " blocks away");
            if (helper.getTick() > 100 && helper.getTick() <= 600 && distance >= 5) {
                inRange[0]++;
            }
        });
        helper.runAfterDelay(610, () -> {
            helper.assertTrue(inRange[0] >= 450, "far enough on " + inRange[0] + " ticks of 500");
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 700)
    public static void hoversAtMostFiveBlocksUp(GameTestHelper helper) {
        // on a pillar 8 blocks high
        for (int y = 2; y <= 9; y++) {
            helper.setBlock(10, y, 10, Blocks.STONE);
        }
        IronGolem golem = spawnSteadyGolem(helper, 10);
        golem.setNoAi(true);
        golem.moveTo(helper.absoluteVec(new Vec3(10.5, 10, 10.5)));
        WitherBeast beast = spawnCaster(helper, new Vec3(2.5, 2, 10.5), golem);
        List<SpellCast> casts = recordSpells(helper, beast, golem);
        double floor = beast.getY();
        helper.onEachTick(() -> {
            // he bobs by up to 0.15 blocks
            helper.assertTrue(beast.getY() - floor <= 5.2, "hovers " + (beast.getY() - floor) + " blocks up");
        });
        helper.runAfterDelay(600, () -> {
            helper.assertTrue(patterns(casts).size() >= 5, "only " + patterns(casts).size() + " patterns in 600 ticks");
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 300)
    public static void stunnedCasterHangs(GameTestHelper helper) {
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), golem);
        List<SpellCast> casts = recordSpells(helper, beast, golem);
        Vec3[] stunnedAt = new Vec3[1];
        int[] castsBefore = new int[1];
        helper.onEachTick(() -> {
            if (stunnedAt[0] == null) {
                if (helper.getTick() > 30 && beast.getDeltaMovement().length() > 0.5) {
                    beast.addEffect(new MobEffectInstance(MobEffectRegistry.STUNNED, 40));
                    stunnedAt[0] = beast.position();
                    castsBefore[0] = casts.size();
                }
                return;
            }
            if (beast.hasEffect(MobEffectRegistry.STUNNED)) {
                helper.assertValueEqual(casts.size(), castsBefore[0], "casts of a stunned caster");
                double drift = beast.position().distanceTo(stunnedAt[0]);
                helper.assertTrue(drift < 0.5, "drifts " + drift + " blocks");
            } else if (casts.size() > castsBefore[0]) {
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 400)
    public static void deadCasterFalls(GameTestHelper helper) {
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), spawnStillGolem(helper, 10));
        double floor = beast.getY();
        Vec3[] diedAt = new Vec3[1];
        helper.onEachTick(() -> {
            if (diedAt[0] == null) {
                if (beast.getDeltaMovement().length() > 0.5 && beast.getY() > floor + 1.5) {
                    diedAt[0] = beast.position();
                    beast.kill();
                }
                return;
            }
            double drift = beast.position().subtract(diedAt[0]).horizontalDistance();
            helper.assertTrue(drift < 0.5, "drifts " + drift + " blocks");
            if (beast.isRemoved()) {
                helper.assertValueEqual(beast.getY(), floor, "height of his body");
                helper.succeed();
            }
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 200)
    public static void collapseEndsInASpell(GameTestHelper helper) {
        IronGolem golem = spawnStillGolem(helper, 14);
        WitherBeast beast = spawnFighter(helper, 5, golem);
        List<SpellCast> casts = recordSpells(helper, beast, golem);
        helper.runAfterDelay(20, () -> hit(beast, LETHAL));
        helper.runAfterDelay(20 + WitherBeast.COLLAPSE_TICKS - 2, () -> {
            helper.assertValueEqual(beast.getStage(), Stage.COLLAPSING, "stage late in the collapse");
            helper.assertTrue(casts.isEmpty(), "a spell before the end of the collapse");
        });
        helper.runAfterDelay(20 + WitherBeast.COLLAPSE_TICKS + 20, () -> {
            helper.assertValueEqual(beast.getStage(), Stage.CASTER, "stage after the collapse");
            assertHealth(helper, beast, 400f, "caster health");
            helper.assertFalse(casts.isEmpty(), "no spell in the caster's first second");
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena")
    public static void stunnedCasterHangsInWater(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 2, 0, 20, 8, 20)) {
            helper.setBlock(pos, Blocks.WATER);
        }
        WitherBeast beast = spawnCaster(helper, new Vec3(10.5, 4, 10.5), null);
        Vec3 spot = beast.position();
        beast.addEffect(new MobEffectInstance(MobEffectRegistry.STUNNED, 60));
        helper.runAfterDelay(50, () -> {
            double drift = beast.position().distanceTo(spot);
            helper.assertTrue(drift < 0.5, "drifts " + drift + " blocks");
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 400)
    public static void lowRoom(GameTestHelper helper) {
        buildRoom(helper, 4);
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(8.5, 2, 8.5), golem);
        List<SpellCast> casts = recordSpells(helper, beast, golem);
        AABB room = new AABB(helper.absoluteVec(new Vec3(6, 2, 6)), helper.absoluteVec(new Vec3(15, 5, 15)));
        helper.onEachTick(() -> {
            assertKeepsCasting(helper, beast, casts);
            assertClearOfBlocks(helper, beast);
            helper.assertTrue(room.contains(beast.position()), "left the room");
        });
        helper.runAfterDelay(300, helper::succeed);
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 500)
    public static void noSkullsUpClose(GameTestHelper helper) {
        buildRoom(helper, 3);
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(8.5, 2, 8.5), golem);
        List<SpellCast> casts = recordSpells(helper, beast, golem);
        helper.runAfterDelay(400, () -> {
            helper.assertFalse(casts.isEmpty(), "no spell");
            helper.assertFalse(spells(casts).contains(SpellRegistry.WITHER_SKULL_SPELL.get()), "Wither Skull within 6 blocks");
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 600)
    public static void fliesAroundAWall(GameTestHelper helper) {
        for (int x = 0; x <= 20; x++) {
            for (int z = 0; z <= 20; z++) {
                boolean wall = (x == 10 || x == 11) && z <= 18;
                for (int y = wall ? 2 : 6; y <= 6; y++) {
                    helper.setBlock(x, y, z, Blocks.STONE);
                }
            }
        }
        IronGolem golem = spawnStillGolem(helper, 13);
        // nothing within 14 blocks on his side of the wall sees the golem
        golem.moveTo(helper.absoluteVec(new Vec3(13.5, 2, 5.5)));
        WitherBeast beast = spawnCaster(helper, new Vec3(8.5, 2, 8.5), golem);
        helper.onEachTick(() -> assertClearOfBlocks(helper, beast));
        boolean[] hurt = new boolean[1];
        WitherBeastSkeletonGameTests.listen(helper, LivingDamageEvent.Post.class, event -> hurt[0] |= event.getEntity() == golem);
        helper.succeedWhen(() -> helper.assertTrue(hurt[0], "golem behind the wall is not hurt"));
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 600)
    public static void followsTargetIntoCover(GameTestHelper helper) {
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(2.5, 2, 10.5), golem);
        List<SpellCast> casts = recordSpells(helper, beast, golem);
        int[] coveredTick = new int[1];
        helper.onEachTick(() -> {
            assertClearOfBlocks(helper, beast);
            if (coveredTick[0] == 0 && !casts.isEmpty()) {
                coveredTick[0] = beast.tickCount;
                // a hut whose door is on the far side
                for (BlockPos pos : BlockPos.betweenClosed(8, 2, 8, 12, 5, 12)) {
                    boolean isInside = pos.getY() < 5 && Math.abs(pos.getX() - 10) <= 1 && Math.abs(pos.getZ() - 10) <= 1;
                    boolean isDoor = pos.getY() < 5 && pos.getX() == 12 && pos.getZ() == 10;
                    if (!isInside && !isDoor) {
                        helper.setBlock(pos, Blocks.STONE);
                    }
                }
            }
        });
        boolean[] hurt = new boolean[1];
        WitherBeastSkeletonGameTests.listen(helper, LivingDamageEvent.Post.class, event -> {
            boolean isShot = event.getEntity() == golem && event.getSource().getDirectEntity() != null;
            // by then the shots from before the hut have landed
            hurt[0] |= isShot && coveredTick[0] > 0 && beast.tickCount > coveredTick[0] + 40;
        });
        helper.succeedWhen(() -> helper.assertTrue(hurt[0], "golem in the hut is not hurt"));
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 600)
    public static void castsOverALowWall(GameTestHelper helper) {
        // a low ceiling, so that from afar he sees the sheep's eyes over the wall, but not its middle
        for (int x = 0; x <= 20; x++) {
            for (int z = 0; z <= 20; z++) {
                helper.setBlock(x, 5, z, Blocks.STONE);
                if (Math.max(Math.abs(x - 10), Math.abs(z - 10)) == 1) {
                    helper.setBlock(x, 2, z, Blocks.STONE);
                }
            }
        }
        Sheep sheep = spawnTarget(helper, EntityType.SHEEP, 10, 2);
        sheep.setNoAi(true);
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), sheep);
        List<SpellCast> casts = recordSpells(helper, beast, sheep);
        Map<Integer, Boolean> seesMiddle = new HashMap<>();
        helper.onEachTick(() -> {
            sheep.setHealth(sheep.getMaxHealth());
            seesMiddle.put(beast.tickCount,
                    WitherBeast.clipBlocks(helper.getLevel(), beast.getEyePosition(), sheep.getBoundingBox().getCenter()).getType() == HitResult.Type.MISS);
            for (SpellCast cast : casts) {
                // he looks as the windup starts, from where the tick before left him
                helper.assertTrue(seesMiddle.getOrDefault(cast.tick - 13, true), "winds up for " + cast + " at the wall");
            }
        });
        boolean[] hurt = new boolean[1];
        WitherBeastSkeletonGameTests.listen(helper, LivingDamageEvent.Post.class, event ->
                hurt[0] |= event.getEntity() == sheep && event.getSource().getDirectEntity() instanceof BloodSlashProjectile);
        helper.runAfterDelay(200, () -> helper.succeedWhen(() -> helper.assertTrue(hurt[0], "no slash hurts the sheep")));
    }

    @GameTest(batch = "wither_beast_caster", template = "boss_arena", timeoutTicks = 3000)
    public static void spellsSpareHisSide(GameTestHelper helper) {
        IronGolem golem = spawnStillGolem(helper, 10);
        WitherBeast beast = spawnCaster(helper, new Vec3(3.5, 2, 10.5), golem);
        List<LivingEntity> friends = new ArrayList<>();
        for (Vec3 side : List.of(new Vec3(2, 0, 0), new Vec3(-2, 0, 0), new Vec3(0, 0, 2), new Vec3(0, 0, -2))) {
            WitherBeastSkeleton skeleton = new WitherBeastSkeleton(beast, WitherBeastSkeleton.randomWeapon(), false);
            skeleton.setNoAi(true);
            skeleton.moveTo(golem.position().add(side));
            friends.add(skeleton);
            friends.add(new WitherBeastBonePile(beast, 90, golem.position().add(side.yRot(Mth.HALF_PI / 2))));
        }
        friends.forEach(helper.getLevel()::addFreshEntity);
        List<SpellCast> casts = recordSpells(helper, beast, golem);
        // until then the skeletons rise, and nothing hurts them
        helper.runAfterDelay(100, casts::clear);
        helper.runAfterDelay(101, () -> helper.succeedWhen(() -> {
            for (LivingEntity friend : friends) {
                helper.assertFalse(friend instanceof WitherBeastSkeleton skeleton && skeleton.isRising(), "still rising");
                if (friend.getHealth() < friend.getMaxHealth()) {
                    helper.fail(friend + " is hurt");
                }
            }
            helper.assertValueEqual(patterns(casts).stream().map(pattern -> pattern.getFirst().spell).collect(Collectors.toSet()), BLOOD_SPELLS, "patterns seen");
        }));
    }

    private static FakePlayer addPlayer(GameTestHelper helper, Vec3 spot) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "near"));
        player.moveTo(helper.absoluteVec(spot));
        helper.getLevel().addNewPlayer(player);
        onEnd(helper, player::discard);
        return player;
    }

    @GameTest(batch = "wither_beast_step", template = "boss_arena", timeoutTicks = 300)
    public static void onlyCastsHisPatternsAtAPlayerBesideHim(GameTestHelper helper) {
        FakePlayer player = addPlayer(helper, new Vec3(10.5, 2, 10.5));
        WitherBeast beast = spawnCaster(helper, new Vec3(7.5, 2, 10.5), player);
        List<SpellCast> casts = recordSpells(helper, beast, player);
        helper.onEachTick(() -> player.moveTo(beast.position().add(2, 0, 0)));
        helper.runAfterDelay(250, () -> {
            helper.assertTrue(BLOOD_SPELLS.containsAll(spells(casts)) && !casts.isEmpty(), "casts " + spells(casts));
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_step", template = "boss_arena", timeoutTicks = 500)
    public static void castsAtAPlayerInARoom(GameTestHelper helper) {
        buildRoom(helper, 4);
        FakePlayer player = addPlayer(helper, new Vec3(10.5, 2, 10.5));
        WitherBeast beast = spawnCaster(helper, new Vec3(8.5, 2, 8.5), player);
        List<SpellCast> casts = recordSpells(helper, beast, player);
        helper.onEachTick(() -> {
            assertClearOfBlocks(helper, beast);
            assertKeepsCasting(helper, beast, casts);
        });
        helper.runAfterDelay(400, helper::succeed);
    }
}
