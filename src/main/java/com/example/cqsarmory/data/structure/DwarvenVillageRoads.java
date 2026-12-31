package com.example.cqsarmory.data.structure;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.registry.EntityDataAttachmentRegistry;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Roads over the real cave floor between the standing buildings of a village. */
public class DwarvenVillageRoads {
    private static final ResourceKey<StructureProcessorList> PROCESSORS =
            ResourceKey.create(Registries.PROCESSOR_LIST, CqsArmory.id("dwarven_caves_village_road"));
    private static final int CLEARANCE = 3;
    private static final int EDGE_DISTANCE = 2;
    static final int AREA_MARGIN = 8;
    private static final double CLIMB_COST = 2;
    private static final double TIGHT_SIDE_COST = 1;
    private static final double WINDING = 0.3;

    private record Step(BlockPos floor, double cost, Step previous) {
    }

    /** Another cave level can lie over or under a building, so a road must also end near its height. */
    private record Goal(Collection<BlockPos> columns, int groundY, int maxHeightDifference) {
        boolean isReached(BlockPos floor) {
            return columns.contains(floor.atY(0)) && Math.abs(floor.getY() - groundY) <= maxHeightDifference;
        }
    }

    private final ServerLevel level;
    private final BoundingBox area;
    private final RandomSource random;
    private final List<StructureProcessor> processors;
    private final LongSet buildingColumns = new LongOpenHashSet();
    private final Set<BlockPos> doors = new HashSet<>();
    private final Map<BlockPos, Optional<BlockPos>> nextFloors = new HashMap<>();

    private DwarvenVillageRoads(ServerLevel level, StructureStart start) {
        this.level = level;
        this.area = searchArea(start);
        this.random = RandomSource.create(start.getChunkPos().toLong());
        this.processors = level.registryAccess().registryOrThrow(Registries.PROCESSOR_LIST).getOrThrow(PROCESSORS).list();
        Stream<StructureStart> villages = area.intersectingChunks()
                .flatMap(chunk -> level.structureManager().startsForStructure(chunk, DwarvenVillageStructure.class::isInstance).stream());
        Stream.concat(Stream.of(start), villages)
                .distinct()
                .flatMap(DwarvenVillageRoads::standingBuildings)
                .map(DwarvenVillagePiece::getBoundingBox)
                .forEach(box -> BlockPos.betweenClosedStream(box.minX(), 0, box.minZ(), box.maxX(), 0, box.maxZ())
                        .forEach(column -> buildingColumns.add(ChunkPos.asLong(column.getX(), column.getZ()))));
    }

    public static void onChunkLoad(ServerLevel level, ChunkAccess chunk) {
        List<ChunkPos> villages = Stream.concat(villageReferences(chunk), villageStarts(chunk).map(StructureStart::getChunkPos)).distinct().toList();
        if (!villages.isEmpty()) {
            // Laying roads inside the event would hold up the chunk's own load
            level.getServer().tell(new TickTask(level.getServer().getTickCount(), () -> villages.forEach(start -> layWhenGenerated(level, start))));
        }
    }

    public static void layWhenGenerated(ServerLevel level, ChunkPos startPos) {
        loadedChunk(level, startPos).filter(startChunk -> !startChunk.hasData(EntityDataAttachmentRegistry.DWARVEN_VILLAGE_ROADS_LAID))
                .ifPresent(startChunk -> villageStarts(startChunk).filter(start -> isGenerated(level, start)).forEach(start -> {
                    startChunk.setData(EntityDataAttachmentRegistry.DWARVEN_VILLAGE_ROADS_LAID, true);
                    lay(level, start);
                }));
    }

    public static void lay(ServerLevel level, StructureStart start) {
        new DwarvenVillageRoads(level, start).join(standingBuildings(start).toList());
    }

    private static Optional<LevelChunk> loadedChunk(ServerLevel level, ChunkPos pos) {
        return Optional.ofNullable(level.getChunkSource().getChunkNow(pos.x, pos.z));
    }

    private static boolean isGenerated(ServerLevel level, StructureStart start) {
        return searchArea(start).intersectingChunks().allMatch(pos -> loadedChunk(level, pos).isPresent());
    }

    private static BoundingBox searchArea(StructureStart start) {
        BoundingBox box = start.getBoundingBox();
        BlockPos low = new ChunkPos(new BlockPos(box.minX(), 0, box.minZ())).getWorldPosition();
        BlockPos high = new ChunkPos(new BlockPos(box.maxX(), 0, box.maxZ())).getBlockAt(15, 0, 15);
        return BoundingBox.fromCorners(low, high);
    }

    private static Stream<ChunkPos> villageReferences(ChunkAccess chunk) {
        return chunk.getAllReferences().entrySet().stream()
                .filter(references -> references.getKey() instanceof DwarvenVillageStructure)
                .flatMap(references -> references.getValue().longStream().mapToObj(ChunkPos::new));
    }

    private static Stream<StructureStart> villageStarts(ChunkAccess chunk) {
        return chunk.getAllStarts().values().stream().filter(start -> start.isValid() && start.getStructure() instanceof DwarvenVillageStructure);
    }

    private static Stream<DwarvenVillagePiece> standingBuildings(StructureStart start) {
        return start.getPieces().stream()
                .filter(DwarvenVillagePiece.class::isInstance)
                .map(DwarvenVillagePiece.class::cast)
                .filter(DwarvenVillagePiece::isStanding);
    }

    private void join(List<DwarvenVillagePiece> buildings) {
        List<Goal> goals = new ArrayList<>(buildings.stream().map(this::goal).toList());
        while (goals.size() > 1) {
            layRoads(goals.removeFirst(), goals);
        }
    }

    private Goal goal(DwarvenVillagePiece building) {
        Optional<Direction> doorFacing = DwarvenVillagePiece.doorFacing(level.getStructureManager(), building.getElement(), building.getRotation());
        BlockPos ground = building.groundPos();
        int maxHeightDifference = DwarvenVillagePiece.maxRise(doorFacing) + 1;
        if (doorFacing.isEmpty()) {
            return new Goal(edge(building.getBoundingBox()), ground.getY(), maxHeightDifference);
        }
        doors.add(ground.atY(0));
        return new Goal(Set.of(ground.atY(0)), ground.getY(), maxHeightDifference);
    }

    private static Set<BlockPos> edge(BoundingBox box) {
        BoundingBox outside = box.inflatedBy(EDGE_DISTANCE);
        Set<BlockPos> edge = new HashSet<>();
        for (int x = outside.minX(); x <= outside.maxX(); x++) {
            for (int z = outside.minZ(); z <= outside.maxZ(); z++) {
                if (x == outside.minX() || x == outside.maxX() || z == outside.minZ() || z == outside.maxZ()) {
                    edge.add(new BlockPos(x, 0, z));
                }
            }
        }
        return edge;
    }

    /** Searches outward from a building, lays a road from each goal it reaches and removes that goal. */
    private void layRoads(Goal from, List<Goal> goals) {
        PriorityQueue<Step> open = new PriorityQueue<>(Comparator.comparingDouble(Step::cost));
        Map<BlockPos, Double> costs = new HashMap<>();
        for (BlockPos column : from.columns) {
            if (!isBlocked(column)) {
                nearestFloor(column.atY(from.groundY), from.maxHeightDifference).ifPresent(floor -> {
                    costs.put(floor, 0.0);
                    open.add(new Step(floor, 0, null));
                });
            }
        }
        while (!open.isEmpty() && !goals.isEmpty()) {
            Step step = open.poll();
            if (step.cost > costs.get(step.floor)) {
                continue;
            }
            for (Iterator<Goal> iterator = goals.iterator(); iterator.hasNext(); ) {
                if (iterator.next().isReached(step.floor)) {
                    iterator.remove();
                    layRoad(step);
                }
            }
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos next = step.floor.relative(direction);
                if (isBlocked(next)) {
                    continue;
                }
                nextFloor(next).ifPresent(floor -> {
                    double cost = step.cost + stepCost(step.floor, floor);
                    if (cost < costs.getOrDefault(floor, Double.MAX_VALUE)) {
                        costs.put(floor, cost);
                        open.add(new Step(floor, cost, step));
                    }
                });
            }
        }
    }

    private boolean isBlocked(BlockPos pos) {
        return isInBuilding(pos) && !doors.contains(pos.atY(0));
    }

    private boolean isInBuilding(BlockPos pos) {
        return buildingColumns.contains(ChunkPos.asLong(pos.getX(), pos.getZ()));
    }

    private boolean isBesideDoor(BlockPos pos) {
        return doors.stream().anyMatch(door -> Math.abs(door.getX() - pos.getX()) <= 1 && Math.abs(door.getZ() - pos.getZ()) <= 1);
    }

    private double stepCost(BlockPos from, BlockPos to) {
        int tightSides = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos side = to.relative(direction);
            if (isInBuilding(side) || nextFloor(side).isEmpty()) {
                tightSides++;
            }
        }
        return 1 + CLIMB_COST * Math.abs(to.getY() - from.getY()) + TIGHT_SIDE_COST * tightSides + WINDING * random.nextDouble();
    }

    /** The air above the floor at most 1 block up or down from the position. */
    private Optional<BlockPos> nextFloor(BlockPos pos) {
        return nextFloors.computeIfAbsent(pos, key -> nearestFloor(key, 1));
    }

    private Optional<BlockPos> nearestFloor(BlockPos pos, int maxDistance) {
        for (int distance = 0; distance <= maxDistance; distance++) {
            for (BlockPos floor : List.of(pos.below(distance), pos.above(distance))) {
                if (isFloor(floor)) {
                    return Optional.of(floor);
                }
            }
        }
        return Optional.empty();
    }

    private boolean isFloor(BlockPos pos) {
        return area.intersects(pos.getX(), pos.getZ(), pos.getX(), pos.getZ())
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                && IntStream.range(0, CLEARANCE).allMatch(up -> level.isEmptyBlock(pos.above(up)));
    }

    private void layRoad(Step end) {
        for (Step step = end; step != null; step = step.previous) {
            for (BlockPos pos : BlockPos.betweenClosed(step.floor.offset(-1, 0, -1), step.floor.offset(1, 0, 1))) {
                if (!isInBuilding(pos) || isBesideDoor(pos)) {
                    nextFloor(pos.immutable()).map(BlockPos::below).filter(this::isCaveFloor)
                            .ifPresent(road -> level.setBlock(road, roadBlock(road), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
                }
            }
        }
    }

    private boolean isCaveFloor(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Tags.Blocks.ORES);
    }

    private BlockState roadBlock(BlockPos pos) {
        var block = new StructureTemplate.StructureBlockInfo(pos, Blocks.COBBLESTONE.defaultBlockState(), null);
        for (StructureProcessor processor : processors) {
            block = processor.process(level, pos, pos, block, block, new StructurePlaceSettings(), null);
        }
        return block.state();
    }
}
