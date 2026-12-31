package com.example.cqsarmory.data.structure;

import it.unimi.dsi.fastutil.longs.Long2DoubleMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseRouter;

import java.util.HashMap;
import java.util.Map;

/** Underground terrain before its chunks exist, without carvers. */
class NoiseTerrain {
    static final int CELL_WIDTH = 4;
    static final int CELL_HEIGHT = 8;
    // The value above which deep aquifers hold fluid
    private static final double FLOODED = 0.4;

    private final DensityFunction density;
    private final DensityFunction floodedness;
    private final Long2DoubleMap cellCorners = new Long2DoubleOpenHashMap();

    NoiseTerrain(NoiseRouter router) {
        Map<DensityFunction, DensityFunction> cached = new HashMap<>();
        this.density = router.finalDensity().mapAll(function ->
                function instanceof DensityFunctions.MarkerOrMarked marker ? cached.computeIfAbsent(marker, key -> cacheColumns(marker)) : function);
        this.floodedness = router.fluidLevelFloodednessNoise();
    }

    boolean isOpen(int x, int y, int z) {
        int cellX = Mth.floorDiv(x, CELL_WIDTH) * CELL_WIDTH;
        int cellY = Mth.floorDiv(y, CELL_HEIGHT) * CELL_HEIGHT;
        int cellZ = Mth.floorDiv(z, CELL_WIDTH) * CELL_WIDTH;
        // On a cell's face both corners are the same point
        int nextX = x == cellX ? cellX : cellX + CELL_WIDTH;
        int nextY = y == cellY ? cellY : cellY + CELL_HEIGHT;
        int nextZ = z == cellZ ? cellZ : cellZ + CELL_WIDTH;
        return Mth.lerp3((x - cellX) / (double) CELL_WIDTH, (y - cellY) / (double) CELL_HEIGHT, (z - cellZ) / (double) CELL_WIDTH,
                corner(cellX, cellY, cellZ), corner(nextX, cellY, cellZ), corner(cellX, nextY, cellZ), corner(nextX, nextY, cellZ),
                corner(cellX, cellY, nextZ), corner(nextX, cellY, nextZ), corner(cellX, nextY, nextZ), corner(nextX, nextY, nextZ)) <= 0;
    }

    boolean isFlooded(int x, int y, int z) {
        return floodedness.compute(new DensityFunction.SinglePointContext(x, y, z)) > FLOODED;
    }

    private static DensityFunction cacheColumns(DensityFunctions.MarkerOrMarked marker) {
        StringRepresentable type = marker.type();
        boolean isSameInColumn = type.getSerializedName().equals("flat_cache") || type.getSerializedName().equals("cache_2d");
        return isSameInColumn ? new ColumnCache(marker.wrapped(), new Long2DoubleOpenHashMap()) : marker.wrapped();
    }

    private record ColumnCache(DensityFunction wrapped, Long2DoubleMap values) implements DensityFunction.SimpleFunction {
        @Override
        public double compute(FunctionContext context) {
            return values.computeIfAbsent(ChunkPos.asLong(context.blockX(), context.blockZ()), key -> wrapped.compute(context));
        }

        @Override
        public double minValue() {
            return wrapped.minValue();
        }

        @Override
        public double maxValue() {
            return wrapped.maxValue();
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return wrapped.codec();
        }
    }

    private double corner(int x, int y, int z) {
        return cellCorners.computeIfAbsent(BlockPos.asLong(x, y, z), key -> density.compute(new DensityFunction.SinglePointContext(x, y, z)));
    }
}
