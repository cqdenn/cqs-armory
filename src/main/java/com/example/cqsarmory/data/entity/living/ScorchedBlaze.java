package com.example.cqsarmory.data.entity.living;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ScorchedBlaze extends Blaze implements GeoEntity {
    public ScorchedBlaze(EntityType<? extends Blaze> entityType, Level level) {
        super(entityType, level);
        this.count = 0;
    }

    public static AttributeSupplier.Builder prepareAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.5)
                .add(Attributes.MAX_HEALTH, 50.0)
                .add(Attributes.ARMOR, 6)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.MOVEMENT_SPEED, .4)
                .add(Attributes.ENTITY_INTERACTION_RANGE, 3);
    }

    int count;

    @Override
    public void tick() {
        super.tick();

        /*if (this.tickCount % 100 == 0) {
            this.count +=1;
            if (count == 4) count = 0;

            if (!this.level().isClientSide) {
                switch (count) {
                    case 0:
                        this.triggerAnim("attack", "attack_rods");
                        break;
                    case 1:
                        this.triggerAnim("attack", "spell_raise");
                        break;
                    case 2:
                        this.triggerAnim("attack", "spell_charge");
                        break;
                    case 3:
                        this.triggerAnim("attack", "spell_burst");
                        break;
                }
            }

        }*/


    }

    @Override
    public boolean isOnFire() {
        return false;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && !this.level().isClientSide) {
            this.triggerAnim("attack", "attack_bite");
        }
        return hit;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            if (this.isDeadOrDying()) {
                return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation.scorched_blaze.death"));
            }
            if (state.isMoving()) {
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation.scorched_blaze.move"));
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.scorched_blaze.idle"));
        }));

        controllers.add(new AnimationController<>(this, "attack", 0, state -> PlayState.STOP)
                .triggerableAnim("attack", RawAnimation.begin().then("animation.scorched_blaze.attack", Animation.LoopType.PLAY_ONCE))
                .triggerableAnim("attack_bite", RawAnimation.begin().then("animation.scorched_blaze.attack_bite", Animation.LoopType.PLAY_ONCE))
                .triggerableAnim("attack_rods", RawAnimation.begin().then("animation.scorched_blaze.attack_rods", Animation.LoopType.PLAY_ONCE))
                .triggerableAnim("spell_raise", RawAnimation.begin().then("animation.scorched_blaze.spell_raise", Animation.LoopType.PLAY_ONCE))
                .triggerableAnim("spell_charge", RawAnimation.begin().then("animation.scorched_blaze.spell_charge", Animation.LoopType.PLAY_ONCE))
                .triggerableAnim("spell_burst", RawAnimation.begin().then("animation.scorched_blaze.spell_burst", Animation.LoopType.PLAY_ONCE)));
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
