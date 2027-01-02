package com.example.cqsarmory.data.entity.ability;

import com.example.cqsarmory.registry.EntityRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import com.example.cqsarmory.utils.CQtils;

import java.util.HashSet;
import java.util.Set;

public class AbilityArrow extends AbstractArrow {
    private static final EntityDataAccessor<Float> ID_SCALE = SynchedEntityData.defineId(AbilityArrow.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> ID_IGNORE_BLOCKS = SynchedEntityData.defineId(AbilityArrow.class, EntityDataSerializers.BOOLEAN);
    boolean shotFromAbility;
    protected final Set<Entity> piercedEntities = new HashSet<>();

    public AbilityArrow(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
    }

    public AbilityArrow(Level level) {
        this(EntityRegistry.ABILITY_ARROW.get(), level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ID_SCALE, 1f);
        builder.define(ID_IGNORE_BLOCKS, false);
    }

    public void setShotFromAbility(boolean shotFromAbility) {
        this.shotFromAbility = shotFromAbility;
    }

    public boolean getShotFromAbility() {
         return this.shotFromAbility;
    }

    public void setWeaponItem(ItemStack weaponItem) {
        this.firedFromWeapon = weaponItem;
    }

    public float getScale() {
        return this.entityData.get(ID_SCALE);
    }

    public void setScale(float scale) {
        this.entityData.set(ID_SCALE, scale);
    }

    public boolean ignoreBlocks() {
        return this.entityData.get(ID_IGNORE_BLOCKS);
    }

    public void setIgnoreBlocks(boolean ignoreBlocks) {
        this.entityData.set(ID_IGNORE_BLOCKS, ignoreBlocks);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return Items.ARROW.getDefaultInstance();
    }

    @Override
    protected boolean tryPickup(Player player) {
        return false;
    }

    private PotionContents getPotionContents() {
        return this.getPickupItemStackOrigin().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
    }

    private void setPotionContents(PotionContents potionContents) {
        this.getPickupItemStackOrigin().set(DataComponents.POTION_CONTENTS, potionContents);
    }

    public void addEffect(MobEffectInstance effectInstance) {
        this.setPotionContents(this.getPotionContents().withEffectAdded(effectInstance));
    }

    @Override
    protected void doPostHurtEffects(LivingEntity living) {
        super.doPostHurtEffects(living);
        Entity entity = this.getEffectSource();
        PotionContents potioncontents = this.getPotionContents();
        if (potioncontents.potion().isPresent()) {
            for (MobEffectInstance mobeffectinstance : potioncontents.potion().get().value().getEffects()) {
                living.addEffect(
                        new MobEffectInstance(
                                mobeffectinstance.getEffect(),
                                Math.max(mobeffectinstance.mapDuration(p_268168_ -> p_268168_ / 8), 1),
                                mobeffectinstance.getAmplifier(),
                                mobeffectinstance.isAmbient(),
                                mobeffectinstance.isVisible()
                        ),
                        entity
                );
            }
        }

        for (MobEffectInstance mobeffectinstance1 : potioncontents.customEffects()) {
            living.addEffect(mobeffectinstance1, entity);
        }
    }

    @Override
    public void tick() {
        Vec3 vec3 = this.getDeltaMovement();
        super.tick();
        if (this.isInWater() && this.isNoGravity()) {
            this.setDeltaMovement(vec3);
        }
    }

    public void customCritParticles () {
        //default vanilla crit particles
        Vec3 vec3 = this.getDeltaMovement();
        double d5 = vec3.x;
        double d6 = vec3.y;
        double d1 = vec3.z;

        for (int i = 0; i < 4; i++) {
            this.level()
                    .addParticle(
                            ParticleTypes.CRIT,
                            this.getX() + d5 * (double)i / 4.0,
                            this.getY() + d6 * (double)i / 4.0,
                            this.getZ() + d1 * (double)i / 4.0,
                            -d5,
                            -d6 + 0.2,
                            -d1
                    );
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !piercedEntities.contains(CQtils.getWholeEntity(target)) && !CQtils.isFriendlyFireBetween(getOwner(), target);
    }

    @Override
    @Nullable
    protected EntityHitResult findHitEntity(Vec3 startVec, Vec3 endVec) {
        return ProjectileUtil.getEntityHitResult(
                this.level(), this, startVec, endVec, this.getBoundingBox().expandTowards(this.getDeltaMovement()).inflate(getScale()), this::canHitEntity
        );
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (getPierceLevel() > 0 && result instanceof EntityHitResult entityHitResult) {
            piercedEntities.add(CQtils.getWholeEntity(entityHitResult.getEntity()));
        }
    }

    @Override
    public void resetPiercedEntities() {
        super.resetPiercedEntities();
        piercedEntities.clear();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        //fixme: this doesn't affect inground calculations, which can still stop an arrow in its tracks (especially slow ones that don't skip through blocks)
        if (ignoreBlocks()) {
            return;
        }
        super.onHitBlock(result);
        this.setNoGravity(false);
    }

    /*copies stats of given arrow*/
    public void copyStats(Projectile arrow, LivingEntity owner, float arrowDmg) {
        this.setOwner(owner);
        this.setBaseDamage(arrowDmg);
        this.setPos(arrow.position());
        this.setDeltaMovement(arrow.getDeltaMovement());
        this.setYRot((float)(Mth.atan2(arrow.getDeltaMovement().x, arrow.getDeltaMovement().z) * 180.0F / (float)Math.PI));
        this.setXRot((float)(Mth.atan2(arrow.getDeltaMovement().y, arrow.getDeltaMovement().horizontalDistance()) * 180.0F / (float)Math.PI));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
        if (arrow instanceof AbstractArrow abstractArrow && abstractArrow.isCritArrow()) {
            this.setCritArrow(true);
        }
        if (arrow.isOnFire()) {
            this.igniteForSeconds(100);
        }
        if (arrow.isNoGravity()) {
            this.setNoGravity(true);
        }
        if (arrow instanceof AbilityArrow abilityArrow) {
            this.setScale(abilityArrow.getScale());
            this.setShotFromAbility(abilityArrow.getShotFromAbility());
        }
        this.setWeaponItem(arrow.getWeaponItem());
    }
}

