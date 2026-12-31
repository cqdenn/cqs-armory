package com.example.cqsarmory.registry;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.structure.DwarvenVillagePiece;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class CQStructurePieceType {
    public static final DeferredRegister<StructurePieceType> PIECE_TYPES = DeferredRegister.create(Registries.STRUCTURE_PIECE, CqsArmory.MODID);

    public static void register(IEventBus eventBus) {
        PIECE_TYPES.register(eventBus);
    }

    public static final Supplier<StructurePieceType> DWARVEN_VILLAGE = PIECE_TYPES.register("dwarven_village", () -> DwarvenVillagePiece::new);
}
