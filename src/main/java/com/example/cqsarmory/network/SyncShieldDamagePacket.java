package com.example.cqsarmory.network;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.AbilityData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class SyncShieldDamagePacket implements CustomPacketPayload {

    public float shieldDamage = 0;
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncShieldDamagePacket> STREAM_CODEC = CustomPacketPayload.codec(SyncShieldDamagePacket::write, SyncShieldDamagePacket::new);
    public static final CustomPacketPayload.Type<SyncShieldDamagePacket> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "shield_damage_sync"));

    public SyncShieldDamagePacket(float shieldDamage) {
        this.shieldDamage = shieldDamage;
    }
    public SyncShieldDamagePacket(FriendlyByteBuf buf) {
        shieldDamage = buf.readFloat();
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeFloat(this.shieldDamage);
    }


    public static void handle(SyncShieldDamagePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof Player player) {
                AbilityData.get(player).currentShieldDamage = packet.shieldDamage;
            }
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
