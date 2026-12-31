package com.example.cqsarmory.data.structure;

import com.example.cqsarmory.registry.CQStructurePieceType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class DwarvenVillagePiece extends PoolElementStructurePiece {
    static final int MAX_POST_LENGTH = 4;
    private static final int MIN_GAP = 3;
    private static final String DOOR_JIGSAW = "cqs_armory:dwarven_caves/house";
    private static final int FLOOR_SEARCH_DISTANCE = 4;
    static final int FLUID_DISTANCE = 2;
    static final double MAX_SHARE_IN_ROCK = 0.03;
    // World generation reads structure starts at most this many chunks from the generating chunk
    private static final int START_READ_DISTANCE = 8;

    private enum Placement { UNSETTLED, SETTLED, LEFT_OUT }

    private final StructureTemplateManager templates;
    private final ChunkPos startChunk;
    private Placement placement = Placement.UNSETTLED;

    public DwarvenVillagePiece(StructureTemplateManager templates, StructurePoolElement element, BlockPos position,
                               Rotation rotation, BoundingBox box, ChunkPos startChunk) {
        super(templates, element, position, element.getGroundLevelDelta(), rotation, box, LiquidSettings.IGNORE_WATERLOGGING);
        this.templates = templates;
        this.startChunk = startChunk;
    }

    public DwarvenVillagePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(context, tag);
        this.templates = context.structureTemplateManager();
        this.startChunk = new ChunkPos(tag.getLong("start_chunk"));
        this.placement = Placement.valueOf(tag.getString("placement"));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putLong("start_chunk", startChunk.toLong());
        tag.putString("placement", placement.name());
    }

    @Override
    public StructurePieceType getType() {
        return CQStructurePieceType.DWARVEN_VILLAGE.get();
    }

    public ChunkPos getStartChunk() {
        return startChunk;
    }

    /** Offset from a piece's position to its jigsaw, or to the middle of its bottom layer when it has none. */
    static BlockPos groundOffset(StructureTemplateManager templates, StructurePoolElement element, Rotation rotation) {
        BoundingBox box = element.getBoundingBox(templates, BlockPos.ZERO, rotation);
        return jigsaw(templates, element, rotation).map(StructureTemplate.StructureBlockInfo::pos)
                .orElse(box.getCenter().atY(box.minY()));
    }

    public static Optional<Direction> doorFacing(StructureTemplateManager templates, StructurePoolElement element, Rotation rotation) {
        return jigsaw(templates, element, rotation)
                .filter(jigsaw -> jigsaw.nbt().getString("name").equals(DOOR_JIGSAW))
                .map(jigsaw -> JigsawBlock.getFrontFacing(jigsaw.state()));
    }

    /** How far ground level may sit above the floor: one step up to a door, or a post's length without a door. */
    static int maxRise(Optional<Direction> doorFacing) {
        return doorFacing.isPresent() ? 1 : MAX_POST_LENGTH;
    }

    private static Optional<StructureTemplate.StructureBlockInfo> jigsaw(StructureTemplateManager templates, StructurePoolElement element, Rotation rotation) {
        return element.getShuffledJigsawBlocks(templates, BlockPos.ZERO, rotation, RandomSource.create()).stream().findFirst();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random,
                            BoundingBox box, ChunkPos chunkPos, BlockPos pos) {
        if (placement == Placement.UNSETTLED) {
            settle(level, chunkPos);
        }
        if (placement == Placement.SETTLED) {
            super.postProcess(level, structureManager, generator, random, box, chunkPos, pos);
        }
    }

    private void settle(WorldGenLevel level, ChunkPos generatingChunk) {
        placement = Placement.LEFT_OUT;
        OptionalInt floor = nearestFloor(level, groundPos());
        if (floor.isPresent()) {
            int maxRise = maxRise(doorFacing(templates, element, rotation));
            for (int rise = 0; rise <= maxRise && placement == Placement.LEFT_OUT; rise++) {
                move(0, floor.getAsInt() + rise - groundY(), 0);
                if (suitsPosition(level, generatingChunk)) {
                    placement = Placement.SETTLED;
                }
            }
        }
        level.getChunk(startChunk.x, startChunk.z, ChunkStatus.STRUCTURE_STARTS).setUnsaved(true);
    }

    private static OptionalInt nearestFloor(WorldGenLevel level, BlockPos pos) {
        for (int distance = 0; distance <= FLOOR_SEARCH_DISTANCE; distance++) {
            for (BlockPos candidate : List.of(pos.below(distance), pos.above(distance))) {
                if (level.isEmptyBlock(candidate) && isRock(level, candidate.below())) {
                    return OptionalInt.of(candidate.getY());
                }
            }
        }
        return OptionalInt.empty();
    }

    private static boolean isRock(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && state.getFluidState().isEmpty();
    }

    private boolean suitsPosition(WorldGenLevel level, ChunkPos generatingChunk) {
        return standsOnGround(level) && !isInRock(level) && !isNearFluid(level) && !overlapsStructure(level, generatingChunk);
    }

    public BlockPos groundPos() {
        return position.offset(groundOffset(templates, element, rotation));
    }

    private int groundY() {
        return groundPos().getY();
    }

    private List<StructureTemplate.StructureBlockInfo> blocks() {
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation);
        return ((SinglePoolElement) element).getTemplate(templates).palettes.stream().limit(1)
                .flatMap(palette -> palette.blocks().stream())
                .map(block -> new StructureTemplate.StructureBlockInfo(
                        StructureTemplate.calculateRelativePosition(settings, block.pos()).offset(position), block.state(), null))
                .toList();
    }

    private boolean standsOnGround(WorldGenLevel level) {
        int groundY = groundY();
        return blocks().stream()
                .filter(block -> block.pos().getY() == position.getY() && !(block.state().getBlock() instanceof StairBlock) && !block.state().isAir())
                .allMatch(support -> BlockPos.betweenClosedStream(support.pos().atY(groundY - 1 - MAX_POST_LENGTH), support.pos().atY(groundY - 1))
                        .anyMatch(pos -> isRock(level, pos)));
    }

    private boolean isInRock(WorldGenLevel level) {
        int groundY = groundY();
        List<BlockPos> building = blocks().stream()
                .filter(block -> block.pos().getY() >= groundY && !block.state().isAir())
                .map(StructureTemplate.StructureBlockInfo::pos)
                .toList();
        long inRock = building.stream().filter(pos -> !level.isEmptyBlock(pos)).count();
        return inRock > MAX_SHARE_IN_ROCK * building.size();
    }

    private boolean isNearFluid(WorldGenLevel level) {
        return BlockPos.betweenClosedStream(
                boundingBox.minX() - FLUID_DISTANCE, groundY() - 1 - MAX_POST_LENGTH, boundingBox.minZ() - FLUID_DISTANCE,
                boundingBox.maxX() + FLUID_DISTANCE, boundingBox.maxY() + FLUID_DISTANCE, boundingBox.maxZ() + FLUID_DISTANCE
        ).anyMatch(pos -> !level.getFluidState(pos).isEmpty());
    }

    private boolean overlapsStructure(WorldGenLevel level, ChunkPos generatingChunk) {
        return startsNear(level, boundingBox.inflatedBy(MIN_GAP), generatingChunk)
                .filter(start -> !(start.getStructure() instanceof DwarvenVillageStructure) || isLower(start.getChunkPos(), startChunk))
                .flatMap(start -> start.getPieces().stream())
                .anyMatch(piece -> piece instanceof DwarvenVillagePiece building ? !keepsGap(building) : touches(level, piece.getBoundingBox()));
    }

    public static boolean isBuildingNear(WorldGenLevel level, BoundingBox box, ChunkPos generatingChunk) {
        return startsNear(level, box, generatingChunk)
                .flatMap(start -> start.getPieces().stream())
                .anyMatch(piece -> piece instanceof DwarvenVillagePiece building && building.placement != Placement.LEFT_OUT
                        && building.boundingBox.inflatedBy(0, FLOOR_SEARCH_DISTANCE, 0).intersects(box));
    }

    boolean isStanding() {
        return placement == Placement.SETTLED;
    }

    private static Stream<StructureStart> startsNear(WorldGenLevel level, BoundingBox box, ChunkPos generatingChunk) {
        return box.intersectingChunks()
                .flatMap(chunk -> level.getChunk(chunk.x, chunk.z).getAllReferences().entrySet().stream())
                .flatMap(references -> references.getValue().longStream().mapToObj(ChunkPos::new)
                        .filter(start -> start.getChessboardDistance(generatingChunk) <= START_READ_DISTANCE)
                        .map(start -> level.getChunk(start.x, start.z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(references.getKey())))
                .filter(Objects::nonNull);
    }

    private static boolean isLower(ChunkPos chunk, ChunkPos other) {
        return chunk.x != other.x ? chunk.x < other.x : chunk.z < other.z;
    }

    /** Tracks and support pillars above grow their own pillars down to the ground. */
    private boolean touches(WorldGenLevel level, BoundingBox other) {
        if (!boundingBox.intersects(other.minX(), other.minZ(), other.maxX(), other.maxZ())) {
            return false;
        }
        return other.intersects(boxWithPosts()) || other.minY() > boundingBox.maxY() && BlockPos.betweenClosedStream(
                Math.max(boundingBox.minX(), other.minX()), 0, Math.max(boundingBox.minZ(), other.minZ()),
                Math.min(boundingBox.maxX(), other.maxX()), 0, Math.min(boundingBox.maxZ(), other.maxZ())
        ).anyMatch(column -> IntStream.range(boundingBox.maxY() + 1, other.minY())
                .noneMatch(y -> level.getBlockState(column.atY(y)).is(BlockTags.BASE_STONE_OVERWORLD)));
    }

    /** Buildings keep their gap seen from above, so none stands over another. */
    boolean keepsGap(DwarvenVillagePiece other) {
        BoundingBox box = other.boundingBox;
        return !boundingBox.intersects(box.minX() - MIN_GAP, box.minZ() - MIN_GAP, box.maxX() + MIN_GAP, box.maxZ() + MIN_GAP);
    }

    private BoundingBox boxWithPosts() {
        return new BoundingBox(boundingBox.minX(), groundY() - MAX_POST_LENGTH, boundingBox.minZ(),
                boundingBox.maxX(), boundingBox.maxY(), boundingBox.maxZ());
    }
}
