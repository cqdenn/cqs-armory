package com.example.cqsarmory.data.entity.goals;

import com.example.cqsarmory.data.entity.living.WitherBeast;
import com.example.cqsarmory.data.entity.living.WitherBeast.Stage;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.entity.mobs.goals.WizardAttackGoal;
import io.redspace.skillcasting.data.AbstractSkill;
import io.redspace.skillcasting.data.CastContext;
import io.redspace.skillcasting.registry.SkillRegistry;
import io.redspace.skillcasting.registry.SkillcastingComponentTypes;
import io.redspace.skillcasting.util.SkillcastingUtils;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class WitherBeastCasterGoal extends WizardAttackGoal<WitherBeast> {
    private enum Pattern {
        SLASH(SpellRegistry.BLOOD_SLASH_SPELL, SpellRegistry.BLOOD_SLASH_SPELL, SpellRegistry.BLOOD_SLASH_SPELL),
        NEEDLES(SpellRegistry.BLOOD_NEEDLES_SPELL, SpellRegistry.BLOOD_NEEDLES_SPELL),
        SKULLS(SpellRegistry.WITHER_SKULL_SPELL, SpellRegistry.WITHER_SKULL_SPELL, SpellRegistry.WITHER_SKULL_SPELL);

        private final List<Supplier<? extends AbstractSkill>> spells;

        @SafeVarargs
        Pattern(Supplier<? extends AbstractSkill>... spells) {
            this.spells = List.of(spells);
        }
    }

    private static final int SPELL_LEVEL = 1;
    private static final int WINDUP_TICKS = 3;
    private static final int CAST_INTERVAL_TICKS = 15;
    private static final int MIN_PAUSE_TICKS = 50;
    private static final int MAX_PAUSE_TICKS = 70;
    private static final double SKULLS_MIN_RANGE = 6;

    private static final double STEP_TRIGGER_RANGE = 5;
    private static final double STEP_MIN_DISTANCE = 8;
    private static final double STEP_MAX_DISTANCE = 12;
    private static final int STEP_COOLDOWN_TICKS = 120;
    private static final int STEP_INVISIBLE_TICKS = 20;

    private static final double MIN_DISTANCE = 7;
    private static final double MAX_DISTANCE = 14;
    private static final double MIN_HEIGHT = 1;
    private static final double MAX_HEIGHT = 5;
    private static final double PAUSE_FLIGHT_DISTANCE = 8;
    private static final float DART_ARC = 75 * Mth.DEG_TO_RAD;
    private static final double DART_SPEED = 0.7;
    private static final int MIN_HOVER_TICKS = 10;
    private static final int MAX_HOVER_TICKS = 30;
    private static final double BOB_HEIGHT = 0.15;
    private static final float BOB_SPEED = 0.25f;
    private static final int SPOT_TRIES = 40;
    private static final double FLIGHT_CHECK_STEP = 0.3;
    private static final double MAX_CLOSING_IN = 1;
    // vanilla counts the detours of its search against the range, so 48 finds no way around a 14 block wall
    private static final float PATH_RANGE = 200;
    private static final float PATH_SEARCH_MULTIPLIER = 4;

    private final FlyingPathNavigation pathfinder;
    private final Queue<Supplier<? extends AbstractSkill>> casts = new ArrayDeque<>();
    @Nullable
    private Pattern pattern;
    @Nullable
    private Supplier<? extends AbstractSkill> windingUp;
    private int strikeTick;
    private int nextCastTick;
    private double closestDistance;
    private int nextStepTick;
    @Nullable
    private Player intruder;
    private Vec3 spot;
    private int nextDartTick;

    public WitherBeastCasterGoal(WitherBeast beast) {
        super(beast, 1, MIN_PAUSE_TICKS, MAX_PAUSE_TICKS);
        pathfinder = new FlyingPathNavigation(beast, beast.level()) {
            @Override
            protected Path createPath(Set<BlockPos> targets, int regionOffset, boolean offsetUpward, int accuracy, float followRange) {
                return super.createPath(targets, regionOffset, offsetUpward, accuracy, PATH_RANGE);
            }
        };
        pathfinder.setMaxVisitedNodesMultiplier(PATH_SEARCH_MULTIPLIER);
    }

    @Override
    public boolean canUse() {
        return mob.canFight(Stage.CASTER) && super.canUse();
    }

    @Override
    public void start() {
        super.start();
        nextDartTick = mob.tickCount;
    }

    @Override
    public void tick() {
        // the goal selector asks canContinueToUse only every second tick
        if (canContinueToUse()) {
            super.tick();
        } else {
            mob.setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    public void stop() {
        super.stop();
        casts.clear();
        closestDistance = 0;
        windingUp = null;
        mob.setDeltaMovement(Vec3.ZERO);
        mob.serverTriggerAnimation("");
    }

    @Override
    protected void handleAttackLogic(double distanceSquared) {
        if (windingUp != null) {
            if (mob.tickCount >= strikeTick) {
                strike();
            }
            return;
        }
        intruder = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), STEP_TRIGGER_RANGE, player -> mob.canAttack((Player) player));
        if (intruder != null && mob.tickCount >= nextStepTick) {
            windUp(SpellRegistry.BLOOD_STEP_SPELL);
        } else if (hasLineOfSight && mob.tickCount >= nextCastTick - WINDUP_TICKS) {
            if (casts.isEmpty()) {
                choosePattern();
            }
            windUp(casts.peek());
        }
    }

    private void choosePattern() {
        List<Pattern> patterns = Arrays.stream(Pattern.values())
                .filter(next -> next != pattern && (next != Pattern.SKULLS || mob.distanceTo(target) > SKULLS_MIN_RANGE))
                .toList();
        pattern = Util.getRandom(patterns, mob.getRandom());
        mob.playSound(SoundEvents.WITCH_AMBIENT, 1, 2);
        casts.addAll(pattern.spells);
        if (pattern == Pattern.SLASH && mob.getRandom().nextBoolean()) {
            casts.remove();
        }
    }

    private void windUp(Supplier<? extends AbstractSkill> spell) {
        windingUp = spell;
        strikeTick = mob.tickCount + WINDUP_TICKS;
        mob.serverTriggerAnimation(spell == SpellRegistry.BLOOD_SLASH_SPELL ? "instant_slash" : "instant_projectile");
    }

    private void strike() {
        if (windingUp == SpellRegistry.BLOOD_STEP_SPELL) {
            stepAwayFrom(intruder);
        } else {
            cast(casts.remove(), null);
            if (casts.isEmpty()) {
                closestDistance = 0;
                nextCastTick = mob.tickCount + mob.getRandom().nextIntBetweenInclusive(MIN_PAUSE_TICKS, MAX_PAUSE_TICKS);
                nextDartTick = mob.tickCount;
            } else {
                closestDistance = mob.distanceTo(target) - MAX_CLOSING_IN;
                nextCastTick = mob.tickCount + CAST_INTERVAL_TICKS;
            }
        }
        windingUp = null;
    }

    private void cast(Supplier<? extends AbstractSkill> spell, @Nullable Consumer<CastContext> configure) {
        SkillcastingUtils.initiateMobCast(mob, SkillRegistry.holder(spell.get()), SPELL_LEVEL, configure);
    }

    private void stepAwayFrom(Player player) {
        nextStepTick = mob.tickCount + STEP_COOLDOWN_TICKS;
        findSpot(player, STEP_MIN_DISTANCE, STEP_MAX_DISTANCE, Mth.PI, step -> true)
                .filter(step -> step.distanceTo(player.position()) > mob.distanceTo(player))
                .ifPresent(step -> {
                    cast(SpellRegistry.BLOOD_STEP_SPELL, context -> {
                        context.set(SkillcastingComponentTypes.TARGET_POSITION, step);
                        context.set(SkillcastingComponentTypes.EFFECT_DURATION_TICKS, STEP_INVISIBLE_TICKS);
                    });
                    spot = step;
                    nextDartTick = mob.tickCount + randomHoverTicks();
                });
    }

    @Override
    protected void doMovement(double distanceSquared) {
        mob.lookAt(target, 360, 360);
        hasLineOfSight = isInSight(mob.position(), target);
        if (mob.tickCount >= nextDartTick) {
            Optional<Vec3> farSpot = casts.isEmpty() ? findDartSpot(PAUSE_FLIGHT_DISTANCE) : Optional.empty();
            spot = farSpot.filter(far -> far.distanceTo(target.position()) >= MIN_DISTANCE)
                    .or(() -> findDartSpot(0))
                    .or(this::findSpotOnTheWay)
                    .orElse(mob.position());
            if (spot.distanceTo(mob.position()) > DART_SPEED) {
                mob.playSound(SoundEvents.BREEZE_DEFLECT, 1, casts.isEmpty() ? 0.5f : 1.5f);
            }
            nextDartTick = mob.tickCount + Mth.ceil(spot.distanceTo(mob.position()) / DART_SPEED) + randomHoverTicks();
        }
        Vec3 bob = new Vec3(0, BOB_HEIGHT * Mth.sin(mob.tickCount * BOB_SPEED), 0);
        Vec3 flight = spot.add(bob).subtract(mob.position());
        if (flight.length() > DART_SPEED) {
            flight = flight.normalize().scale(DART_SPEED);
        }
        double distance = mob.position().add(flight).distanceTo(target.position());
        // a shot from much nearer than the one before lands while its target is still immune
        if (hasLineOfSight && distance < closestDistance && distance < mob.distanceTo(target)) {
            spot = mob.position();
            flight = Vec3.ZERO;
        }
        mob.setDeltaMovement(flight);
    }

    private Optional<Vec3> findDartSpot(double minFlight) {
        return findSpot(target, MIN_DISTANCE, MAX_DISTANCE, DART_ARC, spot -> spot.distanceTo(mob.position()) >= minFlight && canFlyTo(spot));
    }

    private int randomHoverTicks() {
        return mob.getRandom().nextIntBetweenInclusive(MIN_HOVER_TICKS, MAX_HOVER_TICKS);
    }

    // at random around center, else the farthest from it that he can go to and see it from
    private Optional<Vec3> findSpot(LivingEntity center, double minDistance, double maxDistance, float arc, Predicate<Vec3> isReachable) {
        Vec3 eyes = center.getEyePosition();
        double ceiling = WitherBeast.clipBlocks(mob.level(), eyes, eyes.add(0, MAX_HEIGHT, 0)).getLocation().y;
        double highest = ceiling - mob.getBbHeight();
        Vec3 farthest = null;
        double farthestDistance = 0;
        for (int i = 0; i < SPOT_TRIES; i++) {
            Vec3 spot = randomSpot(center, maxDistance, arc, highest);
            double distance = spot.distanceTo(center.position());
            boolean isWanted = distance >= minDistance && isJustAboveGround(spot);
            if (distance <= maxDistance && (isWanted || distance > farthestDistance) && hasRoom(spot) && isInSight(spot, center) && isReachable.test(spot)) {
                if (isWanted) {
                    return Optional.of(spot);
                }
                farthest = spot;
                farthestDistance = distance;
            }
        }
        return Optional.ofNullable(farthest);
    }

    private Vec3 randomSpot(LivingEntity center, double maxDistance, float arc, double highest) {
        RandomSource random = mob.getRandom();
        Vec3 fromCenter = mob.position().subtract(center.position());
        float angle = (float) -Mth.atan2(fromCenter.z, fromCenter.x) + Mth.randomBetween(random, -arc, arc);
        Vec3 beside = center.position().add(new Vec3(random.nextDouble() * maxDistance, 0, 0).yRot(angle));
        double ground = findGround(new Vec3(beside.x, highest, beside.z), center.getY() - MAX_HEIGHT).getLocation().y;
        return new Vec3(beside.x, Math.min(ground + Mth.nextDouble(random, MIN_HEIGHT, MAX_HEIGHT), highest), beside.z);
    }

    private BlockHitResult findGround(Vec3 from, double lowest) {
        return mob.level().clip(new ClipContext(from, new Vec3(from.x, lowest, from.z), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, mob));
    }

    private boolean isJustAboveGround(Vec3 spot) {
        BlockHitResult ground = findGround(spot, spot.y - MAX_HEIGHT);
        return ground.getType() == HitResult.Type.BLOCK && spot.y - ground.getLocation().y >= MIN_HEIGHT;
    }

    private boolean hasRoom(Vec3 spot) {
        return mob.level().noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(spot));
    }

    // to its middle, not its eyes, because the spells fly there
    private boolean isInSight(Vec3 spot, LivingEntity entity) {
        Vec3 eyes = spot.add(0, mob.getEyeHeight(), 0);
        return WitherBeast.clipBlocks(mob.level(), eyes, entity.getBoundingBox().getCenter()).getType() == HitResult.Type.MISS;
    }

    private boolean canFlyTo(Vec3 spot) {
        Vec3 flight = spot.subtract(mob.position());
        int checks = Mth.ceil(flight.length() / FLIGHT_CHECK_STEP);
        for (int i = 1; i <= checks; i++) {
            if (!hasRoom(mob.position().add(flight.scale((double) i / checks)))) {
                return false;
            }
        }
        return true;
    }

    private Optional<Vec3> findSpotOnTheWay() {
        Path path = pathfinder.createPath(target, 1);
        if (path == null) {
            return Optional.empty();
        }
        for (int i = path.getNodeCount() - 1; i >= 0; i--) {
            Vec3 spot = path.getEntityPosAtNode(mob, i);
            if (canFlyTo(spot)) {
                return Optional.of(spot);
            }
        }
        return Optional.empty();
    }
}
