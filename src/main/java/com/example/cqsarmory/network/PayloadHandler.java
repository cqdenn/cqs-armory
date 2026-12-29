package com.example.cqsarmory.network;

import com.example.cqsarmory.CqsArmory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import static com.example.cqsarmory.CqsArmory.MODID;

@EventBusSubscriber(modid = MODID, bus = EventBusSubscriber.Bus.MOD)
public class PayloadHandler {
    @SubscribeEvent
    public static void register (RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar payloadRegistrar = event.registrar(CqsArmory.MODID).versioned("1.0.0").optional();
        payloadRegistrar.playToServer(StartSuckingPacket.TYPE, StartSuckingPacket.STREAM_CODEC, StartSuckingPacket::handle);
        payloadRegistrar.playToClient(SyncRagePacket.TYPE, SyncRagePacket.STREAM_CODEC, SyncRagePacket::handle);
        payloadRegistrar.playToClient(SyncShieldDamagePacket.TYPE, SyncShieldDamagePacket.STREAM_CODEC, SyncShieldDamagePacket::handle);
        payloadRegistrar.playToClient(SyncMomentumPacket.TYPE, SyncMomentumPacket.STREAM_CODEC, SyncMomentumPacket::handle);
        payloadRegistrar.playToClient(SyncManaSpentPacket.TYPE, SyncManaSpentPacket.STREAM_CODEC, SyncManaSpentPacket::handle);
        payloadRegistrar.playToClient(SyncQuiverArrowsPacket.TYPE, SyncQuiverArrowsPacket.STREAM_CODEC, SyncQuiverArrowsPacket::handle);
        payloadRegistrar.playToClient(SyncMomentumSpeedPacket.TYPE, SyncMomentumSpeedPacket.STREAM_CODEC, SyncMomentumSpeedPacket::handle);
        payloadRegistrar.playToClient(SyncMomentumSpeedEndPacket.TYPE, SyncMomentumSpeedEndPacket.STREAM_CODEC, SyncMomentumSpeedEndPacket::handle);
        payloadRegistrar.playToClient(SyncMomentumDamagePacket.TYPE, SyncMomentumDamagePacket.STREAM_CODEC, SyncMomentumDamagePacket::handle);
        payloadRegistrar.playToClient(SyncMomentumDamageEndPacket.TYPE, SyncMomentumDamageEndPacket.STREAM_CODEC, SyncMomentumDamageEndPacket::handle);
        payloadRegistrar.playToServer(doOnSwingEffectPacket.TYPE, doOnSwingEffectPacket.STREAM_CODEC, doOnSwingEffectPacket::handle);
        payloadRegistrar.playToClient(SyncElementalistStacksPacket.TYPE, SyncElementalistStacksPacket.STREAM_CODEC, SyncElementalistStacksPacket::handle);
        payloadRegistrar.playToClient(SyncSummonersStacksPacket.TYPE, SyncSummonersStacksPacket.STREAM_CODEC, SyncSummonersStacksPacket::handle);
        payloadRegistrar.playToServer(PlayerDodgePacket.TYPE, PlayerDodgePacket.STREAM_CODEC, PlayerDodgePacket::handle);
        payloadRegistrar.playToClient(SmashParticlePacket.TYPE, SmashParticlePacket.STREAM_CODEC, SmashParticlePacket::handle);
        payloadRegistrar.playToServer(DoubleJumpPacket.TYPE, DoubleJumpPacket.STREAM_CODEC, DoubleJumpPacket::handle);
        payloadRegistrar.playToServer(MageAOEPacket.TYPE, MageAOEPacket.STREAM_CODEC, MageAOEPacket::handle);
    }
}
