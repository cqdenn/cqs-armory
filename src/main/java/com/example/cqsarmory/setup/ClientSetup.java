package com.example.cqsarmory.setup;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.renderers.*;
import com.example.cqsarmory.items.weapons.SpearItem;
import com.example.cqsarmory.particles.BlizzardParticle;
import com.example.cqsarmory.registry.CQParticleRegistry;
import com.example.cqsarmory.registry.EntityRegistry;
import com.example.cqsarmory.registry.ItemRegistry;
import io.redspace.ironsspellbooks.entity.spells.icicle.IcicleRenderer;
import io.redspace.ironsspellbooks.util.IMinecraftInstanceHelper;
import io.redspace.ironsspellbooks.util.MinecraftInstanceHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = CqsArmory.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {

    @SubscribeEvent
    public static void clientSetup(final FMLClientSetupEvent e) {
        //Item Properties
        e.enqueueWork(() -> {
            MinecraftInstanceHelper.instance = new IMinecraftInstanceHelper() {
                @Nullable
                @Override
                public Player player() {
                    return Minecraft.getInstance().player;
                }
            };

            for (var item : ItemRegistry.ITEMS.getEntries()) {
                if (item.get() instanceof CrossbowItem) {
                    ItemProperties.register(
                            item.get(),
                            ResourceLocation.withDefaultNamespace("charged"),
                            (p_275891_, p_275892_, p_275893_, p_275894_) -> CrossbowItem.isCharged(p_275891_) ? 1.0F : 0.0F
                    );
                    ItemProperties.register(item.get(), ResourceLocation.withDefaultNamespace("firework"), (p_329796_, p_329797_, p_329798_, p_329799_) -> {
                        ChargedProjectiles chargedprojectiles = p_329796_.get(DataComponents.CHARGED_PROJECTILES);
                        return chargedprojectiles != null && chargedprojectiles.contains(Items.FIREWORK_ROCKET) ? 1.0F : 0.0F;
                    });
                    ItemProperties.register(item.get(), ResourceLocation.withDefaultNamespace("pull"), (stack, level, entity, seed) -> {
                        if (entity == null || entity.getUseItem() != stack || CrossbowItem.isCharged(stack)) {
                            return 0.0F;
                        }
                        return (float) (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / CrossbowItem.getChargeDuration(stack, entity);
                    });
                }
                if (item.get() instanceof BowItem || item.get() instanceof CrossbowItem) {
                    ItemProperties.register(
                            item.get(),
                            ResourceLocation.withDefaultNamespace("pulling"),
                            (p_174575_, p_174576_, p_174577_, p_174578_) -> p_174577_ != null && p_174577_.isUsingItem() && p_174577_.getUseItem() == p_174575_ ? 1.0F : 0.0F
                    );
                }
                if (item.get() instanceof BowItem) {
                    ItemProperties.register(item.get(), ResourceLocation.withDefaultNamespace("pull"), (p_344163_, p_344164_, p_344165_, p_344166_) -> {
                        if (p_344165_ == null) {
                            return 0.0F;
                        } else {
                            return p_344165_.getUseItem() != p_344163_ ? 0.0F : (float)(p_344163_.getUseDuration(p_344165_) - p_344165_.getUseItemRemainingTicks()) / 20.0F;
                        }
                    });
                }
                else if (item.get() instanceof ShieldItem) {
                    ItemProperties.register(
                            item.get(),
                            ResourceLocation.withDefaultNamespace("blocking"),
                            (p_174575_, p_174576_, p_174577_, p_174578_) -> p_174577_ != null && p_174577_.isUsingItem() && p_174577_.getUseItem() == p_174575_ ? 1.0F : 0.0F
                    );
                }
                else if (item.get() instanceof SpearItem) {
                    ItemProperties.register(item.get(), ResourceLocation.withDefaultNamespace("throwing"), (p_234996_, p_234997_, p_234998_, p_234999_) -> p_234998_ != null && p_234998_.isUsingItem() && p_234998_.getUseItem() == p_234996_ ? 1.0F : 0.0F);
                }
            }
        });

    }

    @SubscribeEvent
    public static void rendererRegister(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EntityRegistry.VOLCANO_EXPLOSION.get(), NoopRenderer::new);
        /*event.registerEntityRenderer(EntityRegistry.MOMENTUM_ORB.get(), MomentumOrbRenderer::new);
        event.registerEntityRenderer(EntityRegistry.EXPLOSIVE_MOMENTUM_ORB.get(), ExplosiveMomentumOrbRenderer::new);
        event.registerEntityRenderer(EntityRegistry.ARROW_DAMAGE_MOMENTUM_ORB.get(), ArrowDamageMomentumOrbRenderer::new);
        event.registerEntityRenderer(EntityRegistry.DODGE_MOMENTUM_ORB.get(), DodgeMomentumOrbRenderer::new);
        event.registerEntityRenderer(EntityRegistry.INSTA_DRAW_MOMENTUM_ORB.get(), InstaDrawMomentumOrbRenderer::new);
        event.registerEntityRenderer(EntityRegistry.SPEED_MOMENTUM_ORB.get(), SpeedMomentumOrbRenderer::new);
        event.registerEntityRenderer(EntityRegistry.BLACK_HOLE_MOMENTUM_ORB.get(), BlackHoleMomentumOrbRenderer::new);
        event.registerEntityRenderer(EntityRegistry.ICE_EXPLOSIVE_MOMENTUM_ORB.get(), IceExplosionMomentumOrbRenderer::new);
        event.registerEntityRenderer(EntityRegistry.ROOT_MOMENTUM_ORB.get(), RootMomentumOrbRenderer::new);
        event.registerEntityRenderer(EntityRegistry.CHAIN_LIGHTNING_MOMENTUM_ORB.get(), ChainLightningMomentumOrbRenderer::new);*/
        event.registerEntityRenderer(EntityRegistry.ORB_EXPLOSION.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityRegistry.ICE_ORB_EXPLOSION.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityRegistry.ABILITY_ARROW.get(), AbilityArrowRenderer::new);
        event.registerEntityRenderer(EntityRegistry.GENERIC_MAGE_AOE.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityRegistry.FIREWORK_PROJECTILE.get(), FireworkProjectileRenderer::new);
        event.registerEntityRenderer(EntityRegistry.FIRE_ARROW.get(), FireQuiverArrowRenderer::new);
        event.registerEntityRenderer(EntityRegistry.ICE_ARROW.get(), IceQuiverArrowRenderer::new);
        event.registerEntityRenderer(EntityRegistry.LIGHTNING_ARROW.get(), LightningQuiverArrowRenderer::new);
        event.registerEntityRenderer(EntityRegistry.BAT_PROJECTILE.get(), BatProjectileRenderer::new);
        event.registerEntityRenderer(EntityRegistry.THROWN_ITEM.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(EntityRegistry.ANVIL_PROJECTILE.get(), AnvilProjectileRenderer::new);
        event.registerEntityRenderer(EntityRegistry.SCYTHE_PROJECTILE.get(), ScytheProjectileRenderer::new);
        event.registerEntityRenderer(EntityRegistry.CHAIN_LIGHTNING_ENCHANT_ENTITY.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityRegistry.FROST_ASPECT_ENCHANT_ENTITY.get(), FrostAspectEnchantEntityRenderer::new);
        event.registerEntityRenderer(EntityRegistry.FIRE_ASPECT_ENCHANT_ENTITY.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityRegistry.FROST_ASPECT_ENCHANT_PROJECTILE_ENTITY.get(), IcicleRenderer::new);
        event.registerEntityRenderer(EntityRegistry.SCATTER_ARROW.get(), AbilityArrowRenderer::new);
        event.registerEntityRenderer(EntityRegistry.DELAYED_GENERIC_MAGE_AOE_ENTITY.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityRegistry.HELLFIRE_AOE_ENTITY.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityRegistry.LIGHTNING_ROD.get(), LightningRodEntityRenderer::new);
        event.registerEntityRenderer(EntityRegistry.CQ_CHAIN_LIGHTNING_ENTITY.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityRegistry.HITSCAN_ARCANE_BEAM.get(), HitscanArcaneBeamRenderer::new);
        event.registerEntityRenderer(EntityRegistry.CHAIN_ARROW.get(), ChainArrowRenderer::new);
        event.registerEntityRenderer(EntityRegistry.DWARF.get(), DwarfRenderer::new);
        event.registerEntityRenderer(EntityRegistry.PHANTOM_PHANTOM.get(), PhantomPhantomRenderer::new);
        event.registerEntityRenderer(EntityRegistry.LOGLIN.get(), LoglinRenderer::new);
        event.registerEntityRenderer(EntityRegistry.SCORCHED_BLAZE.get(), ScorchedBlazeRenderer::new);
        event.registerEntityRenderer(EntityRegistry.SCORCHED_BLAZE_ROD.get(), ScorchedBlazeRodRenderer::new);
        event.registerEntityRenderer(EntityRegistry.SCORCHED_BLAZE_FIRE_TRAIL.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityRegistry.WITHER_BEAST.get(), WitherBeastRenderer::new);
        event.registerEntityRenderer(EntityRegistry.WITHER_BEAST_BONE_PILE.get(), WitherBeastBonePileRenderer::new);
        event.registerEntityRenderer(EntityRegistry.WITHER_BEAST_RIB.get(), WitherBeastRibRenderer::new);
        event.registerEntityRenderer(EntityRegistry.WITHER_BEAST_SKELETON.get(), WitherBeastSkeletonRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterLayers (EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HitscanArcaneBeamRenderer.MODEL_LAYER_LOCATION, HitscanArcaneBeamRenderer::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(CQParticleRegistry.BLIZZARD_PARTICLE.get(), BlizzardParticle.Provider::new);
    }
}
