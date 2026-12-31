package com.example.cqsarmory.data.entity.goals;

import com.example.cqsarmory.data.entity.living.WitherBeast;
import com.example.cqsarmory.data.entity.living.WitherBeast.Stage;
import io.redspace.ironsspellbooks.api.util.CameraShakeData;
import io.redspace.ironsspellbooks.api.util.CameraShakeManager;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.entity.mobs.wizards.GenericAnimatedWarlockAttackGoal;
import io.redspace.skillcasting.animation.AttackAnimationData;
import io.redspace.skillcasting.relation.Allyship;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class WitherBeastMechAttackGoal extends GenericAnimatedWarlockAttackGoal<WitherBeast> {
    public enum Shape {
        SINGLE,
        CHOP,
        SWEEP,
        AROUND,
        AROUND_AXE,
        FULL_TURN
    }

    public enum Attack {
        OVERHEAD("attack_overhead", 46, 1, Map.of(26, Shape.CHOP)),
        SWIPE("attack_swipe", 32, 1, Map.of(16, Shape.SWEEP)),
        BACKHAND("attack_backhand", 32, 1, Map.of(16, Shape.SWEEP)),
        THREE_HIT_COMBO("attack_combo", 76, 1, Map.of(20, Shape.SWEEP, 40, Shape.SWEEP, 60, Shape.CHOP)),
        CLAW("attack_claw", 26, 0.6f, Map.of(13, Shape.SINGLE)),
        STOMP("attack_stomp", 40, 1, Map.of(22, Shape.AROUND)),
        KICK("attack_kick", 34, 1, Map.of(17, Shape.SINGLE)),
        LEAPING_STRIKE("attack_leap", 100, 1, Map.of(AXE_LANDS_TICK, Shape.AROUND_AXE)),
        SPIN("attack_spin", 182, 0.5f, IntStream.rangeClosed(1, 10).boxed().collect(Collectors.toMap(turn -> SPIN_START_TICK + turn * TICKS_PER_TURN, turn -> Shape.FULL_TURN)));

        public final AttackAnimationData animation;
        public final float damageShare;
        public final Map<Integer, Shape> hits;

        Attack(String animation, int length, float damageShare, Map<Integer, Shape> hits) {
            this.animation = new AttackAnimationData(length, "animation.wither_beast." + animation);
            this.damageShare = damageShare;
            this.hits = hits;
        }
    }

    public static final List<List<Attack>> COMBOS = List.of(
            List.of(Attack.SWIPE, Attack.BACKHAND, Attack.OVERHEAD),
            List.of(Attack.CLAW, Attack.CLAW, Attack.SWIPE),
            List.of(Attack.THREE_HIT_COMBO, Attack.STOMP),
            List.of(Attack.BACKHAND, Attack.CLAW, Attack.KICK),
            List.of(Attack.KICK, Attack.LEAPING_STRIKE),
            List.of(Attack.STOMP, Attack.CLAW, Attack.BACKHAND, Attack.OVERHEAD)
    );

    private static final Set<Attack> BY_HAND_OR_FOOT = Set.of(Attack.CLAW, Attack.STOMP, Attack.KICK);
    private static final Set<Attack> WITHOUT_WALKING = Set.of(Attack.STOMP, Attack.KICK, Attack.LEAPING_STRIKE);
    private static final double HAND_AND_FOOT_REACH = 4;

    private static final double LEAP_REACH = 16;
    private static final double LEAP_AXE_REACH = 20;
    private static final int LEAP_COOLDOWN_TICKS = 600;
    private static final int LEAP_TICK = 14;
    private static final int AXE_LANDS_TICK = 28;
    private static final int AXE_FREE_TICK = 88;
    private static final double AXE_LANDING_RADIUS = 3;
    // how far ahead of him the clips bring the axe's head down
    private static final double LEAP_AXE_DISTANCE = 3.75;
    private static final double CHOP_AXE_DISTANCE = 4.6;
    private static final double LEAP_RISE = 3;
    private static final double LEAP_MAX_CLIMB = 3;
    private static final int GROUND_SEARCH_HEIGHT = 4;

    private static final int SPIN_COOLDOWN_TICKS = 600;
    private static final double SPIN_SPEED_MODIFIER = 1.25;
    private static final int SPIN_START_TICK = 10;
    private static final int TICKS_PER_TURN = 10;
    private static final int DIZZY_TICK = 110;
    private static final int DIZZY_END_TICK = 170;

    // as many as the mace's
    private static final int SMASH_PARTICLES = 750;
    private static final int SHAKE_TICKS = 20;
    private static final float SHAKE_RADIUS = 12;
    private static final float SHAKE_MAGNITUDE = 3;
    private static final float LEAP_SHAKE_MAGNITUDE = 5;
    private static final double KICK_KNOCKBACK = 1.8;
    private static final double STOMP_LIFT = 0.4;
    private static final int LOCKED_TICKS_BEFORE_HIT = 6;
    private static final float DEGREES_PER_TICK = 90;
    private static final double SINGLE_ARC_COSINE = Math.cos(Math.toRadians(20));
    private static final double SWEEP_ARC_COSINE = Math.cos(Math.toRadians(60));
    private static final int STUCK_TICKS = 40;
    private static final double STUCK_DISTANCE = 1;
    private static final double SMASH_DISTANCE = 2;

    private final Queue<Attack> combo = new ArrayDeque<>();
    private List<Attack> lastCombo = List.of();
    private Attack attack;
    private int nextLeapTick;
    private int nextSpinTick = SPIN_COOLDOWN_TICKS;
    private Vec3 leapStart;
    private Vec3 leapEnd;
    private boolean seesTarget;
    private Vec3 stuckPosition;
    private int stuckTicks;
    private boolean smashing;

    public WitherBeastMechAttackGoal(WitherBeast beast) {
        super(beast, 1, 15, 25);
    }

    @Override
    public boolean canUse() {
        return mob.canFight(Stage.MECH) && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return mob.canFight(Stage.MECH) && super.canContinueToUse();
    }

    @Override
    public void start() {
        super.start();
        resetStuckTicks();
    }

    @Override
    public void tick() {
        // the goal selector asks canContinueToUse only every second tick
        if (mob.canFight(Stage.MECH)) {
            super.tick();
        }
    }

    @Override
    public void stop() {
        // the collapse plays on the same animation controller
        if (mob.getStage() == Stage.MECH) {
            stopMeleeAction();
        }
        super.stop();
        combo.clear();
        mob.setPose(Pose.STANDING);
    }

    @Override
    protected void doMovement(double distanceSquared) {
        if (isMeleeing()) {
            return;
        }
        if (isBesideTarget()) {
            mob.getNavigation().stop();
            mob.lookAt(target, DEGREES_PER_TICK, DEGREES_PER_TICK);
        } else if (mob.tickCount % 5 == 0) {
            mob.getNavigation().moveTo(target, speedModifier);
        }
    }

    @Override
    protected void handleAttackLogic(double distanceSquared) {
        seesTarget = hasLineOfSight(target);
        countStuckTicks();
        if (isMeleeing()) {
            tickAttack();
        } else if (isStuck()) {
            startSmash();
        } else if (!combo.isEmpty() && canStart(combo.peek())) {
            startAttack(combo.poll());
        } else {
            combo.clear();
            if (--meleeAttackDelay <= 0) {
                startCombo();
            }
        }
    }

    private void countStuckTicks() {
        if (isMeleeing() && !isWalkingAttack() || canReach(meleeRange()) || mob.position().distanceTo(stuckPosition) >= STUCK_DISTANCE) {
            resetStuckTicks();
        } else {
            stuckTicks++;
        }
    }

    private boolean isStuck() {
        return stuckTicks >= STUCK_TICKS;
    }

    private void resetStuckTicks() {
        stuckPosition = mob.position();
        stuckTicks = 0;
    }

    private void startSmash() {
        Attack smash = mob.getRandom().nextBoolean() ? Attack.OVERHEAD : Attack.CLAW;
        if (canStart(smash)) {
            combo.clear();
            resetStuckTicks();
            startAttack(smash);
            smashing = true;
        }
    }

    private void startCombo() {
        List<List<Attack>> combos = COMBOS.stream()
                .filter(attacks -> attacks != lastCombo && canStart(attacks.getFirst()))
                .toList();
        if (canStart(Attack.SPIN)) {
            combo.add(Attack.SPIN);
        } else if (!combos.isEmpty()) {
            lastCombo = combos.get(mob.getRandom().nextInt(combos.size()));
            combo.addAll(lastCombo);
        } else if (canStart(Attack.LEAPING_STRIKE)) {
            combo.add(Attack.LEAPING_STRIKE);
        } else {
            return;
        }
        meleeAttackDelay = mob.getRandom().nextIntBetweenInclusive(meleeAttackIntervalMin, meleeAttackIntervalMax);
        startAttack(combo.poll());
    }

    private boolean canStart(Attack attack) {
        return target.isAlive() && (isStuck() || canReach(reach(attack)))
                && mob.readyAbilities().isEmpty()
                && (attack != Attack.LEAPING_STRIKE || canLeap())
                && (attack != Attack.SPIN || mob.tickCount >= nextSpinTick);
    }

    private boolean canReach(double reach) {
        return seesTarget && mob.distanceTo(target) <= reach;
    }

    private double reach(Attack attack) {
        if (BY_HAND_OR_FOOT.contains(attack)) {
            return HAND_AND_FOOT_REACH;
        }
        return attack == Attack.LEAPING_STRIKE ? LEAP_REACH : meleeRange();
    }

    private boolean hasLineOfSight(LivingEntity entity) {
        return Utils.hasLineOfSight(mob.level(), mob, entity, true);
    }

    private void startAttack(Attack attack) {
        this.attack = attack;
        smashing = false;
        mob.getNavigation().stop();
        if (attack == Attack.LEAPING_STRIKE) {
            nextLeapTick = mob.tickCount + LEAP_COOLDOWN_TICKS;
            mob.setPose(Pose.LONG_JUMPING);
        } else if (attack == Attack.SPIN) {
            nextSpinTick = mob.tickCount + SPIN_COOLDOWN_TICKS;
        }
        nextAttack = attack.animation;
        doMeleeAction();
    }

    private void tickAttack() {
        meleeAnimTimer--;
        int tick = attackTick();
        if (isTurning(tick)) {
            mob.lookAt(target, DEGREES_PER_TICK, DEGREES_PER_TICK);
        }
        if (attack == Attack.LEAPING_STRIKE) {
            tickLeap(tick);
        } else if (isWalkingAttack() && !isBesideTarget()) {
            Vec3 ahead = mob.position().add(facing());
            mob.getMoveControl().setWantedPosition(ahead.x, ahead.y, ahead.z, attack == Attack.SPIN ? SPIN_SPEED_MODIFIER : speedModifier);
        }
        if (attack.hits.containsKey(tick)) {
            playSwingSound();
            if (smashing) {
                Vec3 toTarget = target.position().subtract(mob.position()).normalize();
                Utils.doMobBreakSuffocatingBlocks(mob, toTarget.scale(SMASH_DISTANCE));
            }
            hit(attack.hits.get(tick));
        }
    }

    private boolean isWalkingAttack() {
        if (attack == Attack.SPIN) {
            return attackTick() >= SPIN_START_TICK && attackTick() < DIZZY_TICK;
        }
        return !WITHOUT_WALKING.contains(attack);
    }

    private int attackTick() {
        return currentAttack.lengthInTicks - meleeAnimTimer;
    }

    public boolean isLeapingOrHeldByAxe() {
        return isMeleeing() && attack == Attack.LEAPING_STRIKE && attackTick() >= LEAP_TICK && attackTick() < AXE_FREE_TICK;
    }

    private boolean isTurning(int tick) {
        if (attack == Attack.LEAPING_STRIKE) {
            return tick <= LEAP_TICK || tick >= AXE_FREE_TICK;
        }
        if (attack == Attack.SPIN) {
            return tick < DIZZY_TICK || tick >= DIZZY_END_TICK;
        }
        return attack.hits.keySet().stream().noneMatch(hit -> tick >= hit - LOCKED_TICKS_BEFORE_HIT && tick <= hit);
    }

    private void tickLeap(int tick) {
        if (tick == LEAP_TICK) {
            Vec3 aim = placeOfTargetAtStrike();
            // nearer than the axe can land, it may even be behind him
            boolean isTooNear = aim.subtract(mob.position()).horizontalDistance() < LEAP_AXE_DISTANCE;
            if (isTooNear || findLanding(aim).isEmpty()) {
                aim = middleOfTarget();
            }
            leapStart = mob.position();
            leapEnd = findLanding(aim).orElse(leapStart);
            mob.lookAt(EntityAnchorArgument.Anchor.EYES, aim);
            mob.playSound(SoundEvents.WITHER_SKELETON_DEATH, 1, 0.7f);
        }
        if (tick == AXE_LANDS_TICK) {
            mob.setPose(Pose.STANDING);
        }
        if (tick >= LEAP_TICK && tick < AXE_LANDS_TICK) {
            Vec3 next = leapSpot(tick + 1);
            Vec3 step = next.subtract(leapSpot(tick));
            // across, he does not make up for what a wall has held back
            mob.setDeltaMovement(step.x, next.y - mob.getY(), step.z);
        } else if (tick >= AXE_LANDS_TICK && tick < AXE_FREE_TICK) {
            mob.setDeltaMovement(0, Math.min(mob.getDeltaMovement().y, 0), 0);
        }
    }

    private Vec3 leapSpot(int tick) {
        double wayDone = (double) (tick - LEAP_TICK) / (AXE_LANDS_TICK - LEAP_TICK);
        // half the climb on top, so that the arc clears the higher end too
        double rise = LEAP_RISE + Math.abs(leapEnd.y - leapStart.y) / 2;
        return leapStart.lerp(leapEnd, wayDone).add(0, 4 * rise * wayDone * (1 - wayDone), 0);
    }

    private boolean canLeap() {
        return mob.tickCount >= nextLeapTick && !canReach(meleeRange())
                && mob.onGround() && !mob.level().containsAnyLiquid(mob.getBoundingBox()) && findLanding(middleOfTarget()).isPresent();
    }

    private Vec3 middleOfTarget() {
        return target.getBoundingBox().getCenter();
    }

    // if it keeps moving as it does, up to a wall too high to see over
    private Vec3 placeOfTargetAtStrike() {
        Vec3 movement = target.getKnownMovement().multiply(1, 0, 1).scale(AXE_LANDS_TICK - LEAP_TICK);
        Vec3 eyes = target.getEyePosition();
        Vec3 way = WitherBeast.clipBlocks(mob.level(), eyes, eyes.add(movement)).getLocation().subtract(eyes);
        return middleOfTarget().add(way);
    }

    // the ground where he must stand for the axe to come down on the aim, if he can leap there
    private Optional<Vec3> findLanding(Vec3 aim) {
        BlockHitResult ground = WitherBeast.clipBlocks(mob.level(), aim, aim.subtract(0, GROUND_SEARCH_HEIGHT, 0));
        Vec3 toAim = aim.subtract(mob.position()).multiply(1, 0, 1);
        double distance = Math.max(Math.min(toAim.length(), LEAP_AXE_REACH) - LEAP_AXE_DISTANCE, 0);
        Vec3 way = toAim.normalize().scale(distance);
        AABB above = mob.getBoundingBox().move(way.x, LEAP_MAX_CLIMB, way.z);
        double farthestDrop = -2 * LEAP_MAX_CLIMB - 1;
        double drop = Shapes.collide(Direction.Axis.Y, above, mob.level().getBlockCollisions(mob, above.expandTowards(0, farthestDrop, 0)), farthestDrop);
        double climb = LEAP_MAX_CLIMB + drop;
        AABB landed = above.move(0, drop, 0);
        boolean isTooDeepOrHigh = climb < -LEAP_MAX_CLIMB || ground.getType() == HitResult.Type.MISS
                || Math.abs(ground.getLocation().y - mob.getY()) > LEAP_MAX_CLIMB;
        if (isTooDeepOrHigh || !mob.level().noCollision(mob, landed) || mob.level().containsAnyLiquid(landed)) {
            return Optional.empty();
        }
        return Optional.of(mob.position().add(way.x, climb, way.z));
    }

    private Vec3 groundAt(Vec3 spot) {
        return Utils.moveToRelativeGroundLevel(mob.level(), spot, GROUND_SEARCH_HEIGHT);
    }

    private boolean isBesideTarget() {
        return mob.getBoundingBox().inflate(1).intersects(target.getBoundingBox());
    }

    public Vec3 axeHead() {
        double distance = attack == Attack.LEAPING_STRIKE ? LEAP_AXE_DISTANCE : CHOP_AXE_DISTANCE;
        return groundAt(mob.position().add(facing().scale(distance)));
    }

    @Override
    public void playSwingSound() {
        if (BY_HAND_OR_FOOT.contains(attack)) {
            mob.playSound(SoundEvents.SKELETON_HURT, 1, 0.7f);
        } else {
            super.playSwingSound();
        }
        if (attack == Attack.LEAPING_STRIKE) {
            mob.playSound(SoundEvents.SKELETON_HURT, 1, 0.6f);
        }
    }

    private Vec3 facing() {
        return Vec3.directionFromRotation(0, mob.getYRot());
    }

    private void hit(Shape shape) {
        switch (shape) {
            case CHOP -> {
                shakeCameras(axeHead(), SHAKE_MAGNITUDE);
                sendDust(axeHead());
            }
            case AROUND -> {
                shakeCameras(mob.position(), SHAKE_MAGNITUDE);
                sendDust(mob.position());
            }
            case AROUND_AXE -> {
                shakeCameras(axeHead(), LEAP_SHAKE_MAGNITUDE);
                mob.level().levelEvent(LevelEvent.PARTICLES_SMASH_ATTACK, blockUnder(axeHead()), SMASH_PARTICLES);
            }
        }
        List<LivingEntity> covered = switch (shape) {
            case SINGLE, CHOP -> mob.distanceTo(target) <= reach(attack) ? List.of(target) : List.of();
            case SWEEP, AROUND, FULL_TURN -> hurtableWithin(mob.position(), reach(attack));
            case AROUND_AXE -> hurtableWithin(axeHead(), AXE_LANDING_RADIUS);
        };
        for (LivingEntity victim : covered) {
            if (isInArc(victim, shape) && hasLineOfSight(victim)) {
                hurt(victim);
            }
        }
    }

    private void shakeCameras(Vec3 spot, float magnitude) {
        CameraShakeManager.addCameraShake(new CameraShakeData(mob.level(), SHAKE_TICKS, spot, SHAKE_RADIUS, magnitude));
    }

    private static BlockPos blockUnder(Vec3 spot) {
        return BlockPos.containing(spot.subtract(0, 0.1, 0));
    }

    private void sendDust(Vec3 spot) {
        BlockState ground = mob.level().getBlockState(blockUnder(spot));
        ((ServerLevel) mob.level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), spot.x, spot.y + 0.1, spot.z, 80, 0.7, 0.1, 0.7, 0.2);
    }

    private List<LivingEntity> hurtableWithin(Vec3 center, double distance) {
        return mob.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, 2 * distance, 2 * distance, 2 * distance),
                entity -> Allyship.canHurt(mob, entity) && entity.position().distanceTo(center) <= distance);
    }

    private boolean isInArc(LivingEntity entity, Shape shape) {
        double cosine = facing().dot(entity.position().subtract(mob.position()).multiply(1, 0, 1).normalize());
        return switch (shape) {
            case SINGLE, CHOP -> cosine >= SINGLE_ARC_COSINE;
            case SWEEP -> cosine >= SWEEP_ARC_COSINE;
            case AROUND, AROUND_AXE, FULL_TURN -> true;
        };
    }

    private void hurt(LivingEntity victim) {
        float damage = (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE) * attack.damageShare;
        victim.invulnerableTime = 0;
        boolean hurt = victim.hurt(mob.damageSources().mobAttack(mob), damage);
        if (hurt && attack == Attack.KICK) {
            victim.knockback(KICK_KNOCKBACK, mob.getX() - victim.getX(), mob.getZ() - victim.getZ());
        } else if (hurt && attack == Attack.STOMP) {
            victim.push(0, STOMP_LIFT * (1 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), 0);
        }
    }
}
