package de.teamlapen.vampirism.common.world.blocks;

import com.google.common.collect.ImmutableMap;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.teamlapen.faction.common.util.ShapeUtil;
import de.teamlapen.vampirism.common.core.ModBlockEntities;
import de.teamlapen.vampirism.common.core.ModStats;
import de.teamlapen.vampirism.common.world.blockentity.CoffinBlockEntity;
import de.teamlapen.faction.common.world.blocks.base.BaseContainerBlock;
import de.teamlapen.vampirism.common.world.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.misc.mixin.accessor.EntityAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.apache.commons.lang3.ArrayUtils;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public class CoffinBlock extends BaseContainerBlock {
    
    public static final MapCodec<CoffinBlock> CODEC = RecordCodecBuilder.mapCodec(inst ->
            inst.group(
                    DyeColor.CODEC.fieldOf("color").forGetter(b -> b.color),
                    propertiesCodec()
            ).apply(inst, CoffinBlock::new)
    );

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<CoffinPart> PART = EnumProperty.create("part", CoffinPart.class);
    public static final BooleanProperty CLOSED = BooleanProperty.create("closed");
    public static final BooleanProperty VERTICAL = BooleanProperty.create("vertical");
    
    private static final ShapeTable SHAPES = new ShapeTable();
    
    public CoffinBlock(Properties properties, DyeColor color) {
        this(color, properties);
    }

    public static boolean isOccupied(BlockGetter world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof CoffinBlock && state.getValue(BedBlock.OCCUPIED);
    }

    public static boolean isClosed(BlockGetter world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof CoffinBlock && state.getValue(CLOSED);
    }

    public static boolean isHead(BlockGetter world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof CoffinBlock && state.getValue(PART) == CoffinPart.HEAD;
    }

    /**
     * @return whether this is the part of the coffin that is the point of interest for villager homes: the head of horizontal coffins and the foot of vertical coffins (which can be reached from the ground)
     */
    public static boolean isHomePart(BlockState state) {
        return state.getBlock() instanceof CoffinBlock && state.getValue(PART) == (state.getValue(VERTICAL) ? CoffinPart.FOOT : CoffinPart.HEAD);
    }

    private static Direction getDirectionToOther(CoffinPart type, Direction facing) {
        return type == CoffinPart.FOOT ? facing : facing.getOpposite();
    }

    private final DyeColor color;

    public CoffinBlock(DyeColor color, Properties properties) {
        super(properties);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BedBlock.OCCUPIED, Boolean.FALSE).setValue(PART, CoffinPart.FOOT).setValue(FACING, Direction.NORTH).setValue(CLOSED, false).setValue(VERTICAL, false));
        this.color = color;
    }

    @Override
    public Direction getBedDirection(BlockState state, LevelReader world, BlockPos pos) {
        return state.getValue(FACING);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction enumfacing = context.getHorizontalDirection();
        boolean vertical = context.getClickedFace().getAxis() != Direction.Axis.Y;
        BlockPos blockpos = context.getClickedPos();
        BlockPos blockpos1 = blockpos.relative(vertical ? Direction.UP : enumfacing);
        return context.getLevel().getBlockState(blockpos1).canBeReplaced(context) ? this.defaultBlockState().setValue(FACING, enumfacing).setValue(VERTICAL, vertical) : null;
    }

    @Override
    protected boolean isPathfindable(BlockState p_60475_, PathComputationType p_60478_) {
        return false;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
        return SHAPES.getShape(state.getValue(PART), state.getValue(CLOSED), state.getValue(VERTICAL), state.getValue(FACING));
    }

    @Override
    public boolean isBed(BlockState state, BlockGetter world, BlockPos pos, LivingEntity sleeper) {
        return !state.getValue(CLOSED) || state.getValue(BedBlock.OCCUPIED);
    }

    /**
     * NeoForge's default returns empty for every block that is not a {@link BedBlock}, so without this the respawn point set by {@link de.teamlapen.vampirism.common.world.entity.player.ModPlayerEventHandler#checkVampireCanSleep} is never usable.
     */
    @Override
    public Optional<ServerPlayer.RespawnPosAngle> getRespawnPosition(BlockState state, EntityType<?> type, LevelReader levelReader, BlockPos pos, float orientation) {
        if (levelReader instanceof Level level && !level.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, pos).canSetSpawn(level)) {
            return Optional.empty();
        }
        return findStandUpPosition(type, levelReader, pos, orientation).map(standUpPos -> ServerPlayer.RespawnPosAngle.of(standUpPos, pos, 0.0F));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CoffinBlockEntity(pos, state, this.color);
    }

    @Override
    public BlockState playerWillDestroy(Level worldIn, BlockPos pos, BlockState state, Player player) {
        //If in creative mode, also destroy the head block. Otherwise, it will be destroyed due to updateShape and an item will drop
        if (!worldIn.isClientSide() && player.isCreative()) {
            CoffinPart part = state.getValue(PART);
            if (part == CoffinPart.FOOT) {
                BlockPos blockpos = getOtherPos(pos, state);
                BlockState blockstate = worldIn.getBlockState(blockpos);
                if (blockstate.getBlock() == this && blockstate.getValue(PART) == CoffinPart.HEAD) {
                    worldIn.setBlock(blockpos, Blocks.AIR.defaultBlockState(), 35);
                    worldIn.levelEvent(player, 2001, blockpos, Block.getId(blockstate));
                }
            }
        }

        return super.playerWillDestroy(worldIn, pos, state, player);
    }

    @Override
    public void setPlacedBy(Level worldIn, BlockPos pos, BlockState state, @Nullable LivingEntity entity, ItemStack itemStack) {
        super.setPlacedBy(worldIn, pos, state, entity, itemStack);
        if (!worldIn.isClientSide()) {
            BlockPos blockpos = getOtherPos(pos, state);
            worldIn.setBlockAndUpdate(blockpos, state.setValue(PART, CoffinPart.HEAD));
            state.updateNeighbourShapes(worldIn, pos, 3);
        }
    }

    @Override
    public BlockState updateShape(BlockState stateIn, LevelReader worldIn, ScheduledTickAccess tickAccess, BlockPos currentPos, Direction facing, BlockPos facingPos, BlockState facingState, RandomSource random) {
        if (facing == getDirectionToOther(stateIn.getValue(PART), stateIn.getValue(VERTICAL) ? Direction.UP : stateIn.getValue(FACING))) {
            return facingState.getBlock() == this && facingState.getValue(PART) != stateIn.getValue(PART) ? stateIn.setValue(BedBlock.OCCUPIED, facingState.getValue(BedBlock.OCCUPIED)) : Blocks.AIR.defaultBlockState();
        } else {
            return super.updateShape(stateIn, worldIn, tickAccess, currentPos, facing, facingPos, facingState, random);
        }
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level worldIn, BlockPos pos, Player player, BlockHitResult hit) {

        if (worldIn.isClientSide()) {
            return InteractionResult.SUCCESS;
        } else {
            if (state.getValue(PART) != CoffinPart.HEAD) {
                pos = getOtherPos(pos, state);
                state = worldIn.getBlockState(pos);
                if (!state.is(this)) {
                    return InteractionResult.CONSUME;
                }
            }
            player.awardStat(ModStats.INTERACT_WITH_COFFIN.get());
            if (player.isShiftKeyDown() && !state.getValue(BedBlock.OCCUPIED)) {
                worldIn.setBlock(pos, state.setValue(CLOSED, !state.getValue(CLOSED)), 3);
                BlockPos otherPos = getOtherPos(pos, state);
                worldIn.setBlock(otherPos, worldIn.getBlockState(otherPos).setValue(CLOSED, !state.getValue(CLOSED)), 3);
                return InteractionResult.CONSUME;
            } else if (VampirePlayer.get(player).getLevel() == 0) {
                player.sendOverlayMessage(Component.translatable("message.vampirism.coffin.cant_use"));
                return InteractionResult.CONSUME;
            } else if (state.getValue(BedBlock.OCCUPIED)) {
                player.sendOverlayMessage(Component.translatable("message.vampirism.coffin.occupied"));
                return InteractionResult.CONSUME;
            } else if (state.getValue(CLOSED)) {
                player.sendOverlayMessage(Component.translatable("message.vampirism.coffin.closed"));
                return InteractionResult.CONSUME;
            }

            BedRule bedrule = worldIn.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, pos);
            if (bedrule.explodes()) {
                worldIn.removeBlock(pos, false);
                BlockPos blockpos = pos.relative(state.getValue(VERTICAL) ? Direction.DOWN : state.getValue(FACING).getOpposite());
                if (worldIn.getBlockState(blockpos).is(this)) {
                    worldIn.removeBlock(blockpos, false);
                }
                Vec3 vec3 = pos.getCenter();
                worldIn.explode(null, worldIn.damageSources().badRespawnPointExplosion(vec3), null, vec3, 5.0F, true, Level.ExplosionInteraction.BLOCK);
                return InteractionResult.CONSUME;
            } else if (state.getValue(BedBlock.OCCUPIED)) {
                player.sendOverlayMessage(Component.translatable("message.vampirism.coffin.occupied"));
                return InteractionResult.CONSUME;
            } else {
                final BlockPos finalPos = pos;
                BlockState finalState = state;
                player.startSleepInBed(pos).ifLeft(sleepResult -> {
                    if (sleepResult.message() != null) {
                        player.sendOverlayMessage(sleepResult.message());
                    }
                }).ifRight(u -> setCoffinSleepPosition(player, finalPos, finalState));
                return InteractionResult.CONSUME;
            }
        }
    }

    public static void setCoffinSleepPosition(LivingEntity player, BlockPos blockPos, BlockState state) {
        if (state.getValue(VERTICAL)) {
            player.setPose(Pose.STANDING);
            double x;
            double z;
            switch (state.getValue(FACING)) {
                case NORTH -> {
                    x = 0.5;
                    z = 0.3;
                    player.yBodyRot = player.yHeadRot = 0;
                }
                case EAST -> {
                    x = 0.7;
                    z = 0.5;
                    player.yBodyRot = player.yHeadRot = 90;
                }
                case SOUTH -> {
                    x = 0.5;
                    z = 0.7;
                    player.yBodyRot = player.yHeadRot = 180;
                }
                case WEST -> {
                    x = 0.3;
                    z = 0.5;
                    player.yBodyRot = player.yHeadRot = 270;
                }
                default -> {
                    return;
                }
            }
            player.setPos(blockPos.getX() + x, blockPos.getY() - 1.13, blockPos.getZ() + z);
            player.setBoundingBox(new AABB(blockPos.getX() + x - 0.2, blockPos.getY() - 0.8, blockPos.getZ() + z - 0.2, blockPos.getX() + x + 0.2, blockPos.getY() + 0.4, blockPos.getZ() + z + 0.2));
        } else {
            player.setPos(blockPos.getX() + 0.5D, blockPos.getY(), blockPos.getZ() + 0.5D);
            player.setBoundingBox(((EntityAccessor) player).getDimensions().makeBoundingBox(blockPos.getX() + 0.5D, blockPos.getY() + 0.2D, blockPos.getZ() + 0.5D).deflate(0.3));
        }
    }

    public BlockPos getOtherPos(BlockPos pos, BlockState state) {
        if (state.getValue(VERTICAL)) {
            if (state.getValue(PART) == CoffinPart.FOOT) {
                return pos.above();
            } else {
                return pos.below();
            }
        } else {
            if (state.getValue(PART) == CoffinPart.FOOT) {
                return pos.relative(state.getValue(FACING));
            } else {
                return pos.relative(state.getValue(FACING).getOpposite());
            }
        }
    }

    @Override
    public void setBedOccupied(BlockState state, Level world, BlockPos pos, LivingEntity sleeper, boolean occupied) {
        super.setBedOccupied(state, world, pos, sleeper, occupied);
        world.setBlock(pos, world.getBlockState(pos).setValue(CLOSED, occupied), 3);
    }

    public static Optional<Vec3> findStandUpPosition(EntityType<?> entityType, CollisionGetter collisionGetter, BlockPos pos, float yRot) {
        BlockState state = collisionGetter.getBlockState(pos);
        Direction facing = state.getValue(FACING);

        if (state.getValue(VERTICAL)) {
            return findStandUpPositionVertical(entityType, collisionGetter, pos, facing, yRot);
        } else {
            return findStandUpPositionHorizontal(entityType, collisionGetter, pos, facing, yRot);
        }
    }

    private static Optional<Vec3> findStandUpPositionHorizontal(EntityType<?> entityType, CollisionGetter collisionGetter, BlockPos pos, Direction facing, float yRot) {
        Direction clockwise = facing.getClockWise();
        Direction bestDir = clockwise.isFacingAngle(yRot) ? clockwise.getOpposite() : clockwise;
        int[][] offsets = coffinStandUpOffsets(facing, bestDir);
        Optional<Vec3> optional = findStandUpPositionAtOffset(entityType, collisionGetter, pos, offsets, true);
        return optional.isPresent() ? optional : findStandUpPositionAtOffset(entityType, collisionGetter, pos, offsets, false);
    }

    /**
     * The head of a vertical coffin is the upper block, so positions next to it have no floor. Search around the foot block instead, starting in front of the opening.
     */
    private static Optional<Vec3> findStandUpPositionVertical(EntityType<?> entityType, CollisionGetter collisionGetter, BlockPos pos, Direction facing, float yRot) {
        BlockState state = collisionGetter.getBlockState(pos);
        BlockPos footPos = state.getValue(PART) == CoffinPart.HEAD ? pos.below() : pos;
        Direction clockwise = facing.getClockWise();
        Direction bestDir = clockwise.isFacingAngle(yRot) ? clockwise.getOpposite() : clockwise;
        int[][] offsets = verticalCoffinStandUpOffsets(facing.getOpposite(), bestDir);
        for (BlockPos searchPos : new BlockPos[]{footPos, footPos.above()}) {
            Optional<Vec3> optional = findStandUpPositionAtOffset(entityType, collisionGetter, searchPos, offsets, true);
            if (optional.isPresent()) return optional;
        }
        for (BlockPos searchPos : new BlockPos[]{footPos, footPos.above()}) {
            Optional<Vec3> optional = findStandUpPositionAtOffset(entityType, collisionGetter, searchPos, offsets, false);
            if (optional.isPresent()) return optional;
        }
        return Optional.empty();
    }

    private static int[][] verticalCoffinStandUpOffsets(Direction front, Direction side) {
        return new int[][]{
                {front.getStepX(), front.getStepZ()},
                {front.getStepX() + side.getStepX(), front.getStepZ() + side.getStepZ()},
                {front.getStepX() - side.getStepX(), front.getStepZ() - side.getStepZ()},
                {side.getStepX(), side.getStepZ()},
                {-side.getStepX(), -side.getStepZ()},
                {-front.getStepX() + side.getStepX(), -front.getStepZ() + side.getStepZ()},
                {-front.getStepX() - side.getStepX(), -front.getStepZ() - side.getStepZ()},
                {-front.getStepX(), -front.getStepZ()}
        };
    }

    private static Optional<Vec3> findStandUpPositionAtOffset(EntityType<?> entityType, CollisionGetter collisionGetter, BlockPos pos, int[][] offsets, boolean simulate) {
        for (int[] offset : offsets) {
            BlockPos.MutableBlockPos offsetPos = pos.mutable().move(offset[0], 0, offset[1]);
            Vec3 safeLocation = DismountHelper.findSafeDismountLocation(entityType, collisionGetter, offsetPos, simulate);
            if (safeLocation != null) {
                return Optional.of(safeLocation);
            }
        }
        return Optional.empty();
    }

    private static int[][] coffinStandUpOffsets(Direction firstDir, Direction secondDir) {
        return ArrayUtils.addAll(coffinSurroundStandUpOffsets(firstDir, secondDir), coffinAboveStandUpOffsets(firstDir));
    }

    private static int[][] coffinSurroundStandUpOffsets(Direction firstDir, Direction secondDir) {
        return new int[][]{
                {secondDir.getStepX(), secondDir.getStepZ()},
                {secondDir.getStepX() - firstDir.getStepX(), secondDir.getStepZ() - firstDir.getStepZ()},
                {secondDir.getStepX() - firstDir.getStepX() * 2, secondDir.getStepZ() - firstDir.getStepZ() * 2},
                {-firstDir.getStepX() * 2, -firstDir.getStepZ() * 2},
                {-secondDir.getStepX() - firstDir.getStepX() * 2, -secondDir.getStepZ() - firstDir.getStepZ() * 2},
                {-secondDir.getStepX() - firstDir.getStepX(), -secondDir.getStepZ() - firstDir.getStepZ()},
                {-secondDir.getStepX(), -secondDir.getStepZ()},
                {-secondDir.getStepX() + firstDir.getStepX(), -secondDir.getStepZ() + firstDir.getStepZ()},
                {firstDir.getStepX(), firstDir.getStepZ()},
                {secondDir.getStepX() + firstDir.getStepX(), secondDir.getStepZ() + firstDir.getStepZ()}
        };
    }

    private static int[][] coffinAboveStandUpOffsets(Direction dir) {
        return new int[][]{{0, 0}, {-dir.getStepX(), -dir.getStepZ()}};
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BedBlock.OCCUPIED, PART, CLOSED, VERTICAL);
    }

    public DyeColor getColor() {
        return color;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntity) {
        return state.getValue(PART) == CoffinPart.HEAD ? createTickerHelper(blockEntity, ModBlockEntities.COFFIN.get(), CoffinBlockEntity::clientTickHead) : null;
    }

    public enum CoffinPart implements StringRepresentable {
        HEAD("head"),
        FOOT("foot");

        private final String name;

        CoffinPart(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return this.name;
        }

        public String toString() {
            return this.name;
        }
    }

    public static class ShapeTable {

        private final VoxelShape[][][][] shapes;

        public ShapeTable() {
            this.shapes = buildShapes();
        }

        public VoxelShape getShape(CoffinPart part, boolean closed, boolean vertical, Direction facing) {
            return shapes[part.ordinal()][closed ? 1 : 0][vertical ? 1 : 0][facing.get2DDataValue()];
        }

        private VoxelShape[][][] [] buildShapes() {
            VoxelShape bodyShape = Stream.of(
                    Block.box(0, 0, 0, 16, 3, 32),
                    Block.box(0, 3, 0, 16, 9, 2),
                    Block.box(0, 3, 30, 16, 9, 32),
                    Block.box(0, 3, 2, 2, 9, 30),
                    Block.box(14, 3, 2, 16, 9, 30)
            ).reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).get();
            VoxelShape lidShape = Block.box(0, 9, 0, 16, 11, 32);

            VoxelShape head = Shapes.join(bodyShape, Shapes.box(0, 0, 0, 1, 1, 1), BooleanOp.AND);
            VoxelShape foot = Shapes.join(bodyShape, Shapes.box(0, 0, 1, 1, 1, 2), BooleanOp.AND).move(0, 0, -1);
            VoxelShape lidHead = Shapes.join(lidShape, Shapes.box(0, 0, 0, 1, 1, 1), BooleanOp.AND);
            VoxelShape lidFoot = Shapes.join(lidShape, Shapes.box(0, 0, 1, 1, 1, 2), BooleanOp.AND).move(0, 0, -1);

            VoxelShape[][][][] shapes = new VoxelShape[2][][][];
            shapes[CoffinPart.HEAD.ordinal()] = buildShapePart(head, lidHead);
            shapes[CoffinPart.FOOT.ordinal()] = buildShapePart(foot, lidFoot);
            return shapes;
        }

        private VoxelShape[][] [] buildShapePart(VoxelShape shape, VoxelShape shapeLid) {
            VoxelShape[][][] shapes = new VoxelShape[2][][];
            shapes[0] = buildShapeClosed(shape, shapeLid, false);
            shapes[1] = buildShapeClosed(shape, shapeLid, true);
            return shapes;
        }

        private VoxelShape[] [] buildShapeClosed(VoxelShape shape, VoxelShape shapeLid, boolean closed) {
            if (closed) {
                shape = Shapes.or(shape, shapeLid);
            }
            VoxelShape[][] shapes = new VoxelShape[2][];
            shapes[0] = buildShapeVertical(shape, false);
            shapes[1] = buildShapeVertical(shape, true);
            return shapes;
        }

        private VoxelShape [] buildShapeVertical(VoxelShape shape, boolean vertical) {
            if (vertical) {
                shape = ShapeUtil.rollShape(shape, Direction.NORTH);
            }
            VoxelShape[] shapes = new VoxelShape[4];
            VoxelShape finalShape = shape;
            Direction.Plane.HORIZONTAL.stream().forEach(dir -> shapes[dir.get2DDataValue()] = buildShapeDirectional(finalShape, dir));
            return shapes;
        }

        private VoxelShape buildShapeDirectional(VoxelShape shape, Direction direction) {
            return switch (direction) {
                case NORTH -> shape;
                case EAST -> ShapeUtil.rotateY(shape, ShapeUtil.RotationAmount.NINETY);
                case SOUTH -> ShapeUtil.rotateY(shape, ShapeUtil.RotationAmount.HUNDRED_EIGHTY);
                case WEST -> ShapeUtil.rotateY(shape, ShapeUtil.RotationAmount.TWO_HUNDRED_SEVENTY);
                default -> throw new IllegalArgumentException("Wrong direction argument");
            };
        }
    }
}
