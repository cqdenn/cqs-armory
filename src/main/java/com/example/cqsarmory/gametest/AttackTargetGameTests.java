package com.example.cqsarmory.gametest;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.ability.CQChainLightning;
import com.example.cqsarmory.data.entity.ability.AbilityArrow;
import com.example.cqsarmory.data.entity.ability.AnvilProjectile;
import com.example.cqsarmory.data.entity.ability.BatProjectile;
import com.example.cqsarmory.data.entity.ability.FireworkProjectile;
import com.example.cqsarmory.data.entity.ability.FrostAspectEnchantEntity;
import com.example.cqsarmory.data.entity.ability.LightningArrow;
import com.example.cqsarmory.data.entity.ability.LightningRodEntity;
import com.example.cqsarmory.data.entity.ability.ScytheProjectile;
import com.example.cqsarmory.data.entity.ability.ThrownItemProjectile;
import com.example.cqsarmory.registry.CQSpellRegistry;
import com.example.cqsarmory.utils.CQtils;
import com.mojang.authlib.GameProfile;
import io.redspace.ironsspellbooks.entity.spells.ice_tomb.IceTombEntity;
import io.redspace.skillcasting.cast.CastContext;
import io.redspace.skillcasting.cast.CasterRef;
import io.redspace.skillcasting.skill.AbstractSkill;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Function;

@GameTestHolder(CqsArmory.MODID)
@PrefixGameTestTemplate(false)
public class AttackTargetGameTests {
    private static final Vec3 AHEAD = new Vec3(0, 0, 1.5);

    private static FakePlayer spawnAttacker(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "attacker"));
        player.moveTo(helper.absoluteVec(new Vec3(3, 20, 3)));
        return player;
    }

    private static <T extends Entity> T spawn(FakePlayer player, T entity) {
        entity.moveTo(player.position().add(AHEAD));
        entity.setNoGravity(true);
        player.level().addFreshEntity(entity);
        return entity;
    }

    private static EnderDragon spawnDragon(FakePlayer player) {
        EnderDragon dragon = EntityType.ENDER_DRAGON.create(player.level());
        dragon.setNoAi(true);
        spawn(player, dragon);
        for (var part : dragon.getParts()) {
            part.setPos(player.position().add(AHEAD));
        }
        return dragon;
    }

    private static FrostAspectEnchantEntity spawnOwnClone(FakePlayer player) {
        Husk husk = EntityType.HUSK.create(player.level());
        husk.moveTo(player.position().add(AHEAD));
        FrostAspectEnchantEntity clone = spawn(player, new FrostAspectEnchantEntity(player.level(), husk, ItemStack.EMPTY));
        clone.setOwner(player);
        clone.invulnerableTime = 0;
        return clone;
    }

    private static void cast(FakePlayer player, Holder<AbstractSkill> skill) {
        skill.value().onCast(player.serverLevel(), new CastContext(skill, CasterRef.entity(player), player.level()));
    }

    private static void shoot(FakePlayer player, AbilityArrow arrow, int pierce) {
        arrow.setOwner(player);
        arrow.setBaseDamage(20);
        arrow.setWeaponItem(new ItemStack(Items.BOW));
        arrow.setNoGravity(true);
        arrow.setPos(player.getEyePosition().subtract(0, 0.8, 0));
        arrow.setDeltaMovement(0, 0, 1);
        player.level().addFreshEntity(arrow);
        arrow.setPierceLevel((byte) pierce);
        for (int i = 0; i < 8 && !arrow.isRemoved(); i++) {
            arrow.tick();
        }
        arrow.discard();
    }

    private static int countHits(Entity watched, Runnable attack) {
        AtomicInteger hits = new AtomicInteger();
        Consumer<LivingIncomingDamageEvent> listener = event -> {
            if (event.getEntity() == watched) {
                hits.incrementAndGet();
            }
        };
        NeoForge.EVENT_BUS.addListener(LivingIncomingDamageEvent.class, listener);
        attack.run();
        NeoForge.EVENT_BUS.unregister(listener);
        return hits.get();
    }

    private static void assertOneHitOnDragon(GameTestHelper helper, String attack, Consumer<FakePlayer> run) {
        FakePlayer player = spawnAttacker(helper);
        EnderDragon dragon = spawnDragon(player);
        int hits = countHits(dragon, () -> run.accept(player));
        dragon.discard();
        helper.assertValueEqual(hits, 1, attack + " hits on the dragon");
    }

    private static void assertArrowHitsDragonOnce(GameTestHelper helper, Function<FakePlayer, AbilityArrow> arrow) {
        assertOneHitOnDragon(helper, arrow.apply(spawnAttacker(helper)).getClass().getSimpleName(), player -> shoot(player, arrow.apply(player), 5));
        helper.succeed();
    }

    private static void assertSpellHitsDragonOnce(GameTestHelper helper, Holder<AbstractSkill> spell) {
        assertOneHitOnDragon(helper, spell.getRegisteredName(), player -> cast(player, spell));
        helper.succeed();
    }

    @GameTest(batch = "attack_targets_1", template = "boss_arena")
    public static void piercingArrowHitsDragonOnce(GameTestHelper helper) {
        assertArrowHitsDragonOnce(helper, player -> new AbilityArrow(player.level()));
    }

    @GameTest(batch = "attack_targets_2", template = "boss_arena")
    public static void thrownSwordHitsDragonOnce(GameTestHelper helper) {
        assertArrowHitsDragonOnce(helper, player -> new ThrownItemProjectile(player.level(), new ItemStack(Items.IRON_SWORD), 0, 1));
    }

    @GameTest(batch = "attack_targets_3", template = "boss_arena")
    public static void anvilHitsDragonOnce(GameTestHelper helper) {
        assertArrowHitsDragonOnce(helper, player -> new AnvilProjectile(player.level()));
    }

    @GameTest(batch = "attack_targets_4", template = "boss_arena")
    public static void batHitsDragonOnce(GameTestHelper helper) {
        assertArrowHitsDragonOnce(helper, player -> new BatProjectile(player.level(), player, 2));
    }

    @GameTest(batch = "attack_targets_5", template = "boss_arena")
    public static void chainHookHitsDragonOnce(GameTestHelper helper) {
        assertArrowHitsDragonOnce(helper, player -> new ScytheProjectile(player.level(), new ItemStack(Items.IRON_SWORD), 0, 1, 20));
    }

    @GameTest(batch = "attack_targets_6", template = "boss_arena")
    public static void spinHitsDragonOnce(GameTestHelper helper) {
        assertSpellHitsDragonOnce(helper, CQSpellRegistry.SPIN_SPELL);
    }

    @GameTest(batch = "attack_targets_7", template = "boss_arena")
    public static void stunHitsDragonOnce(GameTestHelper helper) {
        assertSpellHitsDragonOnce(helper, CQSpellRegistry.STUN_SPELL);
    }

    @GameTest(batch = "attack_targets_8", template = "boss_arena")
    public static void executeHitsDragonOnce(GameTestHelper helper) {
        assertSpellHitsDragonOnce(helper, CQSpellRegistry.EXECUTE_SPELL);
    }

    @GameTest(batch = "attack_targets_9", template = "boss_arena")
    public static void shatteringCloneHitsDragonOnce(GameTestHelper helper) {
        assertOneHitOnDragon(helper, "ice clone", player -> {
            FrostAspectEnchantEntity clone = spawnOwnClone(player);
            clone.setShatterDamage(4);
            clone.hurt(player.damageSources().playerAttack(player), 1);
        });
        helper.succeed();
    }

    @GameTest(batch = "attack_targets_10", template = "boss_arena")
    public static void lightningStrikeHitsDragonOnce(GameTestHelper helper) {
        assertOneHitOnDragon(helper, "lightning strike", player -> {
            BlockPos ground = BlockPos.containing(player.position().add(AHEAD)).below();
            player.level().setBlockAndUpdate(ground, Blocks.STONE.defaultBlockState());
            LightningArrow arrow = new LightningArrow(player.level());
            arrow.setOwner(player);
            arrow.setBaseDamage(4);
            arrow.moveTo(ground.getCenter());
            for (int i = 0; i < 20; i++) {
                arrow.tick();
            }
            player.level().removeBlock(ground, false);
        });
        helper.succeed();
    }

    @GameTest(batch = "attack_targets_11", template = "boss_arena")
    public static void fireworkHitsDragonOnce(GameTestHelper helper) {
        assertOneHitOnDragon(helper, "firework", player -> shoot(player, new FireworkProjectile(player.level(), new ItemStack(Items.FIREWORK_ROCKET), player, player.getX(), player.getY(), player.getZ(), true, 2), 0));
        helper.succeed();
    }

    @GameTest(batch = "attack_targets_12", template = "boss_arena")
    public static void arrowShattersOwnIceClone(GameTestHelper helper) {
        FakePlayer player = spawnAttacker(helper);
        FrostAspectEnchantEntity clone = spawnOwnClone(player);
        shoot(player, new AbilityArrow(player.level()), 0);
        helper.assertTrue(clone.isRemoved(), "the arrow passed through its owner's ice clone");
        helper.succeed();
    }

    @GameTest(batch = "attack_targets_13", template = "boss_arena")
    public static void spinShattersOwnIceClone(GameTestHelper helper) {
        FakePlayer player = spawnAttacker(helper);
        FrostAspectEnchantEntity clone = spawnOwnClone(player);
        cast(player, CQSpellRegistry.SPIN_SPELL);
        helper.assertTrue(clone.isRemoved(), "spin missed its owner's ice clone");
        helper.succeed();
    }

    @GameTest(batch = "attack_targets_14", template = "boss_arena")
    public static void attacksHitBoats(GameTestHelper helper) {
        for (Holder<AbstractSkill> spell : List.<Holder<AbstractSkill>>of(CQSpellRegistry.SPIN_SPELL, CQSpellRegistry.STUN_SPELL, CQSpellRegistry.EXECUTE_SPELL)) {
            FakePlayer player = spawnAttacker(helper);
            Boat boat = spawn(player, EntityType.BOAT.create(player.level()));
            cast(player, spell);
            boolean hit = boat.isRemoved() || boat.getDamage() > 0;
            boat.discard();
            helper.assertTrue(hit, spell.getRegisteredName() + " missed the boat");
        }
        helper.succeed();
    }

    @GameTest(batch = "attack_targets_15", template = "boss_arena")
    public static void attacksSpareOwnPet(GameTestHelper helper) {
        FakePlayer player = spawnAttacker(helper);
        Wolf wolf = spawn(player, EntityType.WOLF.create(player.level()));
        wolf.setNoAi(true);
        wolf.setTame(true, true);
        wolf.setOwnerUUID(player.getUUID());
        helper.getLevel().addFreshEntity(player);
        int hits = countHits(wolf, () -> {
            shoot(player, new AbilityArrow(player.level()), 0);
            cast(player, CQSpellRegistry.SPIN_SPELL);
        });
        wolf.discard();
        player.discard();
        helper.assertValueEqual(hits, 0, "hits on the attacker's pet");
        helper.succeed();
    }

    @GameTest(batch = "attack_targets_16", template = "boss_arena")
    public static void arrowBreaksOwnTombAroundEnemyOnly(GameTestHelper helper) {
        FakePlayer player = spawnAttacker(helper);
        Husk husk = spawn(player, EntityType.HUSK.create(player.level()));
        IceTombEntity enemyTomb = entomb(player, husk);
        shoot(player, new AbilityArrow(player.level()), 0);
        boolean enemyTombBroken = enemyTomb.isRemoved();
        enemyTomb.discard();
        husk.discard();

        FakePlayer healer = spawnAttacker(helper);
        IceTombEntity healingTomb = spawn(healer, new IceTombEntity(healer.level(), healer));
        healer.startRiding(healingTomb, true);
        cast(healer, CQSpellRegistry.SPIN_SPELL);
        boolean healingTombBroken = healingTomb.isRemoved();
        healer.stopRiding();
        healingTomb.discard();
        helper.assertTrue(enemyTombBroken, "the arrow missed the tomb around an enemy");
        helper.assertFalse(healingTombBroken, "spin broke the tomb around its caster");
        helper.succeed();
    }

    private static IceTombEntity entomb(FakePlayer player, Entity victim) {
        IceTombEntity tomb = spawn(player, new IceTombEntity(player.level(), player));
        tomb.setEvil();
        victim.startRiding(tomb, true);
        return tomb;
    }

    @GameTest(batch = "attack_targets_18", template = "boss_arena")
    public static void areaAttackHitsTombOnly(GameTestHelper helper) {
        FakePlayer player = spawnAttacker(helper);
        Husk husk = spawn(player, EntityType.HUSK.create(player.level()));
        IceTombEntity tomb = entomb(player, husk);
        List<Entity> targets = CQtils.getAttackTargets(player.level(), player, player.getBoundingBox().inflate(3));
        tomb.discard();
        husk.discard();
        helper.assertValueEqual(targets, List.of(tomb), "targets around the entombed enemy");
        helper.succeed();
    }

    @GameTest(batch = "attack_targets_17", template = "boss_arena")
    public static void lightningRodSparesOtherRods(GameTestHelper helper) {
        FakePlayer player = spawnAttacker(helper);
        Husk husk = spawn(player, EntityType.HUSK.create(player.level()));
        LightningRodEntity struck = spawnRod(player);
        LightningRodEntity other = spawnRod(player);
        LightningArrow arrow = new LightningArrow(player.level());
        arrow.setOwner(player);
        struck.hurt(player.damageSources().arrow(arrow, player), 4);
        var zaps = helper.getLevel().getEntitiesOfClass(CQChainLightning.class, struck.getBoundingBox().inflate(16));
        zaps.forEach(Entity::discard);
        struck.discard();
        other.discard();
        husk.discard();
        helper.assertValueEqual(zaps.size(), 1, "zaps from the struck rod");
        helper.succeed();
    }

    private static LightningRodEntity spawnRod(FakePlayer player) {
        return spawn(player, new LightningRodEntity(player.level(), player, 200, 5));
    }
}
