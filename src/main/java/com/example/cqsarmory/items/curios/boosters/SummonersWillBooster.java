package com.example.cqsarmory.items.curios.boosters;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.AbilityData;
import com.example.cqsarmory.items.curios.OnHitBooster;
import com.example.cqsarmory.network.SyncSummonersStacksPacket;
import com.example.cqsarmory.registry.ItemRegistry;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.skillcasting.data.cast.CasterId;
import io.redspace.skillcasting.summon.SummonHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber
public class SummonersWillBooster extends OnHitBooster {
    public SummonersWillBooster(Properties properties, String slotIdentifier) {
        super(properties);
    }

    @SubscribeEvent
    public static void damage(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        float damagePerStack = 0.02f;
        int summonStacks = AbilityData.get(player).summonersStacks.summonsAlive;

        ResourceLocation summonID = ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "summon_stacks_modifier");
        AttributeModifier summonMod = new AttributeModifier(summonID, damagePerStack * summonStacks, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        AttributeInstance summonInstance = player.getAttribute(AttributeRegistry.SUMMON_DAMAGE);// changed from necromancy skill power, might be OP idk
        summonInstance.removeModifier(summonMod.id());

        if (summonStacks > 0 && ItemRegistry.SUMMONERS_WILL.get().isEquippedBy(player)) {
            summonInstance.addTransientModifier(summonMod);
        }

    }

    @SubscribeEvent
    public static void stacks(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        Map<UUID, Integer> summonsByOwner = new HashMap<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (SummonHelper.isSummon(entity) && SummonHelper.getOwnerId(entity) instanceof CasterId.Entity owner) {
                    summonsByOwner.merge(owner.uuid(), 1, Integer::sum);
                }
            }
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            int newSummons = Math.min(summonsByOwner.getOrDefault(player.getUUID(), 0), 15);
            AbilityData.get(player).summonersStacks.summonsAlive = newSummons;
            PacketDistributor.sendToPlayer(player, new SyncSummonersStacksPacket(newSummons));
        }
    }
}

