package com.example.cqsarmory.gametest;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.ability.AbilityArrow;
import com.example.cqsarmory.data.entity.living.WitherBeast;
import com.example.cqsarmory.data.entity.living.WitherBeastBonePile;
import com.example.cqsarmory.data.entity.living.WitherBeastSkeleton;
import com.example.cqsarmory.registry.CQSpellRegistry;
import com.example.cqsarmory.registry.EntityRegistry;
import com.example.cqsarmory.registry.ItemRegistry;
import com.example.cqsarmory.registry.MobEffectRegistry;
import com.mojang.authlib.GameProfile;
import io.redspace.bowattributes.registry.BowAttributes;
import io.redspace.skillcasting.api.event.SkillCastEvent;
import io.redspace.skillcasting.data.AbstractSkill;
import io.redspace.skillcasting.data.SkillcastingData;
import io.redspace.skillcasting.relation.Allyship;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimMaterials;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

@GameTestHolder(CqsArmory.MODID)
@PrefixGameTestTemplate(false)
public class WitherBeastSkeletonGameTests {
    private static final int RISE_TICKS = 80;
    private static final int DRAW_TICKS = 20;
    private static final float LETHAL = 10000;

    private static WitherBeast spawnOwner(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 3, 2, 3);
    }

    private static IronGolem spawnGolem(GameTestHelper helper, int x, int z) {
        return WitherBeastGameTests.spawnTarget(helper, EntityType.IRON_GOLEM, x, 2, z);
    }

    private static WitherBeastSkeleton spawnSkeleton(GameTestHelper helper, WitherBeast owner, Item weapon, boolean soul, int x) {
        return spawnSkeleton(helper, owner, weapon, soul, x + 0.5, 10.5);
    }

    private static WitherBeastSkeleton spawnSkeleton(GameTestHelper helper, WitherBeast owner, Item weapon, boolean soul, double x, double z) {
        WitherBeastSkeleton skeleton = new WitherBeastSkeleton(owner, weapon, soul);
        skeleton.moveTo(helper.absoluteVec(new Vec3(x, 2, z)));
        helper.getLevel().addFreshEntity(skeleton);
        return skeleton;
    }

    private static Item rapier() {
        return ItemRegistry.WITHERSTEEL_WEAPONSET.rapier().asItem();
    }

    @GameTest(template = "boss_arena")
    public static void weaponsAreTheTwelve(GameTestHelper helper) {
        Set<Item> weapons = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            weapons.add(WitherBeastSkeleton.randomWeapon());
        }
        var set = ItemRegistry.WITHERSTEEL_WEAPONSET;
        helper.assertValueEqual(weapons, Set.of(set.warhammer().asItem(), set.greatsword().asItem(), set.greataxe().asItem(), set.halberd().asItem(),
                set.scythe().asItem(), set.mace().asItem(), set.spear().asItem(), set.rapier().asItem(),
                set.shortbow().asItem(), set.recurve().asItem(), set.longbow().asItem(), set.crossbow().asItem()), "skeleton weapons");
        helper.succeed();
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void skeletonSwingsWarhammer(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.warhammer().asItem(), 21, 20, 40);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void skeletonSwingsGreataxe(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.greataxe().asItem(), 18, 14, 32);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void skeletonSwingsGreatsword(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.greatsword().asItem(), 17, 14, 34);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void skeletonSwingsHalberd(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.halberd().asItem(), 16, 13, 30);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void skeletonSwingsScythe(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.scythe().asItem(), 16, 12, 30);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void skeletonSwingsMace(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.mace().asItem(), 15, 9, 26);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void skeletonThrustsSpear(GameTestHelper helper) {
        assertSwing(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.spear().asItem(), 15, 8, 26);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void skeletonLungesWithRapier(GameTestHelper helper) {
        assertSwing(helper, rapier(), 12, 5, 16);
    }

    private static void assertSwing(GameTestHelper helper, Item weapon, float damage, int hitTick, int cycle) {
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnGolem(helper, 12, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, weapon, false, 10);
        int[] swingStart = new int[1];
        List<Integer> hitTicks = new ArrayList<>();
        List<Float> damages = new ArrayList<>();
        helper.onEachTick(() -> {
            if (swingStart[0] == 0 && skeleton.swinging) {
                swingStart[0] = skeleton.tickCount;
            }
        });
        Consumer<LivingDamageEvent.Post> onDamage = event -> {
            if (event.getSource().getDirectEntity() == skeleton && event.getSource().is(DamageTypes.MOB_ATTACK)) {
                hitTicks.add(skeleton.tickCount);
                damages.add(event.getNewDamage());
            }
        };
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, onDamage);
        WitherBeastGameTests.onEnd(helper, () -> NeoForge.EVENT_BUS.unregister(onDamage));
        helper.succeedWhen(() -> {
            helper.assertTrue(hitTicks.size() >= 2, "two swing hits");
            helper.assertValueEqual(hitTicks.get(0) - swingStart[0], hitTick, "ticks from swing to hit");
            helper.assertValueEqual(hitTicks.get(1) - hitTicks.get(0), cycle, "ticks between hits");
            helper.assertValueEqual(damages.get(0), damage, "swing damage");
            helper.assertTrue(golem.hasEffect(MobEffects.WITHER), "golem is not withered");
        });
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 200)
    public static void spearReachesNoFarther(GameTestHelper helper) {
        WitherBeast owner = spawnOwner(helper);
        owner.setTarget(spawnGolem(helper, 14, 10));
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, ItemRegistry.WITHERSTEEL_WEAPONSET.spear().asItem(), false, 10);
        holdInPlace(skeleton);
        helper.onEachTick(() -> helper.assertFalse(skeleton.swinging, "swings from 4 blocks away"));
        helper.runAfterDelay(RISE_TICKS + 60, helper::succeed);
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void recurveBowDodgesNothing(GameTestHelper helper) {
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, spawnOwner(helper), ItemRegistry.WITHERSTEEL_WEAPONSET.recurve().asItem(), false, 10);
        helper.runAfterDelay(RISE_TICKS + 5, () -> {
            for (int i = 0; i < 200; i++) {
                skeleton.invulnerableTime = 0;
                helper.assertTrue(skeleton.hurt(skeleton.damageSources().magic(), 1), "dodged hit " + i);
                skeleton.setHealth(skeleton.getMaxHealth());
            }
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 200)
    public static void risesFirst(GameTestHelper helper) {
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnGolem(helper, 12, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, rapier(), false, 10);
        Vec3 spot = skeleton.position();
        helper.onEachTick(() -> {
            if (skeleton.tickCount < RISE_TICKS) {
                helper.assertTrue(skeleton.isRising(), "up after " + skeleton.tickCount + " ticks");
                helper.assertFalse(skeleton.hurt(skeleton.damageSources().mobAttack(golem), 5), "hurt while rising");
                helper.assertFalse(skeleton.isPushable(), "pushable while rising");
                helper.assertFalse(skeleton.swinging, "swings while rising");
                helper.assertValueEqual(skeleton.position(), spot, "position while rising");
            } else {
                helper.assertFalse(skeleton.isRising(), "still rising after " + skeleton.tickCount + " ticks");
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(skeleton.swinging, "does not fight");
            helper.assertTrue(skeleton.hurt(skeleton.damageSources().mobAttack(golem), 5), "cannot be hurt once up");
        });
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 200)
    public static void turnsOnWhoeverHurtsIt(GameTestHelper helper) {
        WitherBeast owner = spawnOwner(helper);
        IronGolem hisTarget = spawnGolem(helper, 17, 10);
        IronGolem attacker = spawnGolem(helper, 10, 17);
        owner.setTarget(hisTarget);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, rapier(), false, 10);
        helper.runAfterDelay(RISE_TICKS + 10, () -> {
            helper.assertTrue(skeleton.getTarget() == hisTarget, "target is " + skeleton.getTarget());
            skeleton.hurt(skeleton.damageSources().mobAttack(attacker), 1);
        });
        helper.runAfterDelay(RISE_TICKS + 20, () -> {
            helper.assertTrue(skeleton.getTarget() == attacker, "target after a hit is " + skeleton.getTarget());
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void skeletonDropsNothing(GameTestHelper helper) {
        WitherBeast owner = spawnOwner(helper);
        List<WitherBeastSkeleton> skeletons = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            skeletons.add(spawnSkeleton(helper, owner, rapier(), true, 10));
        }
        helper.assertFalse(skeletons.getFirst().shouldDropExperience(), "drops experience");
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "killer"));
        helper.runAfterDelay(RISE_TICKS + 5, () -> skeletons.forEach(skeleton -> skeleton.hurt(skeleton.damageSources().playerAttack(player), LETHAL)));
        helper.runAfterDelay(RISE_TICKS + 30, () -> {
            helper.assertTrue(skeletons.stream().allMatch(Entity::isRemoved), "a skeleton survived");
            helper.assertEntityNotPresent(EntityType.ITEM);
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena")
    public static void soulLooks(GameTestHelper helper) {
        WitherBeast owner = spawnOwner(helper);
        WitherBeastSkeleton soul = new WitherBeastSkeleton(owner, rapier(), true);
        helper.assertTrue(soul.isSoul(), "not a soul skeleton");
        helper.assertValueEqual(soul.getScale(), 1.3f, "soul skeleton's scale");
        assertDiamondTrim(helper, soul.getItemBySlot(EquipmentSlot.HEAD), Items.IRON_HELMET);
        assertDiamondTrim(helper, soul.getItemBySlot(EquipmentSlot.CHEST), Items.IRON_CHESTPLATE);

        WitherBeastSkeleton plain = new WitherBeastSkeleton(owner, rapier(), false);
        helper.assertFalse(plain.isSoul(), "a soul skeleton");
        helper.assertValueEqual(plain.getScale(), 1f, "plain skeleton's scale");
        plain.getArmorSlots().forEach(armor -> helper.assertTrue(armor.isEmpty(), "plain skeleton wears " + armor));
        helper.succeed();
    }

    private static void assertDiamondTrim(GameTestHelper helper, ItemStack armor, Item item) {
        helper.assertValueEqual(armor.getItem(), item, "armor");
        ArmorTrim trim = armor.get(DataComponents.TRIM);
        helper.assertTrue(trim != null && trim.material().is(TrimMaterials.DIAMOND), "trim of " + armor + " is " + trim);
    }

    @GameTest(template = "boss_arena")
    public static void spawnsClearOfWalls(GameTestHelper helper) {
        for (int i = 9; i <= 15; i++) {
            for (int y = 2; y <= 6; y++) {
                helper.setBlock(i, y, 9, Blocks.STONE);
                helper.setBlock(9, y, i, Blocks.STONE);
            }
        }
        WitherBeast owner = spawnOwner(helper);
        Vec3 center = helper.absoluteVec(new Vec3(10.05, 2, 10.05));
        AABB inCorner = new AABB(helper.absoluteVec(new Vec3(10, 2, 10)), helper.absoluteVec(new Vec3(15, 7, 15)));
        for (boolean soul : new boolean[]{false, true}) {
            WitherBeastSkeleton.spawn(helper.getLevel(), owner, center, 3, soul);
            List<WitherBeastSkeleton> skeletons = owner.owned(WitherBeastSkeleton.class);
            helper.assertValueEqual(skeletons.size(), 3, "skeletons");
            for (WitherBeastSkeleton skeleton : skeletons) {
                helper.assertTrue(helper.getLevel().noCollision(skeleton), "in a block at " + skeleton.position());
                helper.assertTrue(inCorner.contains(skeleton.position()), "behind a wall at " + skeleton.position());
                helper.assertValueEqual(skeleton.getY(), center.y, "height");
                helper.assertTrue(skeleton.position().distanceTo(center) <= 3, "too far away at " + skeleton.position());
                helper.assertValueEqual(skeleton.isSoul(), soul, "soul");
                helper.assertFalse(skeleton.getMainHandItem().isEmpty(), "no weapon");
            }
            helper.assertValueEqual(skeletons.stream().map(Entity::position).distinct().count(), 3L, "spots");
            skeletons.forEach(Entity::discard);
        }
        helper.succeed();
    }

    private static void buildLowCeiling(GameTestHelper helper) {
        for (int x = 5; x <= 15; x++) {
            for (int z = 5; z <= 15; z++) {
                helper.setBlock(x, 4, z, Blocks.STONE);
            }
        }
    }

    private static List<WitherBeastSkeleton> spawnThreeInTheMiddle(GameTestHelper helper, boolean soul) {
        WitherBeast owner = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 2, 2, 2);
        WitherBeastSkeleton.spawn(helper.getLevel(), owner, helper.absoluteVec(new Vec3(10.5, 2, 10.5)), 3, soul);
        return owner.owned(WitherBeastSkeleton.class);
    }

    @GameTest(template = "boss_arena")
    public static void spawnsBesideALowCeiling(GameTestHelper helper) {
        buildLowCeiling(helper);
        for (boolean soul : new boolean[]{false, true}) {
            List<WitherBeastSkeleton> skeletons = spawnThreeInTheMiddle(helper, soul);
            helper.assertValueEqual(skeletons.size(), 3, "skeletons");
            for (WitherBeastSkeleton skeleton : skeletons) {
                helper.assertTrue(helper.getLevel().noCollision(skeleton), "in a block at " + skeleton.position());
                double distance = skeleton.position().distanceTo(helper.absoluteVec(new Vec3(10.5, 2, 10.5)));
                helper.assertTrue(Math.abs(distance - 6) < 0.01, "nearest free spot is 6 blocks away, skeleton " + distance);
            }
            skeletons.forEach(Entity::discard);
        }
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void spawnsAroundACappedPile(GameTestHelper helper) {
        helper.setBlock(10, 3, 10, Blocks.STONE);
        for (boolean soul : new boolean[]{false, true}) {
            List<WitherBeastSkeleton> skeletons = spawnThreeInTheMiddle(helper, soul);
            helper.assertValueEqual(skeletons.size(), 3, "skeletons");
            for (WitherBeastSkeleton skeleton : skeletons) {
                helper.assertTrue(helper.getLevel().noCollision(skeleton), "in a block at " + skeleton.position());
            }
            skeletons.forEach(Entity::discard);
        }
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void spawnsNoneWithoutRoom(GameTestHelper helper) {
        buildLowCeiling(helper);
        for (int i = 6; i <= 14; i++) {
            for (int y = 2; y <= 3; y++) {
                helper.setBlock(i, y, 6, Blocks.STONE);
                helper.setBlock(i, y, 14, Blocks.STONE);
                helper.setBlock(6, y, i, Blocks.STONE);
                helper.setBlock(14, y, i, Blocks.STONE);
            }
        }
        for (boolean soul : new boolean[]{false, true}) {
            helper.assertValueEqual(spawnThreeInTheMiddle(helper, soul).size(), 0, "skeletons without room");
        }
        helper.succeed();
    }

    @GameTest(template = "boss_arena")
    public static void spawnsOnAStep(GameTestHelper helper) {
        for (int x = 5; x <= 15; x++) {
            for (int z = 5; z <= 15; z++) {
                if (x != 10 || z != 10) {
                    helper.setBlock(x, 2, z, Blocks.STONE);
                }
            }
        }
        double step = helper.absoluteVec(new Vec3(10.5, 3, 10.5)).y;
        long onStep = spawnThreeInTheMiddle(helper, false).stream().filter(skeleton -> skeleton.getY() == step).count();
        helper.assertTrue(onStep >= 2, onStep + " of 3 skeletons on the step");
        helper.succeed();
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void skeletonIsOnHisSide(GameTestHelper helper) {
        WitherBeast owner = spawnOwner(helper);
        WitherBeastBonePile pile = new WitherBeastBonePile(owner, 90, helper.absoluteVec(new Vec3(8, 2, 8)));
        helper.getLevel().addFreshEntity(pile);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, rapier(), false, 10);
        WitherBeastSkeleton other = spawnSkeleton(helper, owner, rapier(), false, 13);
        helper.runAfterDelay(RISE_TICKS + 5, () -> {
            for (LivingEntity friend : List.of(owner, pile, other)) {
                helper.assertFalse(skeleton.hurt(skeleton.damageSources().mobAttack(friend), 1), "hurt by " + friend);
                helper.assertFalse(friend.hurt(skeleton.damageSources().mobAttack(skeleton), 1), "hurts " + friend);
                helper.assertTrue(skeleton.isAlliedTo(friend) && friend.isAlliedTo(skeleton), "not allied to " + friend);
                helper.assertFalse(Allyship.canHurt(skeleton, friend) || Allyship.canHurt(friend, skeleton), "skills hurt " + friend);
            }
            WitherBeast stranger = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 17, 2, 17);
            helper.assertTrue(skeleton.hurt(stranger.damageSources().mobAttack(stranger), 1), "another beast cannot hurt it");

            owner.discard();
            for (LivingEntity friend : List.of(pile, other)) {
                helper.assertTrue(skeleton.isAlliedTo(friend) && friend.isAlliedTo(skeleton), "without him, not allied to " + friend);
                helper.assertFalse(skeleton.hurt(skeleton.damageSources().mobAttack(friend), 1), "without him, hurt by " + friend);
                helper.assertFalse(friend.hurt(skeleton.damageSources().mobAttack(skeleton), 1), "without him, hurts " + friend);
            }
            helper.succeed();
        });
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void skeletonsCrumbleWithHim(GameTestHelper helper) {
        WitherBeast owner = spawnOwner(helper);
        WitherBeastSkeleton up = spawnSkeleton(helper, owner, rapier(), false, 10);
        helper.runAfterDelay(RISE_TICKS + 5, () -> {
            WitherBeastSkeleton rising = spawnSkeleton(helper, owner, rapier(), false, 13);
            helper.runAfterDelay(5, owner::kill);
            helper.runAfterDelay(30, () -> {
                helper.assertTrue(up.isRemoved(), "a skeleton outlived him");
                helper.assertTrue(rising.isRemoved(), "a rising skeleton outlived him");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "boss_arena")
    public static void saveKeepsSkeleton(GameTestHelper helper) {
        WitherBeast owner = spawnOwner(helper);
        WitherBeastSkeleton soul = new WitherBeastSkeleton(owner, rapier(), true);
        WitherBeastSkeleton loaded = new WitherBeastSkeleton(EntityRegistry.WITHER_BEAST_SKELETON.get(), helper.getLevel());
        loaded.load(soul.saveWithoutId(new CompoundTag()));
        helper.assertTrue(loaded.getOwner() == owner, "owner after load is " + loaded.getOwner());
        helper.assertTrue(loaded.isSoul(), "not a soul skeleton after load");
        helper.assertValueEqual(loaded.getScale(), 1.3f, "scale after load");
        helper.assertValueEqual(loaded.getMainHandItem().getItem(), rapier(), "weapon after load");
        helper.succeed();
    }

    @GameTest(template = "boss_arena", timeoutTicks = 200)
    public static void warhammerGivesArmor(GameTestHelper helper) {
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, spawnOwner(helper), ItemRegistry.WITHERSTEEL_WEAPONSET.warhammer().asItem(), false, 10);
        helper.runAfterDelay(RISE_TICKS + 5, () -> {
            helper.assertValueEqual(skeleton.getAttributeValue(Attributes.ARMOR), 30.0, "armor");
            helper.assertValueEqual(skeleton.getMaxHealth(), 20f, "max health");
            helper.succeed();
        });
    }

    static <E extends Event> void listen(GameTestHelper helper, Class<E> type, Consumer<E> listener) {
        NeoForge.EVENT_BUS.addListener(type, listener);
        WitherBeastGameTests.onEnd(helper, () -> NeoForge.EVENT_BUS.unregister(listener));
    }

    private static boolean hasDrawn(WitherBeastSkeleton skeleton) {
        return skeleton.isUsingItem() || CrossbowItem.isCharged(skeleton.getMainHandItem());
    }

    private static void onFirstDraw(GameTestHelper helper, WitherBeastSkeleton skeleton, Runnable action) {
        boolean[] drawn = new boolean[1];
        helper.onEachTick(() -> {
            if (!drawn[0] && hasDrawn(skeleton)) {
                drawn[0] = true;
                action.run();
            }
        });
    }

    private static List<Integer> recordShots(GameTestHelper helper, WitherBeastSkeleton skeleton) {
        List<Integer> shots = new ArrayList<>();
        listen(helper, EntityJoinLevelEvent.class, event -> {
            if (event.getEntity() instanceof AbilityArrow arrow && arrow.getOwner() == skeleton) {
                shots.add(skeleton.tickCount);
            }
        });
        return shots;
    }

    private static List<Float> recordArrowDamage(GameTestHelper helper, WitherBeastSkeleton skeleton, LivingEntity target) {
        List<Float> damages = new ArrayList<>();
        listen(helper, LivingDamageEvent.Post.class, event -> {
            if (event.getEntity() == target && event.getSource().getDirectEntity() instanceof AbilityArrow arrow && arrow.getOwner() == skeleton) {
                damages.add(event.getNewDamage());
            }
        });
        return damages;
    }

    private static void holdInPlace(WitherBeastSkeleton skeleton) {
        skeleton.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
    }

    // a stray arrow would fly on into another test
    private static void buildBackstop(GameTestHelper helper) {
        buildWall(helper, 20);
    }

    private static void buildWall(GameTestHelper helper, int x) {
        for (int z = 0; z <= 20; z++) {
            for (int y = 2; y <= 9; y++) {
                helper.setBlock(x, y, z, Blocks.STONE);
            }
        }
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 400)
    public static void skeletonShootsShortbow(GameTestHelper helper) {
        assertShoots(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.shortbow().asItem(), 40);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 400)
    public static void skeletonShootsRecurveBow(GameTestHelper helper) {
        assertShoots(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.recurve().asItem(), 50);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 400)
    public static void skeletonShootsLongbow(GameTestHelper helper) {
        assertShoots(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.longbow().asItem(), 60);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 400)
    public static void skeletonShootsCrossbow(GameTestHelper helper) {
        assertShoots(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.crossbow().asItem(), 60);
    }

    private static void assertShoots(GameTestHelper helper, Item weapon, int interval) {
        buildBackstop(helper);
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnGolem(helper, 17, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, weapon, false, 5);
        int[] drawStart = new int[1];
        onFirstDraw(helper, skeleton, () -> drawStart[0] = skeleton.tickCount);
        List<Integer> shots = recordShots(helper, skeleton);
        List<Float> damages = recordArrowDamage(helper, skeleton, golem);
        helper.succeedWhen(() -> {
            helper.assertTrue(damages.size() >= 3, "three hits");
            helper.assertValueEqual(shots.get(0) - drawStart[0], DRAW_TICKS, "ticks from draw to shot");
            for (int i = 1; i < 3; i++) {
                helper.assertValueEqual(shots.get(i) - shots.get(i - 1), interval, "ticks between shots");
            }
            // an arrow that is not critical loses a little on its way
            double arrowDamage = skeleton.getAttributeValue(BowAttributes.ARROW_DAMAGE);
            for (float damage : damages) {
                helper.assertTrue(damage <= arrowDamage && damage > arrowDamage * 0.95, "arrow damage " + damage + " of " + arrowDamage);
            }
            helper.assertTrue(golem.isOnFire(), "golem does not burn");
            helper.assertFalse(golem.hasEffect(MobEffects.WITHER), "golem is withered");
        });
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 200)
    public static void bowHitsPointBlank(GameTestHelper helper) {
        assertHitsPointBlank(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.shortbow().asItem());
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 200)
    public static void crossbowHitsPointBlank(GameTestHelper helper) {
        assertHitsPointBlank(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.crossbow().asItem());
    }

    private static void assertHitsPointBlank(GameTestHelper helper, Item weapon) {
        buildBackstop(helper);
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnGolem(helper, 16, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, weapon, false, 15, 10.5);
        holdInPlace(skeleton);
        List<Integer> shots = recordShots(helper, skeleton);
        List<Float> damages = recordArrowDamage(helper, skeleton, golem);
        helper.runAfterDelay(RISE_TICKS + 40, () -> {
            helper.assertValueEqual(shots.size(), 1, "shots");
            helper.assertValueEqual(damages.size(), 1, "hits from " + skeleton.distanceTo(golem));
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void backsAwayWhenClose(GameTestHelper helper) {
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnGolem(helper, 17, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, ItemRegistry.WITHERSTEEL_WEAPONSET.shortbow().asItem(), false, 15);
        helper.onEachTick(() -> helper.assertFalse(skeleton.swinging, "swings the bow"));
        helper.runAfterDelay(RISE_TICKS + 60, () -> helper.assertTrue(skeleton.distanceTo(golem) > 4, "still " + skeleton.distanceTo(golem) + " blocks away"));
        helper.runAfterDelay(RISE_TICKS + 160, () -> assertKeepsDistance(helper, skeleton, golem));
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void closesInFromAfar(GameTestHelper helper) {
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnGolem(helper, 19, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, ItemRegistry.WITHERSTEEL_WEAPONSET.crossbow().asItem(), false, 1);
        helper.runAfterDelay(RISE_TICKS + 100, () -> assertKeepsDistance(helper, skeleton, golem));
    }

    private static void assertKeepsDistance(GameTestHelper helper, WitherBeastSkeleton skeleton, LivingEntity target) {
        float distance = skeleton.distanceTo(target);
        helper.assertTrue(distance > 7.5 && distance < 15.5, "keeps " + distance + " blocks away");
        helper.succeed();
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 200)
    public static void bowDrawBreaksOffOutOfSight(GameTestHelper helper) {
        IronGolem golem = spawnGolem(helper, 17, 10);
        assertDrawBreaksOff(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.shortbow().asItem(), golem, () -> buildWall(helper, 11));
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 200)
    public static void crossbowDrawBreaksOffWithoutTarget(GameTestHelper helper) {
        IronGolem golem = spawnGolem(helper, 17, 10);
        assertDrawBreaksOff(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.crossbow().asItem(), golem, golem::discard);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void stunStopsDraw(GameTestHelper helper) {
        buildBackstop(helper);
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnGolem(helper, 17, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, ItemRegistry.WITHERSTEEL_WEAPONSET.shortbow().asItem(), false, 5);
        List<Integer> shots = recordShots(helper, skeleton);
        int[] drawStart = new int[1];
        onFirstDraw(helper, skeleton, () -> drawStart[0] = skeleton.tickCount);
        helper.onEachTick(() -> {
            int tick = skeleton.tickCount - drawStart[0];
            if (drawStart[0] == 0 || tick < 5) {
                return;
            }
            if (tick == 5) {
                skeleton.addEffect(new MobEffectInstance(MobEffectRegistry.STUNNED, 60));
            } else if (skeleton.hasEffect(MobEffectRegistry.STUNNED)) {
                helper.assertTrue(shots.isEmpty(), "shoots while stunned");
                helper.assertFalse(tick >= 8 && hasDrawn(skeleton), "draws while stunned");
            } else if (!shots.isEmpty()) {
                helper.succeed();
            }
        });
    }

    private static void assertDrawBreaksOff(GameTestHelper helper, Item weapon, IronGolem golem, Runnable breakOff) {
        WitherBeast owner = spawnOwner(helper);
        owner.setTarget(golem);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, weapon, false, 5);
        List<Integer> shots = recordShots(helper, skeleton);
        onFirstDraw(helper, skeleton, () -> {
            helper.runAfterDelay(5, breakOff);
            helper.runAfterDelay(10, () -> helper.assertFalse(hasDrawn(skeleton), "still draws"));
            helper.runAfterDelay(30, () -> {
                helper.assertTrue(shots.isEmpty(), "shoots");
                helper.succeed();
            });
        });
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void arrowsPassHisSide(GameTestHelper helper) {
        buildBackstop(helper);
        WitherBeast owner = helper.spawnWithNoFreeWill(EntityRegistry.WITHER_BEAST.get(), 9, 2, 10);
        IronGolem golem = spawnGolem(helper, 17, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton other = spawnSkeleton(helper, owner, rapier(), false, 13);
        other.setNoAi(true);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, ItemRegistry.WITHERSTEEL_WEAPONSET.longbow().asItem(), false, 5);
        holdInPlace(skeleton);
        List<Float> damages = recordArrowDamage(helper, skeleton, golem);
        helper.succeedWhen(() -> {
            helper.assertTrue(damages.size() >= 2, "two arrows reach the golem");
            for (LivingEntity friend : List.of(owner, other)) {
                helper.assertValueEqual(friend.getHealth(), friend.getMaxHealth(), "health of " + friend);
            }
        });
    }

    private record Cast(AbstractSkill skill, int level, int tick, float distance) {
    }

    private static List<Cast> recordCasts(GameTestHelper helper, WitherBeastSkeleton skeleton, LivingEntity target) {
        List<Cast> casts = new ArrayList<>();
        listen(helper, SkillCastEvent.PreCast.class, event -> {
            if (event.getCastContext().entityOwner() == skeleton) {
                casts.add(new Cast(event.getCastContext().skill().value(), event.getCastContext().getSkillLevel(), skeleton.tickCount, skeleton.distanceTo(target)));
            }
        });
        return casts;
    }

    private static IronGolem spawnSteadyGolem(GameTestHelper helper, int x, int z) {
        IronGolem golem = spawnGolem(helper, x, z);
        // a golem flung by Wind Burst takes the fight to the button that restarts the test run
        golem.getAttribute(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE).setBaseValue(1);
        helper.onEachTick(() -> golem.setHealth(golem.getMaxHealth()));
        return golem;
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 700)
    public static void soulWarhammerCastsStun(GameTestHelper helper) {
        assertCastsItsSkill(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.warhammer().asItem(), CQSpellRegistry.STUN_SPELL.get(), 2, 0, 3.9);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 700)
    public static void soulGreatswordCastsRupture(GameTestHelper helper) {
        assertCastsItsSkill(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.greatsword().asItem(), CQSpellRegistry.RUPTURE_SPELL.get(), 2, 0, 3.9);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 700)
    public static void soulGreataxeCastsSpin(GameTestHelper helper) {
        assertCastsItsSkill(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.greataxe().asItem(), CQSpellRegistry.SPIN_SPELL.get(), 2, 0, 3.9);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 700)
    public static void soulHalberdCastsExecute(GameTestHelper helper) {
        assertCastsItsSkill(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.halberd().asItem(), CQSpellRegistry.EXECUTE_SPELL.get(), 2, 0, 3.9);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 700)
    public static void soulMaceCastsWindBurst(GameTestHelper helper) {
        assertCastsItsSkill(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.mace().asItem(), CQSpellRegistry.WIND_BURST_SPELL.get(), 2, 0, 3.9);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 700)
    public static void soulRapierCastsRiposte(GameTestHelper helper) {
        assertCastsItsSkill(helper, rapier(), CQSpellRegistry.RIPOSTE_SPELL.get(), 2, 0, 3.9);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 700)
    public static void soulScytheCastsChainHook(GameTestHelper helper) {
        assertCastsItsSkill(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.scythe().asItem(), CQSpellRegistry.CHAIN_HOOK_SPELL.get(), 8, 3.9, 12);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 700)
    public static void soulSpearCastsSkewer(GameTestHelper helper) {
        assertCastsItsSkill(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.spear().asItem(), CQSpellRegistry.SKEWER_SPELL.get(), 5, 3.9, 12);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 700)
    public static void soulShortbowCastsRapidFire(GameTestHelper helper) {
        assertCastsItsSkill(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.shortbow().asItem(), CQSpellRegistry.RAPID_FIRE_SPELL.get(), 10, 6, 20);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 700)
    public static void soulLongbowCastsPiercingArrow(GameTestHelper helper) {
        assertCastsItsSkill(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.longbow().asItem(), CQSpellRegistry.PIERCING_ARROW_SPELL.get(), 10, 6, 20);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 700)
    public static void soulCrossbowCastsChainShot(GameTestHelper helper) {
        assertCastsItsSkill(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.crossbow().asItem(), CQSpellRegistry.CHAIN_SHOT_SPELL.get(), 10, 6, 20);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 700)
    public static void soulRecurveBowCastsBarrage(GameTestHelper helper) {
        assertCastsItsSkill(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.recurve().asItem(), CQSpellRegistry.BARRAGE_SPELL.get(), 4, 0, 6);
    }

    private static void assertCastsItsSkill(GameTestHelper helper, Item weapon, AbstractSkill skill, int distance, double minRange, double maxRange) {
        buildBackstop(helper);
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnSteadyGolem(helper, 16, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, weapon, true, 16 - distance);
        holdInPlace(skeleton);
        Vec3 skeletonSpot = skeleton.position();
        Vec3 golemSpot = golem.position();
        List<Cast> casts = recordCasts(helper, skeleton, golem);
        helper.onEachTick(() -> {
            // some skills throw the skeleton or pull the golem
            if (!casts.isEmpty() && skeleton.tickCount == casts.getLast().tick + 60) {
                skeleton.moveTo(skeletonSpot);
                golem.moveTo(golemSpot);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(casts.size() >= 2, casts.size() + " casts of two");
            for (Cast cast : casts) {
                helper.assertValueEqual(cast.skill, skill, "skill");
                helper.assertValueEqual(cast.level, 3, "skill level");
                helper.assertTrue(cast.distance >= minRange && cast.distance <= maxRange, "cast from " + cast.distance);
            }
            int firstWait = casts.get(0).tick - RISE_TICKS;
            helper.assertTrue(firstWait >= 40 && firstWait <= 150, "first cast " + firstWait + " ticks after the rise");
            int wait = casts.get(1).tick - casts.get(0).tick;
            helper.assertTrue(wait >= 160 && wait <= 320, "cast again after " + wait + " ticks");
        });
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void rapidFireLeavesThePath(GameTestHelper helper) {
        buildBackstop(helper);
        // the way round the fence leads far to one side of the golem
        for (int z = 0; z <= 18; z++) {
            helper.setBlock(2, 2, z, Blocks.OAK_FENCE);
        }
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnSteadyGolem(helper, 18, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, ItemRegistry.WITHERSTEEL_WEAPONSET.shortbow().asItem(), true, 0);
        List<Double> degreesOff = new ArrayList<>();
        listen(helper, EntityJoinLevelEvent.class, event -> {
            if (event.getEntity() instanceof AbilityArrow arrow && arrow.getOwner() == skeleton) {
                Vec3 flight = arrow.getDeltaMovement().multiply(1, 0, 1).normalize();
                Vec3 toGolem = golem.position().subtract(skeleton.position()).multiply(1, 0, 1).normalize();
                degreesOff.add(Math.toDegrees(Math.acos(Math.min(1, flight.dot(toGolem)))));
            }
        });
        List<Cast> casts = recordCasts(helper, skeleton, golem);
        helper.runAfterDelay(RISE_TICKS + 10, () -> SkillcastingData.get(skeleton).cooldowns().clear());
        helper.succeedWhen(() -> {
            helper.assertTrue(degreesOff.size() >= 15, degreesOff.size() + " arrows");
            helper.assertTrue(casts.getFirst().distance > 15, "cast from " + casts.getFirst().distance);
            helper.assertTrue(degreesOff.stream().allMatch(degrees -> degrees < 5), "arrows fly off the golem by " + degreesOff);
        });
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 400)
    public static void waitsForFirstSkillAfterLoadInMidRise(GameTestHelper helper) {
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnSteadyGolem(helper, 12, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton saved = spawnSkeleton(helper, owner, rapier(), true, 10);
        helper.runAfterDelay(RISE_TICKS / 2, () -> {
            CompoundTag tag = saved.saveWithoutId(new CompoundTag());
            saved.discard();
            WitherBeastSkeleton loaded = new WitherBeastSkeleton(EntityRegistry.WITHER_BEAST_SKELETON.get(), helper.getLevel());
            loaded.load(tag);
            helper.getLevel().addFreshEntity(loaded);
            List<Cast> casts = recordCasts(helper, loaded, golem);
            helper.succeedWhen(() -> {
                helper.assertFalse(casts.isEmpty(), "casts");
                helper.assertTrue(casts.getFirst().tick >= 40, "first cast " + casts.getFirst().tick + " ticks after the load");
            });
        });
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void stunHoldsMeleeSkill(GameTestHelper helper) {
        assertStunHoldsSkill(helper, rapier(), 2);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void stunHoldsRangedSkill(GameTestHelper helper) {
        assertStunHoldsSkill(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.shortbow().asItem(), 10);
    }

    private static void assertStunHoldsSkill(GameTestHelper helper, Item weapon, int distance) {
        buildBackstop(helper);
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnSteadyGolem(helper, 16, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, weapon, true, 16 - distance);
        holdInPlace(skeleton);
        List<Cast> casts = recordCasts(helper, skeleton, golem);
        helper.runAfterDelay(RISE_TICKS + 2, () -> {
            skeleton.addEffect(new MobEffectInstance(MobEffectRegistry.STUNNED, 60));
            SkillcastingData.get(skeleton).cooldowns().clear();
        });
        helper.runAfterDelay(RISE_TICKS + 60, () -> {
            helper.assertTrue(casts.isEmpty(), "casts while stunned");
            helper.succeedWhen(() -> helper.assertFalse(casts.isEmpty(), "no cast after the stun"));
        });
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 400)
    public static void holdsSkillsOutOfRange(GameTestHelper helper) {
        var set = ItemRegistry.WITHERSTEEL_WEAPONSET;
        assertNoCasts(helper, true, Map.of(set.warhammer().asItem(), 8, set.scythe().asItem(), 2, set.spear().asItem(), 3,
                set.shortbow().asItem(), 4, set.longbow().asItem(), 5, set.crossbow().asItem(), 4, set.recurve().asItem(), 8));
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 400)
    public static void plainNeverCasts(GameTestHelper helper) {
        var set = ItemRegistry.WITHERSTEEL_WEAPONSET;
        Map<Item, Integer> melee = Map.of(set.warhammer().asItem(), 2, set.greatsword().asItem(), 2, set.greataxe().asItem(), 2,
                set.halberd().asItem(), 2, set.mace().asItem(), 2, rapier(), 2);
        Map<Item, Integer> ranged = Map.of(set.scythe().asItem(), 6, set.spear().asItem(), 6, set.shortbow().asItem(), 8,
                set.longbow().asItem(), 8, set.crossbow().asItem(), 8, set.recurve().asItem(), 5);
        Map<Item, Integer> distances = new HashMap<>(melee);
        distances.putAll(ranged);
        assertNoCasts(helper, false, distances);
    }

    private static void assertNoCasts(GameTestHelper helper, boolean soul, Map<Item, Integer> distances) {
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnSteadyGolem(helper, 10, 10);
        golem.setNoAi(true);
        owner.setTarget(golem);
        List<WitherBeastSkeleton> skeletons = new ArrayList<>();
        distances.forEach((weapon, distance) -> {
            double angle = 2 * Math.PI * skeletons.size() / distances.size();
            WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, weapon, soul, 10.5 + distance * Math.cos(angle), 10.5 + distance * Math.sin(angle));
            Vec3 spot = skeleton.position();
            helper.onEachTick(() -> skeleton.setPos(spot));
            skeletons.add(skeleton);
        });
        List<String> casts = new ArrayList<>();
        listen(helper, SkillCastEvent.PreCast.class, event -> {
            if (event.getCastContext().entityOwner() instanceof WitherBeastSkeleton caster && skeletons.contains(caster)) {
                casts.add(caster.getMainHandItem() + " from " + caster.distanceTo(golem));
            }
        });
        helper.runAfterDelay(RISE_TICKS + 300, () -> {
            helper.assertTrue(casts.isEmpty(), "casts " + casts);
            skeletons.forEach(skeleton -> helper.assertTrue(skeleton.isAlive() && skeleton.getTarget() == golem, skeleton + " does not fight"));
            helper.succeed();
        });
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void skillWaitsForDraw(GameTestHelper helper) {
        buildBackstop(helper);
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnSteadyGolem(helper, 16, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, ItemRegistry.WITHERSTEEL_WEAPONSET.longbow().asItem(), true, 6);
        List<Integer> shots = recordShots(helper, skeleton);
        List<Cast> casts = recordCasts(helper, skeleton, golem);
        onFirstDraw(helper, skeleton, () -> SkillcastingData.get(skeleton).cooldowns().clear());
        helper.succeedWhen(() -> {
            helper.assertFalse(casts.isEmpty(), "casts");
            helper.assertFalse(shots.isEmpty(), "shoots first");
            helper.assertTrue(casts.getFirst().tick > shots.getFirst(), "cast " + (shots.getFirst() - casts.getFirst().tick) + " ticks before the shot");
        });
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void skillWaitsForSwing(GameTestHelper helper) {
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnSteadyGolem(helper, 12, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, ItemRegistry.WITHERSTEEL_WEAPONSET.warhammer().asItem(), true, 10);
        List<Cast> casts = recordCasts(helper, skeleton, golem);
        int[] swingStart = new int[1];
        helper.onEachTick(() -> {
            if (swingStart[0] == 0 && skeleton.swinging) {
                swingStart[0] = skeleton.tickCount;
                SkillcastingData.get(skeleton).cooldowns().clear();
            }
        });
        helper.succeedWhen(() -> {
            helper.assertFalse(casts.isEmpty(), "casts");
            int wait = casts.getFirst().tick - swingStart[0];
            helper.assertTrue(wait >= 34 && wait <= 40, "cast " + wait + " ticks into the swing");
        });
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void nothingStartsInTheAirAfterBarrage(GameTestHelper helper) {
        assertNothingStartsInTheAir(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.recurve().asItem(), 4);
    }

    @GameTest(batch = "wither_beast_skeleton", template = "boss_arena", timeoutTicks = 300)
    public static void nothingStartsInTheAirAfterWindBurst(GameTestHelper helper) {
        assertNothingStartsInTheAir(helper, ItemRegistry.WITHERSTEEL_WEAPONSET.mace().asItem(), 2);
    }

    private static void assertNothingStartsInTheAir(GameTestHelper helper, Item weapon, int distance) {
        buildBackstop(helper);
        WitherBeast owner = spawnOwner(helper);
        IronGolem golem = spawnSteadyGolem(helper, 16, 10);
        owner.setTarget(golem);
        WitherBeastSkeleton skeleton = spawnSkeleton(helper, owner, weapon, true, 16 - distance);
        holdInPlace(skeleton);
        boolean[] thrown = new boolean[1];
        boolean[] leftGround = new boolean[1];
        listen(helper, SkillCastEvent.Complete.class, event -> {
            if (event.getCastContext().entityOwner() == skeleton) {
                thrown[0] = true;
                // only Monster clears it after a swing
                skeleton.swinging = false;
            }
        });
        helper.onEachTick(() -> {
            if (!thrown[0]) {
                return;
            }
            if (!skeleton.onGround()) {
                leftGround[0] = true;
                helper.assertFalse(hasDrawn(skeleton) || skeleton.isCasting(), "draws or casts in the air");
                helper.assertFalse(skeleton.swinging, "swings in the air");
            } else if (leftGround[0]) {
                helper.succeed();
            }
        });
    }
}
