package com.example.cqsarmory.data.structure;

import com.example.cqsarmory.registry.CQStructureType;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class DwarvenVillageStructure extends Structure {
    public static final MapCodec<DwarvenVillageStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(structure -> structure.startPool),
            StructureTemplatePool.CODEC.fieldOf("building_pool").forGetter(structure -> structure.buildingPool),
            HeightProvider.CODEC.fieldOf("start_height").forGetter(structure -> structure.startHeight)
    ).apply(instance, DwarvenVillageStructure::new));

    private static final int FARM_TRIES = 200;
    private static final int FARM_CHUNK_DISTANCE = 2;
    private static final int BUILDING_TRIES = 120;
    private static final int DOOR_ROTATION_TRIES = 2;
    private static final int MIN_BUILDINGS = 3;
    private static final int MAX_BUILDINGS = 10;
    private static final int MIN_FARM_DISTANCE = 14;
    private static final int MAX_FARM_DISTANCE = 48;
    private static final int FARM_FLOOR_DISTANCE = 24;
    private static final int BUILDING_FLOOR_DISTANCE = 16;
    private static final int COLUMN_SPACING = 4;
    private static final int POST_SPACING = 8;
    // The real floor can lie a block lower than its noise
    private static final int NOISE_POST_LENGTH = DwarvenVillagePiece.MAX_POST_LENGTH - 1;
    // Lava fills open caves below y -54, and a building checks for fluid down to a post's length below its floor
    private static final int LOWEST_FLOOR = -54 + 1 + DwarvenVillagePiece.MAX_POST_LENGTH;

    private final Holder<StructureTemplatePool> startPool;
    private final Holder<StructureTemplatePool> buildingPool;
    private final HeightProvider startHeight;

    public DwarvenVillageStructure(StructureSettings settings, Holder<StructureTemplatePool> startPool,
                                   Holder<StructureTemplatePool> buildingPool, HeightProvider startHeight) {
        super(settings);
        this.startPool = startPool;
        this.buildingPool = buildingPool;
        this.startHeight = startHeight;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        NoiseTerrain terrain = new NoiseTerrain(context.randomState().router());
        return findFarm(context, terrain).flatMap(farm -> {
            List<DwarvenVillagePiece> buildings = scatterBuildings(context, terrain, farm);
            if (buildings.size() < MIN_BUILDINGS) {
                return Optional.empty();
            }
            return Optional.of(new GenerationStub(farm.groundPos(), builder -> {
                builder.addPiece(farm);
                buildings.forEach(builder::addPiece);
            }));
        });
    }

    private Optional<DwarvenVillagePiece> findFarm(GenerationContext context, NoiseTerrain terrain) {
        WorldgenRandom random = context.random();
        StructurePoolElement element = startPool.value().getRandomTemplate(random);
        if (!(element instanceof SinglePoolElement)) {
            return Optional.empty();
        }
        for (int attempt = 0; attempt < FARM_TRIES; attempt++) {
            Rotation rotation = Rotation.getRandom(random);
            int height = startHeight.sample(random, new WorldGenerationContext(context.chunkGenerator(), context.heightAccessor()));
            BoundingBox box = boxOnGround(context, element, rotation, BlockPos.ZERO);
            BlockPos ground = new BlockPos(farmCoordinate(context.chunkPos().x, random) - box.minX(), height, farmCoordinate(context.chunkPos().z, random) - box.minZ());
            if (isInValidBiome(context, ground)) {
                Optional<DwarvenVillagePiece> farm = pieceOnFloor(context, terrain, element, rotation, ground, FARM_FLOOR_DISTANCE)
                        .filter(piece -> isInValidBiome(context, piece.groundPos()));
                if (farm.isPresent()) {
                    return farm;
                }
            }
        }
        return Optional.empty();
    }

    // The farm's lowest coordinate sits on a noise cell 4 or 12 blocks into a chunk. Every chunk the farm stands in can then read
    // all of it and 3 blocks around it, and the farm's columns share their noise samples with other tries.
    private static int farmCoordinate(int startChunk, RandomSource random) {
        return SectionPos.sectionToBlockCoord(startChunk + Mth.nextInt(random, -FARM_CHUNK_DISTANCE, FARM_CHUNK_DISTANCE), random.nextBoolean() ? 4 : 12);
    }

    static boolean isInValidBiome(GenerationContext context, BlockPos pos) {
        return context.validBiome().test(context.biomeSource().getNoiseBiome(
                QuartPos.fromBlock(pos.getX()), QuartPos.fromBlock(pos.getY()), QuartPos.fromBlock(pos.getZ()), context.randomState().sampler()));
    }

    private List<DwarvenVillagePiece> scatterBuildings(GenerationContext context, NoiseTerrain terrain, DwarvenVillagePiece farm) {
        WorldgenRandom random = context.random();
        BlockPos center = farm.getBoundingBox().getCenter().atY(farm.groundPos().getY());
        List<DwarvenVillagePiece> buildings = new ArrayList<>();
        for (int attempt = 0; attempt < BUILDING_TRIES && buildings.size() < MAX_BUILDINGS; attempt++) {
            StructurePoolElement element = buildingPool.value().getRandomTemplate(random);
            if (!(element instanceof SinglePoolElement)) {
                continue;
            }
            float angle = random.nextFloat() * Mth.TWO_PI;
            int distance = Mth.nextInt(random, MIN_FARM_DISTANCE, MAX_FARM_DISTANCE);
            BlockPos spot = center.offset(Math.round(Mth.cos(angle) * distance), 0, Math.round(Mth.sin(angle) * distance));
            rotationsTowards(context, element, center.subtract(spot)).stream()
                    .flatMap(rotation -> pieceOnFloor(context, terrain, element, rotation, spot, BUILDING_FLOOR_DISTANCE).stream())
                    .filter(piece -> piece.keepsGap(farm) && buildings.stream().allMatch(piece::keepsGap))
                    .findFirst()
                    .ifPresent(buildings::add);
        }
        return buildings;
    }

    private static List<Rotation> rotationsTowards(GenerationContext context, StructurePoolElement element, BlockPos direction) {
        StructureTemplateManager templates = context.structureTemplateManager();
        if (DwarvenVillagePiece.doorFacing(templates, element, Rotation.NONE).isEmpty()) {
            return List.of(Rotation.getRandom(context.random()));
        }
        return Arrays.stream(Rotation.values())
                .sorted(Comparator.comparingInt(rotation -> {
                    Direction door = DwarvenVillagePiece.doorFacing(templates, element, rotation).orElseThrow();
                    return -(door.getStepX() * direction.getX() + door.getStepZ() * direction.getZ());
                }))
                .limit(DOOR_ROTATION_TRIES)
                .toList();
    }

    private static BoundingBox boxOnGround(GenerationContext context, StructurePoolElement element, Rotation rotation, BlockPos ground) {
        StructureTemplateManager templates = context.structureTemplateManager();
        return element.getBoundingBox(templates, ground.subtract(DwarvenVillagePiece.groundOffset(templates, element, rotation)), rotation);
    }

    private static Optional<DwarvenVillagePiece> pieceOnFloor(GenerationContext context, NoiseTerrain terrain, StructurePoolElement element,
                                                              Rotation rotation, BlockPos pos, int maxFloorDistance) {
        StructureTemplateManager templates = context.structureTemplateManager();
        Optional<Direction> doorFacing = DwarvenVillagePiece.doorFacing(templates, element, rotation);
        BlockPos middle = boxOnGround(context, element, rotation, pos).getCenter();
        OptionalInt floor = nearestFloor(terrain, doorFacing.isPresent() ? pos : middle.atY(pos.getY()), maxFloorDistance);
        if (floor.isEmpty()) {
            return Optional.empty();
        }
        return IntStream.rangeClosed(floor.getAsInt(), floor.getAsInt() + DwarvenVillagePiece.maxRise(doorFacing))
                .mapToObj(pos::atY)
                .filter(ground -> suitsBuilding(terrain, boxOnGround(context, element, rotation, ground), ground.getY()))
                .findFirst()
                .map(ground -> new DwarvenVillagePiece(templates, element, ground.subtract(DwarvenVillagePiece.groundOffset(templates, element, rotation)),
                        rotation, boxOnGround(context, element, rotation, ground), context.chunkPos()));
    }

    private static OptionalInt nearestFloor(NoiseTerrain terrain, BlockPos pos, int maxDistance) {
        int start = Mth.floorDiv(pos.getY(), NoiseTerrain.CELL_HEIGHT) * NoiseTerrain.CELL_HEIGHT;
        for (int distance = 0; distance <= maxDistance; distance += NoiseTerrain.CELL_HEIGHT) {
            for (int open : new int[]{start - distance, start + distance}) {
                if (terrain.isOpen(pos.getX(), open, pos.getZ()) && !terrain.isOpen(pos.getX(), open - NoiseTerrain.CELL_HEIGHT, pos.getZ())) {
                    int floor = open;
                    while (terrain.isOpen(pos.getX(), floor - 1, pos.getZ())) {
                        floor--;
                    }
                    return floor >= LOWEST_FLOOR ? OptionalInt.of(floor) : OptionalInt.empty();
                }
            }
        }
        return OptionalInt.empty();
    }

    private static boolean suitsBuilding(NoiseTerrain terrain, BoundingBox box, int groundY) {
        BoundingBox dry = box.inflatedBy(DwarvenVillagePiece.FLUID_DISTANCE);
        return columns(box, POST_SPACING).noneMatch(column -> terrain.isOpen(column.getX(), groundY - 1 - NOISE_POST_LENGTH, column.getZ()))
                && !isInRock(terrain, box, groundY)
                && columns(dry, COLUMN_SPACING).noneMatch(column -> terrain.isFlooded(column.getX(), groundY, column.getZ()) || terrain.isFlooded(column.getX(), box.maxY(), column.getZ()));
    }

    private static boolean isInRock(NoiseTerrain terrain, BoundingBox box, int groundY) {
        List<BlockPos> samples = columns(box, COLUMN_SPACING)
                .flatMap(column -> Stream.of(column.atY(groundY), column.atY((groundY + box.maxY()) / 2), column.atY(box.maxY())))
                .toList();
        long inRock = samples.stream().filter(pos -> !terrain.isOpen(pos.getX(), pos.getY(), pos.getZ())).count();
        return inRock > DwarvenVillagePiece.MAX_SHARE_IN_ROCK * samples.size();
    }

    private static Stream<BlockPos> columns(BoundingBox box, int spacing) {
        return coordinates(box.minX(), box.maxX(), spacing).boxed()
                .flatMap(x -> coordinates(box.minZ(), box.maxZ(), spacing).mapToObj(z -> new BlockPos(x, 0, z)));
    }

    private static IntStream coordinates(int min, int max, int spacing) {
        return IntStream.concat(IntStream.iterate(min, coordinate -> coordinate < max, coordinate -> coordinate + spacing), IntStream.of(max));
    }

    /** Chunks beside the village refer to it too, so the roads can bend around it. */
    @Override
    public BoundingBox adjustBoundingBox(BoundingBox box) {
        return super.adjustBoundingBox(box).inflatedBy(DwarvenVillageRoads.AREA_MARGIN);
    }

    @Override
    public StructureType<?> type() {
        return CQStructureType.DWARVEN_VILLAGE.get();
    }
}
