package com.example.cqsarmory.data.entity.goals;

import com.example.cqsarmory.data.entity.living.WitherBeast;
import com.example.cqsarmory.data.entity.living.WitherBeast.Stage;
import com.example.cqsarmory.data.entity.living.WitherBeastAbility;
import net.minecraft.Util;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

public class WitherBeastAbilityGoal extends Goal {
    private static final float DEGREES_PER_TICK = 90;

    private final WitherBeast beast;
    private WitherBeastAbility ability;
    private LivingEntity target;
    private int startTick;

    public WitherBeastAbilityGoal(WitherBeast beast) {
        this.beast = beast;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = beast.getTarget();
        return beast.canFight(Stage.MECH) && target != null && target.isAlive() && !beast.readyAbilities().isEmpty();
    }

    @Override
    public boolean canContinueToUse() {
        return beast.canFight(Stage.MECH) && ticksSinceStart() < ability.lengthTicks;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private int ticksSinceStart() {
        return beast.tickCount - startTick;
    }

    @Override
    public void start() {
        startTick = beast.tickCount;
        target = beast.getTarget();
        ability = Util.getRandom(beast.readyAbilities(), beast.getRandom());
        beast.setSoulCast(beast.takeSoulPower());
        beast.setAbilityCooldown(ability, beast.getRandom().nextIntBetweenInclusive(ability.minCooldownTicks, ability.maxCooldownTicks));
        beast.getNavigation().stop();
        beast.serverTriggerAnimation(ability.animation);
    }

    @Override
    public void tick() {
        // the goal selector asks canContinueToUse only every second tick
        if (!beast.canFight(Stage.MECH)) {
            return;
        }
        if (ticksSinceStart() <= ability.effectTick) {
            beast.lookAt(target, DEGREES_PER_TICK, DEGREES_PER_TICK);
        }
        ability.tick(beast, ticksSinceStart(), beast.isSoulCast());
        if (ticksSinceStart() == ability.effectTick) {
            ability.takeEffect(beast, target, beast.isSoulCast());
        }
    }

    @Override
    public void stop() {
        beast.setSoulCast(false);
        // the collapse plays on the same animation controller
        if (beast.getStage() == Stage.MECH) {
            beast.serverTriggerAnimation("");
        }
    }
}
