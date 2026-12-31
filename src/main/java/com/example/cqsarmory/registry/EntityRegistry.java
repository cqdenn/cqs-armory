package com.example.cqsarmory.registry;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.ability.*;
import com.example.cqsarmory.data.entity.living.Dwarf;
import com.example.cqsarmory.data.entity.living.Loglin;
import com.example.cqsarmory.data.entity.living.PhantomPhantom;
import com.example.cqsarmory.data.entity.living.ScorchedBlaze;
import com.example.cqsarmory.data.entity.living.ScorchedBlazeFireTrail;
import com.example.cqsarmory.data.entity.living.ScorchedBlazeRod;
import com.example.cqsarmory.data.entity.living.WitherBeast;
import com.example.cqsarmory.data.entity.living.WitherBeastBonePile;
import com.example.cqsarmory.data.entity.living.WitherBeastRib;
import com.example.cqsarmory.data.entity.living.WitherBeastSkeleton;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class EntityRegistry {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, CqsArmory.MODID);

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }

    public static final DeferredHolder<EntityType<?>, EntityType<VolcanoExplosion>> VOLCANO_EXPLOSION =
            ENTITIES.register("volcano_explosion", () -> EntityType.Builder.<VolcanoExplosion>of(VolcanoExplosion::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "volcano_explosion").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<GenericMageAOE>> GENERIC_MAGE_AOE =
            ENTITIES.register("generic_mage_aoe", () -> EntityType.Builder.<GenericMageAOE>of(GenericMageAOE::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "generic_mage_aoe").toString()));

    /*public static final DeferredHolder<EntityType<?>, EntityType<MomentumOrb>> MOMENTUM_ORB =
            ENTITIES.register("momentum_orb", () -> EntityType.Builder.<MomentumOrb>of(MomentumOrb::new, MobCategory.MISC)
                    .sized(1f, 1f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "momentum_orb").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ExplosiveMomentumOrb>> EXPLOSIVE_MOMENTUM_ORB =
            ENTITIES.register("explosive_momentum_orb", () -> EntityType.Builder.<ExplosiveMomentumOrb>of(ExplosiveMomentumOrb::new, MobCategory.MISC)
                    .sized(1f, 1f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "explosive_momentum_orb").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ArrowDamageMomentumOrb>> ARROW_DAMAGE_MOMENTUM_ORB =
            ENTITIES.register("arrow_damage_momentum_orb", () -> EntityType.Builder.<ArrowDamageMomentumOrb>of(ArrowDamageMomentumOrb::new, MobCategory.MISC)
                    .sized(1f, 1f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "arrow_damage_momentum_orb").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SpeedMomentumOrb>> SPEED_MOMENTUM_ORB =
            ENTITIES.register("speed_momentum_orb", () -> EntityType.Builder.<SpeedMomentumOrb>of(SpeedMomentumOrb::new, MobCategory.MISC)
                    .sized(1f, 1f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "speed_momentum_orb").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<InstaDrawMomentumOrb>> INSTA_DRAW_MOMENTUM_ORB =
            ENTITIES.register("insta_draw_momentum_orb", () -> EntityType.Builder.<InstaDrawMomentumOrb>of(InstaDrawMomentumOrb::new, MobCategory.MISC)
                    .sized(1f, 1f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "insta_draw_momentum_orb").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<DodgeMomentumOrb>> DODGE_MOMENTUM_ORB =
            ENTITIES.register("dodge_momentum_orb", () -> EntityType.Builder.<DodgeMomentumOrb>of(DodgeMomentumOrb::new, MobCategory.MISC)
                    .sized(1f, 1f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "dodge_momentum_orb").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BlackHoleMomentumOrb>> BLACK_HOLE_MOMENTUM_ORB =
            ENTITIES.register("black_hole_momentum_orb", () -> EntityType.Builder.<BlackHoleMomentumOrb>of(BlackHoleMomentumOrb::new, MobCategory.MISC)
                    .sized(1f, 1f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "black_hole_momentum_orb").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ChainLightningMomentumOrb>> CHAIN_LIGHTNING_MOMENTUM_ORB =
            ENTITIES.register("chain_lightning_momentum_orb", () -> EntityType.Builder.<ChainLightningMomentumOrb>of(ChainLightningMomentumOrb::new, MobCategory.MISC)
                    .sized(1f, 1f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "chain_lightning_momentum_orb").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<IceExplosionMomentumOrb>> ICE_EXPLOSIVE_MOMENTUM_ORB =
            ENTITIES.register("ice_explosive_momentum_orb", () -> EntityType.Builder.<IceExplosionMomentumOrb>of(IceExplosionMomentumOrb::new, MobCategory.MISC)
                    .sized(1f, 1f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "ice_explosive_momentum_orb").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<RootMomentumOrb>> ROOT_MOMENTUM_ORB =
            ENTITIES.register("root_momentum_orb", () -> EntityType.Builder.<RootMomentumOrb>of(RootMomentumOrb::new, MobCategory.MISC)
                    .sized(1f, 1f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "root_momentum_orb").toString()));*/

    public static final DeferredHolder<EntityType<?>, EntityType<OrbExplosion>> ORB_EXPLOSION =
            ENTITIES.register("orb_explosion", () -> EntityType.Builder.<OrbExplosion>of(OrbExplosion::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "orb_explosion").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<IceOrbExplosion>> ICE_ORB_EXPLOSION =
            ENTITIES.register("ice_orb_explosion", () -> EntityType.Builder.<IceOrbExplosion>of(IceOrbExplosion::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "ice_orb_explosion").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AbilityArrow>> ABILITY_ARROW =
            ENTITIES.register("ability_arrow", () -> EntityType.Builder.<AbilityArrow>of(AbilityArrow::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "ability_arrow").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<FireworkProjectile>> FIREWORK_PROJECTILE =
            ENTITIES.register("firework_projectile", () -> EntityType.Builder.<FireworkProjectile>of(FireworkProjectile::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "firework_projectile").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<FireArrow>> FIRE_ARROW =
            ENTITIES.register("fire_arrow", () -> EntityType.Builder.<FireArrow>of(FireArrow::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "fire_arrow").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<IceArrow>> ICE_ARROW =
            ENTITIES.register("ice_arrow", () -> EntityType.Builder.<IceArrow>of(IceArrow::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "ice_arrow").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ChainArrow>> CHAIN_ARROW =
            ENTITIES.register("chain_arrow", () -> EntityType.Builder.<ChainArrow>of(ChainArrow::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "chain_arrow").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<LightningArrow>> LIGHTNING_ARROW =
            ENTITIES.register("lightning_arrow", () -> EntityType.Builder.<LightningArrow>of(LightningArrow::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "lightning_arrow").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BatProjectile>> BAT_PROJECTILE =
            ENTITIES.register("bat_projectile", () -> EntityType.Builder.<BatProjectile>of(BatProjectile::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "bat_projectile").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownItemProjectile>> THROWN_ITEM =
            ENTITIES.register("thrown_item", () -> EntityType.Builder.<ThrownItemProjectile>of(ThrownItemProjectile::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "thrown_item").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AnvilProjectile>> ANVIL_PROJECTILE =
            ENTITIES.register("anvil_projectile", () -> EntityType.Builder.<AnvilProjectile>of(AnvilProjectile::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "anvil_projectile").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ScytheProjectile>> SCYTHE_PROJECTILE =
            ENTITIES.register("scythe_projectile", () -> EntityType.Builder.<ScytheProjectile>of(ScytheProjectile::new, MobCategory.MISC)
                    .sized(1f, 0.5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "scythe_projectile").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ChainLightningEnchantEntity>> CHAIN_LIGHTNING_ENCHANT_ENTITY =
            ENTITIES.register("chain_lightning_enchant_entity", () -> EntityType.Builder.<ChainLightningEnchantEntity>of(ChainLightningEnchantEntity::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "chain_lightning_enchant_entity").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<FrostAspectEnchantEntity>> FROST_ASPECT_ENCHANT_ENTITY =
            ENTITIES.register("frost_aspect_enchant_entity", () -> EntityType.Builder.<FrostAspectEnchantEntity>of(FrostAspectEnchantEntity::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "frost_aspect_enchant_entity").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<FrostAspectEnchantProjectileEntity>> FROST_ASPECT_ENCHANT_PROJECTILE_ENTITY =
            ENTITIES.register("frost_aspect_enchant_projectile_entity", () -> EntityType.Builder.<FrostAspectEnchantProjectileEntity>of(FrostAspectEnchantProjectileEntity::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "frost_aspect_enchant_projectile_entity").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<FireAspectEnchantEntity>> FIRE_ASPECT_ENCHANT_ENTITY =
            ENTITIES.register("fire_aspect_enchant_entity", () -> EntityType.Builder.<FireAspectEnchantEntity>of(FireAspectEnchantEntity::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "fire_aspect_enchant_entity").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ScatterProjectile>> SCATTER_ARROW =
            ENTITIES.register("scatter_arrow", () -> EntityType.Builder.<ScatterProjectile>of(ScatterProjectile::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "scatter_arrow").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HitscanArcaneBeam>> HITSCAN_ARCANE_BEAM =
            ENTITIES.register("hitscan_arcane_beam", () -> EntityType.Builder.<HitscanArcaneBeam>of(HitscanArcaneBeam::new, MobCategory.MISC)
                    .sized(1f, 1f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "hitscan_arcane_beam").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HellfireAOEEntity>> HELLFIRE_AOE_ENTITY =
            ENTITIES.register("hellfire_aoe_entity", () -> EntityType.Builder.<HellfireAOEEntity>of(HellfireAOEEntity::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "hellfire_aoe_entity").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<DelayedGenericMageAOE>> DELAYED_GENERIC_MAGE_AOE_ENTITY =
            ENTITIES.register("delayed_generic_aoe_entity", () -> EntityType.Builder.<DelayedGenericMageAOE>of(DelayedGenericMageAOE::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "delayed_generic_aoe_entity").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<LightningRodEntity>> LIGHTNING_ROD =
            ENTITIES.register("lightning_rod", () -> EntityType.Builder.<LightningRodEntity>of(LightningRodEntity::new, MobCategory.MISC)
                    .sized(1f, 2f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "lightning_rod").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<CQChainLightning>> CQ_CHAIN_LIGHTNING_ENTITY =
            ENTITIES.register("chain_lightning_entity", () -> EntityType.Builder.<CQChainLightning>of(CQChainLightning::new, MobCategory.MISC)
                    .sized(.5f, .5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "chain_lightning_entity").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<Dwarf>> DWARF =
            ENTITIES.register("dwarf", () -> EntityType.Builder.<Dwarf>of(Dwarf::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.5f)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "dwarf").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<PhantomPhantom>> PHANTOM_PHANTOM =
            ENTITIES.register("phantom_phantom", () -> EntityType.Builder.<PhantomPhantom>of(PhantomPhantom::new, MobCategory.MONSTER)
                    .sized(1.1F, 0.5F)
                    .eyeHeight(0.175F)
                    .passengerAttachments(-0.3375F)
                    .ridingOffset(-0.125F)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "phantom_phantom").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<Loglin>> LOGLIN =
            ENTITIES.register("loglin", () -> EntityType.Builder.<Loglin>of(Loglin::new, MobCategory.MONSTER)
                    .sized(1.3964844F, 1.4F)
                    .passengerAttachments(1.49375F)
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "loglin").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ScorchedBlaze>> SCORCHED_BLAZE =
            ENTITIES.register("scorched_blaze", () -> EntityType.Builder.<ScorchedBlaze>of(ScorchedBlaze::new, MobCategory.MONSTER)
                    .sized(2f, 3.2f)
                    .fireImmune()
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "scorched_blaze").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ScorchedBlazeRod>> SCORCHED_BLAZE_ROD =
            ENTITIES.register("scorched_blaze_rod", () -> EntityType.Builder.<ScorchedBlazeRod>of(ScorchedBlazeRod::new, MobCategory.MISC)
                    .sized(0.75f, 1.5f)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "scorched_blaze_rod").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ScorchedBlazeFireTrail>> SCORCHED_BLAZE_FIRE_TRAIL =
            ENTITIES.register("scorched_blaze_fire_trail", () -> EntityType.Builder.<ScorchedBlazeFireTrail>of(ScorchedBlazeFireTrail::new, MobCategory.MISC)
                    .sized(2f, 1.2f)
                    .fireImmune()
                    .noSave()
                    .noSummon()
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "scorched_blaze_fire_trail").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<WitherBeast>> WITHER_BEAST =
            ENTITIES.register("wither_beast", () -> EntityType.Builder.<WitherBeast>of(WitherBeast::new, MobCategory.MONSTER)
                    .sized(2.5f, 4.8f)
                    .fireImmune()
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "wither_beast").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<WitherBeastBonePile>> WITHER_BEAST_BONE_PILE =
            ENTITIES.register("wither_beast_bone_pile", () -> EntityType.Builder.<WitherBeastBonePile>of(WitherBeastBonePile::new, MobCategory.MISC)
                    .sized(1.25f, 0.75f)
                    .noSummon()
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "wither_beast_bone_pile").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<WitherBeastRib>> WITHER_BEAST_RIB =
            ENTITIES.register("wither_beast_rib", () -> EntityType.Builder.<WitherBeastRib>of(WitherBeastRib::new, MobCategory.MISC)
                    .sized(1.1f, 1.6f)
                    .noSummon()
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "wither_beast_rib").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<WitherBeastSkeleton>> WITHER_BEAST_SKELETON =
            ENTITIES.register("wither_beast_skeleton", () -> EntityType.Builder.<WitherBeastSkeleton>of(WitherBeastSkeleton::new, MobCategory.MONSTER)
                    .sized(0.7f, 2.4f)
                    .fireImmune()
                    .clientTrackingRange(64)
                    .build(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "wither_beast_skeleton").toString()));
}
