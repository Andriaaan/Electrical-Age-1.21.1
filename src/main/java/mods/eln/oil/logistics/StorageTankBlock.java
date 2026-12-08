package mods.eln.oil.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The storage tank: a horizontal 5 m^3 tank (real ones: 2.8 m long, 1.6 m across) on two saddles, 3 blocks long
 * (FACING, the way the player looked), 2 wide (to the player's right) and 2 high. Each of its 12 blocks knows its place
 * (LENGTH, WIDTH, HEIGHT); the middle block of the bottom row, nearest the left, is the controller: it holds the liquid
 * (StorageTankEntity) and the model of the whole tank, the others are invisible. Every block is the tank's fluid
 * capability. Breaking any block breaks the whole tank, which drops as one item with its liquid.
 */
public class StorageTankBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty LENGTH = IntegerProperty.create("length", 0, 2);
    public static final IntegerProperty WIDTH = IntegerProperty.create("width", 0, 1);
    public static final IntegerProperty HEIGHT = IntegerProperty.create("height", 0, 1);

    /** The tank's shell in its cross-section (blocks): axis 1 block in from the left, AXIS_Y up, radius R. */
    public static final double R = 0.86, AXIS_Y = 1.1;

    /** Structures being taken down (no second teardown from the blocks it removes). */
    private static final Set<BlockPos> TEARING = Collections.newSetFromMap(new ConcurrentHashMap<>());
    /** Controllers of tanks a creative player is breaking (no drop). */
    private static final Set<BlockPos> NO_DROP = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final Map<BlockState, VoxelShape> shapes = new ConcurrentHashMap<>();

    public StorageTankBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LENGTH, 1).setValue(WIDTH, 0).setValue(HEIGHT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, LENGTH, WIDTH, HEIGHT);
    }

    public static boolean isController(BlockState s) {
        return s.getValue(LENGTH) == 1 && s.getValue(WIDTH) == 0 && s.getValue(HEIGHT) == 0;
    }

    /** The controller of the tank this block is part of. */
    public static BlockPos controllerOf(BlockPos pos, BlockState s) {
        Direction f = s.getValue(FACING);
        return pos.relative(f, 1 - s.getValue(LENGTH)).relative(f.getClockWise(), -s.getValue(WIDTH)).below(s.getValue(HEIGHT));
    }

    /** The tank's 12 blocks and their states, for a controller at c facing f. */
    public List<Map.Entry<BlockPos, BlockState>> layout(BlockPos c, Direction f) {
        List<Map.Entry<BlockPos, BlockState>> out = new ArrayList<>();
        for (int l = 0; l < 3; l++)
            for (int w = 0; w < 2; w++)
                for (int h = 0; h < 2; h++)
                    out.add(Map.entry(c.relative(f, l - 1).relative(f.getClockWise(), w).above(h),
                        defaultBlockState().setValue(FACING, f).setValue(LENGTH, l).setValue(WIDTH, w).setValue(HEIGHT, h)));
        return out;
    }

    /** Build a tank with its near-left bottom block at origin, running along f; false (nothing changed) if no room. */
    public boolean build(Level level, BlockPos origin, Direction f) {
        var parts = layout(origin.relative(f), f);
        for (var e : parts) {
            BlockPos p = e.getKey();
            if (!level.isInWorldBounds(p) || !level.getBlockState(p).canBeReplaced()) return false;
        }
        for (var e : parts) level.setBlock(e.getKey(), e.getValue(), Block.UPDATE_ALL);
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isController(state) ? new StorageTankEntity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != FuelLogistics.STORAGE_TANK_ENTITY.get()) return null;
        return (l, p, s, be) -> ((StorageTankEntity) be).serverTick();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return isController(state) ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;   // (light reaches the controller inside, which lights the whole tank's model)
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }

    /** About the shell in this block: columns a quarter block wide (saddles down to the ground in the bottom row). */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes.computeIfAbsent(state, s -> {
            int w = s.getValue(WIDTH), h = s.getValue(HEIGHT);
            VoxelShape v = Shapes.empty();
            for (int i = 0; i < 4; i++) {
                double a0 = w + i * 0.25, a1 = a0 + 0.25, a = Math.abs(((a0 + a1) / 2) - 1);
                if (a >= R) continue;
                double half = Math.sqrt(R * R - a * a);
                double y0 = Math.max(h, AXIS_Y - half) - h, y1 = Math.min(h + 1, AXIS_Y + half) - h;
                if (h == 0) y0 = 0;
                if (y1 <= y0) continue;
                v = Shapes.or(v, box(s.getValue(FACING), a0 - w, y0, a1 - w, y1));
            }
            return v.isEmpty() ? Shapes.block() : v;
        });
    }

    /** A box across the tank from a0 to a1 (0..1 to the tank's right), y0..y1 high, the whole block long. */
    static VoxelShape box(Direction f, double a0, double y0, double a1, double y1) {
        return switch (f) {
            case NORTH -> Shapes.box(a0, y0, 0, a1, y1, 1);
            case SOUTH -> Shapes.box(1 - a1, y0, 0, 1 - a0, y1, 1);
            case EAST -> Shapes.box(0, y0, a0, 1, y1, a1);
            default -> Shapes.box(0, y0, 1 - a1, 1, y1, 1 - a0);
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection()))
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(controllerOf(pos, state)) instanceof StorageTankEntity be)
            FluidStoreEntity.tell(player, be.tank, "Storage tank");
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** The tank this block is part of drops nothing when it next goes (a lab scene clearing its ground). */
    public static void dropNothing(BlockPos pos, BlockState s) {
        NO_DROP.add(controllerOf(pos, s));
    }

    /** The fluid capability of every block: the controller's tank. */
    public static IFluidHandler handler(Level level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(controllerOf(pos, state)) instanceof StorageTankEntity be ? be.tank : null;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(controllerOf(pos, state)) instanceof StorageTankEntity be ? be.signal() : 0;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.isCreative()) NO_DROP.add(controllerOf(pos, state));
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** One block gone (a player, an explosion): the rest go too, and the tank drops once, with its liquid. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!level.isClientSide() && !newState.is(this)) {
            BlockPos c = controllerOf(pos, state);
            if (TEARING.add(c)) {
                try {
                    ItemStack drop = new ItemStack(FuelLogistics.STORAGE_TANK_ITEM.get());
                    if (level.getBlockEntity(c) instanceof StorageTankEntity be && !be.tank.isEmpty())
                        drop.set(FuelLogistics.LIQUID.get(), SimpleFluidContent.copyOf(be.tank.getFluid()));
                    for (var e : layout(c, state.getValue(FACING))) {
                        BlockPos p = e.getKey();
                        if (!p.equals(pos) && level.getBlockState(p).equals(e.getValue()))
                            level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                    if (!NO_DROP.remove(c)) Block.popResource(level, c, drop);
                } finally {
                    TEARING.remove(c);
                }
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
