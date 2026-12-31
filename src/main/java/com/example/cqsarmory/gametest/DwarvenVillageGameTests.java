package com.example.cqsarmory.gametest;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.structure.DwarvenVillagePiece;
import com.example.cqsarmory.data.structure.DwarvenVillageRoads;
import com.example.cqsarmory.data.structure.DwarvenVillageStructure;
import com.example.cqsarmory.data.features.UndergroundTemplateFeatureConfiguration;
import com.example.cqsarmory.registry.BiomesRegistry;
import com.example.cqsarmory.registry.CQFeatureRegistry;
import com.example.cqsarmory.registry.EntityDataAttachmentRegistry;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.Pools;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.heightproviders.UniformHeight;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@GameTestHolder(CqsArmory.MODID)
@PrefixGameTestTemplate(false)
public class DwarvenVillageGameTests {
    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void postsReachGround(GameTestHelper helper) {
        fillStone(helper, 0, 20, 3);
        var settings = new StructurePlaceSettings();
        processors(helper, "dwarven_caves_village").value().list().forEach(settings::addProcessor);
        BlockPos origin = helper.absolutePos(new BlockPos(5, 7, 5));
        helper.getLevel().getStructureManager().getOrCreate(CqsArmory.id("dwarven_caves/village/house"))
                .placeInWorld(helper.getLevel(), origin, origin, settings, helper.getLevel().getRandom(), 2);
        helper.assertBlockPresent(Blocks.STRIPPED_SPRUCE_WOOD, new BlockPos(6, 4, 7));
        helper.assertBlockPresent(Blocks.SPRUCE_STAIRS, new BlockPos(8, 7, 7));
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(8, 4, 7));
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void settlesOnDoorFloor(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        place(helper, house(helper));
        assertHousePlaced(helper);
        helper.assertBlockPresent(Blocks.STONE, DOOR.below());
        helper.assertBlockPresent(Blocks.AIR, DOOR);
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void postsFollowSlope(GameTestHelper helper) {
        fillStone(helper, 0, 9, GROUND - 1);
        fillStone(helper, 10, 20, GROUND - 4);
        place(helper, house(helper));
        assertHousePlaced(helper);
        helper.assertBlockPresent(Blocks.STRIPPED_SPRUCE_WOOD, new BlockPos(6, GROUND - 3, 11));
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void keepsRock(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        BlockPos roofEdge = new BlockPos(8, GROUND + 3, 6);
        helper.setBlock(roofEdge, Blocks.STONE);
        place(helper, house(helper));
        assertHousePlaced(helper);
        helper.assertBlockPresent(Blocks.STONE, roofEdge);
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void leavesOutInRock(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        BlockPos.betweenClosed(10, GROUND, 5, 11, GROUND + 4, 12).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        place(helper, house(helper));
        assertHouseLeftOut(helper);
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void leavesOutOverDeepDrop(GameTestHelper helper) {
        fillStone(helper, 0, 9, GROUND - 1);
        fillStone(helper, 10, 20, GROUND - 6);
        place(helper, house(helper));
        assertHouseLeftOut(helper);
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void leavesOutNearLava(GameTestHelper helper) {
        assertFluidDistance(helper, Blocks.LAVA);
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void leavesOutNearWater(GameTestHelper helper) {
        assertFluidDistance(helper, Blocks.WATER);
    }

    private static void assertFluidDistance(GameTestHelper helper, Block fluid) {
        fillStone(helper, 0, 20, GROUND - 1);
        BlockPos twoBlocksAway = new BlockPos(3, GROUND - 1, 8);
        helper.setBlock(twoBlocksAway, fluid);
        place(helper, house(helper));
        assertHouseLeftOut(helper);
        helper.setBlock(twoBlocksAway, Blocks.STONE);
        helper.setBlock(twoBlocksAway.west(), fluid);
        place(helper, house(helper));
        assertHousePlaced(helper);
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void orePileGetsFoundation(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        BlockPos.betweenClosed(5, GROUND - 2, 5, 9, GROUND - 1, 6).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        place(helper, piece(helper, "features/ore_coal", "dwarven_caves_village_ore", new BlockPos(5, GROUND + 1, 5), new ChunkPos(helper.absolutePos(DOOR))));
        helper.assertBlockPresent(Blocks.COAL_ORE, new BlockPos(7, GROUND, 7));
        helper.assertBlockPresent(Blocks.TUFF_BRICKS, new BlockPos(7, GROUND - 1, 6));
        helper.assertBlockPresent(Blocks.TUFF_BRICKS, new BlockPos(7, GROUND - 2, 6));
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void keepsHeightAfterReload(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        DwarvenVillagePiece piece = house(helper);
        BoundingBox box = piece.getBoundingBox();
        int middle = box.minZ() + 4;
        place(helper, piece, new BoundingBox(box.minX(), box.minY() - 9, box.minZ(), box.maxX(), box.maxY() + 9, middle));
        StructurePiece reloaded = reload(helper, piece);
        helper.setBlock(DOOR, Blocks.STONE);
        place(helper, reloaded, new BoundingBox(box.minX(), box.minY() - 9, middle + 1, box.maxX(), box.maxY() + 9, box.maxZ()));
        assertHousePlaced(helper);
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void leavesOutOnTrack(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        BlockPos trackPos = helper.absolutePos(new BlockPos(6, GROUND + 1, 8));
        StructurePoolElement track = element(helper, "minecart_track/minecart_straight", "air_only");
        BoundingBox trackBox = track.getBoundingBox(templates(helper), trackPos, Rotation.NONE);
        withStarts(helper, Map.of(structure(helper, "dwarven_caves_minecart_track"), new PoolElementStructurePiece(
                templates(helper), track, trackPos, 1, Rotation.NONE, trackBox, LiquidSettings.IGNORE_WATERLOGGING)), new ChunkPos(trackPos),
                () -> place(helper, house(helper)));
        assertHouseLeftOut(helper);
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void lowerStartChunkKeepsSpot(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        ChunkPos here = new ChunkPos(helper.absolutePos(DOOR));
        ChunkPos lower = new ChunkPos(here.x - 1, here.z + 2);
        ChunkPos higher = new ChunkPos(here.x + 1, here.z - 2);
        Structure village = structure(helper, "dwarven_village");
        withStarts(helper, Map.of(village, house(helper, lower)), lower, () -> place(helper, house(helper, higher)));
        assertHouseLeftOut(helper);
        withStarts(helper, Map.of(village, house(helper, higher)), higher, () -> place(helper, house(helper, lower)));
        assertHousePlaced(helper);
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void leavesOutAboveOtherVillage(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        ChunkPos here = new ChunkPos(helper.absolutePos(DOOR));
        ChunkPos lower = new ChunkPos(here.x - 1, here.z);
        DwarvenVillagePiece below = piece(helper, "features/ore_coal", "dwarven_caves_village_ore", new BlockPos(6, GROUND - 4, 7), lower);
        withStarts(helper, Map.of(structure(helper, "dwarven_village"), below), lower, () -> place(helper, house(helper)));
        assertHouseLeftOut(helper);
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void leavesOutOverTrack(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        BlockPos trackPos = helper.absolutePos(new BlockPos(6, GROUND - 5, 8));
        StructurePoolElement track = element(helper, "minecart_track/minecart_straight", "air_only");
        withStarts(helper, Map.of(structure(helper, "dwarven_caves_minecart_track"), new PoolElementStructurePiece(templates(helper), track,
                trackPos, 1, Rotation.NONE, track.getBoundingBox(templates(helper), trackPos, Rotation.NONE), LiquidSettings.IGNORE_WATERLOGGING)),
                new ChunkPos(trackPos), () -> place(helper, house(helper)));
        assertHouseLeftOut(helper);
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void leavesOutUnderPillar(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        placeUnderPillar(helper);
        assertHouseLeftOut(helper);
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void leavesOutAroundPillar(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        BlockPos.betweenClosed(8, GROUND, 9, 8, GROUND + 4, 9).forEach(pos -> helper.setBlock(pos, Blocks.OAK_LOG));
        placeUnderPillar(helper);
        assertHouseLeftOut(helper);
        helper.succeed();
    }

    private static void placeUnderPillar(GameTestHelper helper) {
        BlockPos pillarPos = helper.absolutePos(new BlockPos(8, GROUND + 5, 9));
        StructurePoolElement pillar = element(helper, "minecart_track/minecart_pillar_1", "dwarven_caves_minecart_track_pillar");
        withStarts(helper, Map.of(structure(helper, "dwarven_caves_minecart_track"), new PoolElementStructurePiece(templates(helper), pillar,
                pillarPos, 1, Rotation.NONE, pillar.getBoundingBox(templates(helper), pillarPos, Rotation.NONE), LiquidSettings.IGNORE_WATERLOGGING)),
                new ChunkPos(pillarPos), () -> place(helper, house(helper)));
    }

    private static StructurePiece reload(GameTestHelper helper, StructurePiece piece) {
        var context = StructurePieceSerializationContext.fromLevel(helper.getLevel());
        CompoundTag tag = piece.createTag(context);
        return BuiltInRegistries.STRUCTURE_PIECE.get(ResourceLocation.parse(tag.getString("id"))).load(context, tag);
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void roadJoinsDoorAndOrePile(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        layRoads(helper, placed(helper, house(helper)), placed(helper, orePile(helper, 14, 14)));
        Set<BlockPos> road = roadBlocks(helper);
        helper.assertTrue(road.contains(DOOR.below()), "road at the door");
        BoundingBox besideOrePile = new BoundingBox(12, 0, 12, 20, 20, 20);
        helper.assertTrue(walk(road, DOOR.below()).stream().anyMatch(besideOrePile::isInside), "road from the door to the ore pile");
        helper.assertValueEqual(road.stream().map(pos -> helper.getBlockState(pos).getBlock()).collect(Collectors.toSet()),
                Set.of(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.ANDESITE), "road mix");
        road.forEach(pos -> {
            helper.assertBlockPresent(Blocks.STONE, pos.below());
            BlockPos.betweenClosed(pos.above(), pos.above(3)).forEach(above -> helper.assertBlockPresent(Blocks.AIR, above));
        });
        assertHousePlaced(helper);
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void noRoadToLeftOutBuilding(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        BlockPos.betweenClosed(1, GROUND, 15, 5, GROUND + 4, 19).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        DwarvenVillagePiece house = placed(helper, house(helper));
        DwarvenVillagePiece leftOut = placed(helper, orePile(helper, 1, 15));
        layRoads(helper, house, leftOut);
        helper.assertTrue(roadBlocks(helper).isEmpty(), "road with one standing building");
        layRoads(helper, house, leftOut, placed(helper, orePile(helper, 14, 14)));
        helper.assertFalse(roadBlocks(helper).isEmpty(), "no road between standing buildings");
        BoundingBox besideLeftOut = new BoundingBox(0, 0, 13, 7, 20, 20);
        helper.assertTrue(roadBlocks(helper).stream().noneMatch(besideLeftOut::isInside), "road to the left out ore pile");
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void roadUsesGapInWall(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        BlockPos.betweenClosed(10, GROUND, 0, 10, GROUND + 4, 20).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        DwarvenVillagePiece west = placed(helper, orePile(helper, 1, 1));
        DwarvenVillagePiece east = placed(helper, orePile(helper, 14, 1));
        layRoads(helper, west, east);
        helper.assertTrue(roadBlocks(helper).isEmpty(), "road through a wall");
        BlockPos.betweenClosed(10, GROUND, 8, 10, GROUND + 4, 10).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        layRoads(helper, west, east);
        List<Integer> crossings = roadBlocks(helper).stream().filter(pos -> pos.getX() == 10).map(BlockPos::getZ).sorted().toList();
        helper.assertTrue(!crossings.isEmpty() && List.of(8, 9, 10).containsAll(crossings), "road through the gap at " + crossings);
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void roadGoesAroundOwnBuildings(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        DwarvenVillagePiece west = placed(helper, orePile(helper, 1, 1));
        DwarvenVillagePiece house = placed(helper, piece(helper, "village/house", "dwarven_caves_village", new BlockPos(8, GROUND, 0), west.getStartChunk()));
        layRoads(helper, west, house, placed(helper, orePile(helper, 16, 1)));
        BoundingBox insideHouse = new BoundingBox(8, 0, 2, 14, 20, 7);
        helper.assertFalse(roadBlocks(helper).isEmpty(), "no road");
        helper.assertTrue(roadBlocks(helper).stream().noneMatch(insideHouse::isInside), "road under the house");
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void roadKeepsBuiltFloor(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        BlockPos.betweenClosed(10, GROUND - 1, 0, 10, GROUND - 1, 20).forEach(pos -> helper.setBlock(pos, Blocks.POLISHED_TUFF));
        layRoads(helper, placed(helper, orePile(helper, 1, 1)), placed(helper, orePile(helper, 14, 1)));
        BlockPos.betweenClosed(10, GROUND - 1, 0, 10, GROUND - 1, 20).forEach(pos -> helper.assertBlockPresent(Blocks.POLISHED_TUFF, pos));
        helper.assertTrue(roadBlocks(helper).stream().anyMatch(pos -> pos.getX() == 9), "road before the built floor");
        helper.assertTrue(roadBlocks(helper).stream().anyMatch(pos -> pos.getX() == 11), "road after the built floor");
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void roadAvoidsOtherVillagesBuildings(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        ChunkPos here = new ChunkPos(helper.absolutePos(DOOR));
        DwarvenVillagePiece other = placed(helper, piece(helper, "village/house", "dwarven_caves_village", new BlockPos(8, GROUND, 8), new ChunkPos(here.x + 1, here.z)));
        BlockPos.betweenClosed(8, GROUND, 0, 14, GROUND + 4, 20).forEach(pos -> {
            if (pos.getZ() < 8 || pos.getZ() > 15) {
                helper.setBlock(pos, Blocks.STONE);
            }
        });
        DwarvenVillagePiece west = placed(helper, orePile(helper, 1, 8));
        DwarvenVillagePiece east = placed(helper, orePile(helper, 16, 8));
        withStarts(helper, Map.of(structure(helper, "dwarven_village"), other), other.getStartChunk(), () -> layRoads(helper, west, east));
        helper.assertTrue(roadBlocks(helper).isEmpty(), "road under the eaves of another village's house");
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void roadFindsLowerCaveLevel(GameTestHelper helper) {
        fillStone(helper, 0, 20, 2);
        BlockPos.betweenClosed(0, 6, 0, 20, 6, 13).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        for (int step = 1; step <= 3; step++) {
            BlockPos.betweenClosed(0, 6 - step, 13 + step, 5, 6 - step, 13 + step).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        }
        DwarvenVillagePiece upper = placed(helper, orePile(helper, 1, 1));
        DwarvenVillagePiece lower = placed(helper, piece(helper, "village/carrot_farm", "dwarven_caves_village", new BlockPos(11, 1, 3), upper.getStartChunk()));
        helper.assertBlockPresent(Blocks.CARROTS, new BlockPos(12, 4, 4));
        layRoads(helper, upper, lower);
        helper.assertTrue(roadBlocks(helper).contains(new BlockPos(19, 2, 6)), "road to the garden under the ledge");
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void roadsAreLaidOnce(GameTestHelper helper) {
        fillStone(helper, 0, 20, GROUND - 1);
        ServerLevel level = helper.getLevel();
        ChunkPos here = new ChunkPos(helper.absolutePos(DOOR));
        LevelChunk startChunk = level.getChunk(here.x, here.z);
        startVillage(helper, startChunk, placed(helper, orePile(helper, 1, 1)), placed(helper, orePile(helper, 14, 1)));
        DwarvenVillageRoads.onChunkLoad(level, startChunk);
        helper.runAfterDelay(5, () -> {
            Set<BlockPos> road = roadBlocks(helper);
            helper.assertFalse(road.isEmpty(), "no road");
            road.forEach(pos -> helper.setBlock(pos, Blocks.STONE));
            DwarvenVillageRoads.onChunkLoad(level, startChunk);
            helper.runAfterDelay(5, () -> {
                helper.assertTrue(roadBlocks(helper).isEmpty(), "road laid twice");
                clearVillage(startChunk);
                helper.succeed();
            });
        });
    }

    private static void startVillage(GameTestHelper helper, LevelChunk startChunk, DwarvenVillagePiece... buildings) {
        Structure village = structure(helper, "dwarven_village");
        startChunk.setStartForStructure(village, new StructureStart(village, startChunk.getPos(), 0, new PiecesContainer(List.of(buildings))));
    }

    private static void clearVillage(LevelChunk startChunk) {
        startChunk.setAllStarts(Map.of());
        startChunk.setAllReferences(Map.of());
        startChunk.removeData(EntityDataAttachmentRegistry.DWARVEN_VILLAGE_ROADS_LAID);
    }

    private static DwarvenVillagePiece orePile(GameTestHelper helper, int x, int z) {
        return piece(helper, "features/ore_coal", "dwarven_caves_village_ore", new BlockPos(x, GROUND, z), new ChunkPos(helper.absolutePos(DOOR)));
    }

    private static DwarvenVillagePiece placed(GameTestHelper helper, DwarvenVillagePiece building) {
        place(helper, building);
        return building;
    }

    private static void layRoads(GameTestHelper helper, DwarvenVillagePiece... buildings) {
        DwarvenVillageRoads.lay(helper.getLevel(), new StructureStart(structure(helper, "dwarven_village"),
                new ChunkPos(helper.absolutePos(DOOR)), 0, new PiecesContainer(List.of(buildings))));
    }

    private static Set<BlockPos> roadBlocks(GameTestHelper helper) {
        Set<Block> mix = Set.of(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.ANDESITE);
        return BlockPos.betweenClosedStream(0, 1, 0, 20, GROUND + 4, 20)
                .filter(pos -> mix.contains(helper.getBlockState(pos).getBlock()))
                .map(BlockPos::immutable)
                .collect(Collectors.toSet());
    }

    private static Set<BlockPos> walk(Set<BlockPos> road, BlockPos from) {
        Set<BlockPos> walked = new HashSet<>(Set.of(from));
        Deque<BlockPos> open = new ArrayDeque<>(walked);
        while (!open.isEmpty()) {
            BlockPos pos = open.poll();
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                for (int step = -1; step <= 1; step++) {
                    BlockPos next = pos.relative(direction).above(step);
                    if (road.contains(next) && walked.add(next)) {
                        open.add(next);
                    }
                }
            }
        }
        return walked;
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void villagesFollowTheRule(GameTestHelper helper) {
        for (List<DwarvenVillagePiece> village : generateVillages(helper)) {
            BoundingBox farm = village.getFirst().getBoundingBox();
            BlockPos center = farm.getCenter();
            List<DwarvenVillagePiece> buildings = village.subList(1, village.size());
            helper.assertTrue(buildings.size() >= 3 && buildings.size() <= 10, "building count " + buildings.size());
            helper.assertTrue((farm.minX() & 15) >= 3 && (farm.minX() & 15) <= 12, "farm x in chunk " + (farm.minX() & 15));
            helper.assertTrue((farm.minZ() & 15) >= 3 && (farm.minZ() & 15) <= 12, "farm z in chunk " + (farm.minZ() & 15));
            for (DwarvenVillagePiece piece : village) {
                BoundingBox gap = piece.getBoundingBox().inflatedBy(3, 1000, 3);
                helper.assertTrue(village.stream().noneMatch(other -> other != piece && other.getBoundingBox().intersects(gap)),
                        "buildings closer than 3 blocks");
            }
            for (DwarvenVillagePiece building : buildings) {
                BlockPos ground = building.groundPos();
                Vec3 toFarm = Vec3.atLowerCornerOf(center.atY(0).subtract(ground.atY(0)));
                helper.assertTrue(toFarm.length() >= 13 && toFarm.length() <= 49, "distance to farm " + toFarm.length());
                DwarvenVillagePiece.doorFacing(templates(helper), building.getElement(), building.getRotation()).ifPresent(door ->
                        helper.assertTrue(toFarm.dot(Vec3.atLowerCornerOf(door.getNormal())) >= 0, "door faces away from the farm"));
            }
        }
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void villagesDiffer(GameTestHelper helper) {
        List<List<DwarvenVillagePiece>> villages = generateVillages(helper);
        long layouts = villages.stream().map(village -> village.stream().map(piece -> piece.getElement() + " " + piece.getRotation() + " "
                + piece.getPosition().subtract(village.getFirst().getPosition())).toList()).distinct().count();
        helper.assertValueEqual(layouts, (long) villages.size(), "different layouts");
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void emptyPoolGivesNoVillage(GameTestHelper helper) {
        ChunkPos start = generateVillages(helper).getFirst().getFirst().getStartChunk();
        Registry<StructureTemplatePool> pools = helper.getLevel().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        var startPool = pools.getHolderOrThrow(ResourceKey.create(Registries.TEMPLATE_POOL, CqsArmory.id("dwarven_caves/village/start_pool")));
        var emptyPool = pools.getHolderOrThrow(Pools.EMPTY);
        var village = new DwarvenVillageStructure(new Structure.StructureSettings(HolderSet.direct()), startPool, emptyPool,
                UniformHeight.of(VerticalAnchor.aboveBottom(12), VerticalAnchor.absolute(6)));
        helper.assertTrue(village.findGenerationPoint(noiseContext(helper, overworldNoise(helper), start)).isEmpty(), "village without buildings");
        helper.succeed();
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void featureSkipsVillageBuilding(GameTestHelper helper) {
        buildDwarvenCave(helper);
        ChunkPos startChunk = new ChunkPos(helper.absolutePos(DOOR));
        DwarvenVillagePiece house = piece(helper, "village/house", "dwarven_caves_village", new BlockPos(5, 1, 5), startChunk);
        place(helper, house);
        BlockPos roof = new BlockPos(8, 8, 9);
        BlockPos besideWall = new BlockPos(13, 3, 9);
        BlockPos openFloor = new BlockPos(16, 3, 10);
        helper.runAfterDelay(20, () -> {
            withStarts(helper, Map.of(structure(helper, "dwarven_village"), house), startChunk, () -> {
                placeOrePile(helper, roof);
                placeOrePile(helper, besideWall);
                helper.assertBlockNotPresent(Blocks.COAL_ORE, besideWall);
                placeOrePile(helper, openFloor);
            });
            BlockPos.betweenClosed(5, 8, 6, 11, 11, 12).forEach(pos -> helper.assertBlockNotPresent(Blocks.COAL_ORE, pos));
            helper.assertBlockPresent(Blocks.COAL_ORE, openFloor);
            helper.succeed();
        });
    }

    private static void buildDwarvenCave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        fillStone(helper, 0, 20, 2);
        BlockPos.betweenClosed(0, 12, 0, 20, 12, 20).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        FillBiomeCommand.fill(level, helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(20, 12, 20)),
                level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(BiomesRegistry.DWARVEN_CAVES));
    }

    private static void placeOrePile(GameTestHelper helper, BlockPos origin) {
        ServerLevel level = helper.getLevel();
        var config = new UndergroundTemplateFeatureConfiguration(List.of(CqsArmory.id("dwarven_caves/features/ore_coal")), 2);
        CQFeatureRegistry.UNDERGROUND_TEMPLATE.get().place(new FeaturePlaceContext<>(Optional.empty(), level,
                level.getChunkSource().getGenerator(), level.getRandom(), helper.absolutePos(origin), config));
    }

    @GameTest(batch = "dwarven_village", template = "boss_arena")
    public static void skipsOtherPoolElements(GameTestHelper helper) {
        ChunkPos start = generateVillages(helper).getFirst().getFirst().getStartChunk();
        Registry<StructureTemplatePool> pools = helper.getLevel().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        var startPool = pools.getHolderOrThrow(ResourceKey.create(Registries.TEMPLATE_POOL, CqsArmory.id("dwarven_caves/village/start_pool")));
        var houses = StructurePoolElement.list(List.of(
                StructurePoolElement.single("cqs_armory:dwarven_caves/village/house", processors(helper, "dwarven_caves_village"))));
        var listPool = Holder.direct(new StructureTemplatePool(pools.getHolderOrThrow(Pools.EMPTY), List.of(Pair.of(houses, 1)), StructureTemplatePool.Projection.RIGID));
        var village = new DwarvenVillageStructure(new Structure.StructureSettings(HolderSet.direct()), startPool, listPool,
                UniformHeight.of(VerticalAnchor.aboveBottom(12), VerticalAnchor.absolute(6)));
        helper.assertTrue(village.findGenerationPoint(noiseContext(helper, overworldNoise(helper), start)).isEmpty(), "village of list elements");
        helper.succeed();
    }

    /** Ten villages from the overworld's noise. The first piece of each is its farm. */
    private static List<List<DwarvenVillagePiece>> generateVillages(GameTestHelper helper) {
        var structure = (DwarvenVillageStructure) structure(helper, "dwarven_village");
        List<List<DwarvenVillagePiece>> villages = new ArrayList<>();
        RandomState noise = overworldNoise(helper);
        int starts = 0;
        long began = System.nanoTime();
        while (villages.size() < 10 && starts < 2000) {
            ChunkPos chunk = new ChunkPos(starts % 50 * 4, starts / 50 * 4);
            starts++;
            structure.findGenerationPoint(noiseContext(helper, noise, chunk)).ifPresent(stub -> villages.add(
                    stub.getPiecesBuilder().build().pieces().stream().map(DwarvenVillagePiece.class::cast).toList()));
        }
        CqsArmory.LOGGER.info("{} dwarven villages from {} starts, {} ms per start", villages.size(), starts, (System.nanoTime() - began) / 1e6 / starts);
        helper.assertValueEqual(villages.size(), 10, "villages found");
        return villages;
    }

    private static Holder<NoiseGeneratorSettings> overworldSettings(GameTestHelper helper) {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
    }

    private static RandomState overworldNoise(GameTestHelper helper) {
        return RandomState.create(overworldSettings(helper).value(), helper.getLevel().registryAccess().lookupOrThrow(Registries.NOISE), 1);
    }

    private static Structure.GenerationContext noiseContext(GameTestHelper helper, RandomState noise, ChunkPos chunk) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        var biomes = new FixedBiomeSource(registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(BiomesRegistry.DWARVEN_CAVES));
        return new Structure.GenerationContext(registries, new NoiseBasedChunkGenerator(biomes, overworldSettings(helper)), biomes, noise,
                templates(helper), 1, chunk, LevelHeightAccessor.create(-64, 384), biome -> true);
    }

    private static final int GROUND = 7;
    private static final BlockPos DOOR = new BlockPos(8, GROUND, 5);
    private static final BlockPos CHEST = new BlockPos(7, GROUND, 10);

    private static void assertHousePlaced(GameTestHelper helper) {
        helper.assertBlockPresent(Blocks.CHEST, CHEST);
    }

    private static void assertHouseLeftOut(GameTestHelper helper) {
        BlockPos.betweenClosedStream(4, 1, 4, 13, GROUND + 7, 14).forEach(pos -> {
            helper.assertBlockNotPresent(Blocks.CHEST, pos);
            helper.assertBlockNotPresent(Blocks.STRIPPED_SPRUCE_WOOD, pos);
        });
    }

    private static DwarvenVillagePiece house(GameTestHelper helper) {
        return house(helper, new ChunkPos(helper.absolutePos(DOOR)));
    }

    /** A house whose door cell starts 2 blocks above {@link #DOOR}. */
    private static DwarvenVillagePiece house(GameTestHelper helper, ChunkPos startChunk) {
        return piece(helper, "village/house", "dwarven_caves_village", new BlockPos(5, GROUND, 5), startChunk);
    }

    private static DwarvenVillagePiece piece(GameTestHelper helper, String template, String processors, BlockPos pos, ChunkPos startChunk) {
        StructurePoolElement element = element(helper, template, processors);
        BlockPos position = helper.absolutePos(pos);
        return new DwarvenVillagePiece(templates(helper), element, position, Rotation.NONE,
                element.getBoundingBox(templates(helper), position, Rotation.NONE), startChunk);
    }

    private static StructurePoolElement element(GameTestHelper helper, String template, String processors) {
        return StructurePoolElement.single("cqs_armory:dwarven_caves/" + template, processors(helper, processors))
                .apply(StructureTemplatePool.Projection.RIGID);
    }

    private static StructureTemplateManager templates(GameTestHelper helper) {
        return helper.getLevel().getStructureManager();
    }

    private static Structure structure(GameTestHelper helper, String name) {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, CqsArmory.id(name)));
    }

    private static void place(GameTestHelper helper, StructurePiece piece) {
        place(helper, piece, BoundingBox.infinite());
    }

    private static void place(GameTestHelper helper, StructurePiece piece, BoundingBox box) {
        ServerLevel level = helper.getLevel();
        BlockPos center = piece.getBoundingBox().getCenter();
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), box, new ChunkPos(center), center);
    }

    private static void withStarts(GameTestHelper helper, Map<Structure, StructurePiece> pieces, ChunkPos startChunk, Runnable action) {
        ServerLevel level = helper.getLevel();
        List<ChunkPos> chunks = ChunkPos.rangeClosed(new ChunkPos(helper.absolutePos(DOOR)), 2).toList();
        pieces.forEach((structure, piece) -> {
            level.getChunk(startChunk.x, startChunk.z).setStartForStructure(structure,
                    new StructureStart(structure, startChunk, 0, new PiecesContainer(List.of(piece))));
            chunks.forEach(chunk -> level.getChunk(chunk.x, chunk.z).addReferenceForStructure(structure, startChunk.toLong()));
        });
        try {
            action.run();
        } finally {
            level.getChunk(startChunk.x, startChunk.z).setAllStarts(Map.of());
            chunks.forEach(chunk -> level.getChunk(chunk.x, chunk.z).setAllReferences(Map.of()));
        }
    }

    private static Holder<StructureProcessorList> processors(GameTestHelper helper, String name) {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.PROCESSOR_LIST)
                .getHolderOrThrow(ResourceKey.create(Registries.PROCESSOR_LIST, CqsArmory.id(name)));
    }

    private static void fillStone(GameTestHelper helper, int minZ, int maxZ, int topY) {
        BlockPos.betweenClosed(0, 1, minZ, 20, topY, maxZ).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
    }
}
