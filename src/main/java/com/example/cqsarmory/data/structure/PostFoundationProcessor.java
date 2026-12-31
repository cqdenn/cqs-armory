package com.example.cqsarmory.data.structure;

import com.example.cqsarmory.registry.CQStructureProcessorType;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class PostFoundationProcessor extends StructureProcessor {
    public static final MapCodec<PostFoundationProcessor> CODEC = MapCodec.unit(PostFoundationProcessor::new);

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(
            LevelReader level, BlockPos offset, BlockPos pos,
            StructureTemplate.StructureBlockInfo blockInfo,
            StructureTemplate.StructureBlockInfo relativeBlockInfo,
            StructurePlaceSettings settings) {
        BlockPos postPos = relativeBlockInfo.pos();
        if (blockInfo.pos().getY() == 0 && isPost(relativeBlockInfo.state()) && isInGeneratingChunk(level, postPos)) {
            BlockPos.MutableBlockPos below = postPos.mutable().move(Direction.DOWN);
            while (below.getY() >= level.getMinBuildHeight() && level.getBlockState(below).isAir()) {
                level.getChunk(below).setBlockState(below, relativeBlockInfo.state(), false);
                below.move(Direction.DOWN);
            }
        }
        return relativeBlockInfo;
    }

    private static boolean isPost(BlockState state) {
        return state.hasProperty(RotatedPillarBlock.AXIS) && state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y;
    }

    private static boolean isInGeneratingChunk(LevelReader level, BlockPos pos) {
        return !(level instanceof WorldGenRegion region) || region.getCenter().equals(new ChunkPos(pos));
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return CQStructureProcessorType.POST_FOUNDATION.get();
    }
}
