package mods.eln.oil.logistics;

import mods.eln.i18n.I18N;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The fuel pipe: joins neighbouring fuel pipes and anything with the fluid capability (EA machines, fuel barrels,
 * other mods' tanks). It holds nothing itself: a pipe with a side set to extract pulls from the block on that side and
 * hands it to the network's other connected blocks in turn ({@link FuelPipeEntity}). An empty hand on a side cycles it:
 * connected, extract, off. The sides are block state, kept up to date by the server.
 */
public class FuelPipeBlock extends Block implements EntityBlock {
    public enum Side implements StringRepresentable {
        NONE, CONNECTED, EXTRACT, DISABLED;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        /** Drawn with an arm. */
        public boolean arm() {
            return this == CONNECTED || this == EXTRACT;
        }
    }

    public static final EnumProperty<Side> NORTH = EnumProperty.create("north", Side.class);
    public static final EnumProperty<Side> SOUTH = EnumProperty.create("south", Side.class);
    public static final EnumProperty<Side> EAST = EnumProperty.create("east", Side.class);
    public static final EnumProperty<Side> WEST = EnumProperty.create("west", Side.class);
    public static final EnumProperty<Side> UP = EnumProperty.create("up", Side.class);
    public static final EnumProperty<Side> DOWN = EnumProperty.create("down", Side.class);

    /** mB per tick each extracting side moves at most: a bucket (1 L) a tick, 20 L/s; a barrel in 13 s. */
    public static final int RATE = 1000;

    public static EnumProperty<Side> prop(Direction d) {
        return switch (d) {
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            case UP -> UP;
            case DOWN -> DOWN;
        };
    }

    static final VoxelShape CORE = Block.box(5, 5, 5, 11, 11, 11);
    static final Map<Direction, VoxelShape> ARMS = Map.of(
        Direction.NORTH, Block.box(5, 5, 0, 11, 11, 5), Direction.SOUTH, Block.box(5, 5, 11, 11, 11, 16),
        Direction.WEST, Block.box(0, 5, 5, 5, 11, 11), Direction.EAST, Block.box(11, 5, 5, 16, 11, 11),
        Direction.DOWN, Block.box(5, 0, 5, 11, 5, 11), Direction.UP, Block.box(5, 11, 5, 11, 16, 11));
    private final Map<BlockState, VoxelShape> shapes = new ConcurrentHashMap<>();

    public FuelPipeBlock(Properties p) {
        super(p);
        BlockState s = stateDefinition.any();
        for (Direction d : Direction.values()) s = s.setValue(prop(d), Side.NONE);
        registerDefaultState(s);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(NORTH, SOUTH, EAST, WEST, UP, DOWN);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FuelPipeEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != FuelLogistics.FUEL_PIPE_ENTITY.get()) return null;
        return (l, p, s, be) -> ((FuelPipeEntity) be).serverTick();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes.computeIfAbsent(state, s -> {
            VoxelShape v = CORE;
            for (Direction d : Direction.values()) if (s.getValue(prop(d)).arm()) v = Shapes.or(v, ARMS.get(d));
            return v;
        });
    }

    /** Placed: joins the fuel pipes around at once; the server adds the tanks next tick. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = defaultBlockState();
        for (Direction d : Direction.values())
            if (ctx.getLevel().getBlockState(ctx.getClickedPos().relative(d)).getBlock() instanceof FuelPipeBlock)
                s = s.setValue(prop(d), Side.CONNECTED);
        return s;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide() && !old.is(this)) level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        refresh(level, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        super.neighborChanged(state, level, pos, block, from, moving);
        if (!level.isClientSide()) refresh(level, pos);
    }

    /** What a side should be now, from what is next to it (server). */
    static Side sideNow(Level level, BlockPos pos, Direction d, Side cur) {
        BlockPos n = pos.relative(d);
        if (!level.isLoaded(n)) return cur;
        if (level.getBlockState(n).getBlock() instanceof FuelPipeBlock) return cur == Side.DISABLED ? Side.DISABLED : Side.CONNECTED;
        if (level.getCapability(Capabilities.FluidHandler.BLOCK, n, d.getOpposite()) != null)
            return cur == Side.EXTRACT || cur == Side.DISABLED ? cur : Side.CONNECTED;
        // (an EA machine's node may come up after the pipe's chunk loads: keep the side while a block entity is there)
        if (cur != Side.NONE && level.getBlockEntity(n) != null) return cur;
        return Side.NONE;
    }

    /** Bring the sides up to date (server). */
    public static void refresh(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof FuelPipeBlock)) return;
        BlockState t = s;
        for (Direction d : Direction.values()) t = t.setValue(prop(d), sideNow(level, pos, d, s.getValue(prop(d))));
        if (t != s) level.setBlock(pos, t, Block.UPDATE_CLIENTS);
    }

    /** Holding something (another pipe to place): the item's use, not the side toggle. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    /** An empty hand on a side: a tank side goes connected, extract, off; a side to another pipe goes connected, off. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        Direction d = sideHit(pos, hit);
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        BlockPos n = pos.relative(d);
        Side cur = state.getValue(prop(d));
        boolean pipe = level.getBlockState(n).getBlock() instanceof FuelPipeBlock;
        if (!pipe && cur == Side.NONE) {
            player.displayClientMessage(I18N.msg("Nothing to connect to on this side"), true);
            return InteractionResult.CONSUME;
        }
        Side next = pipe ? (cur == Side.DISABLED ? Side.CONNECTED : Side.DISABLED)
            : switch (cur) {
                case CONNECTED -> Side.EXTRACT;
                case EXTRACT -> Side.DISABLED;
                default -> Side.CONNECTED;
            };
        level.setBlock(pos, state.setValue(prop(d), next), Block.UPDATE_ALL);
        if (pipe) {
            BlockState o = level.getBlockState(n);
            level.setBlock(n, o.setValue(prop(d.getOpposite()), next), Block.UPDATE_ALL);
        }
        player.displayClientMessage(switch (next) {
            case CONNECTED -> I18N.msg("Pipe side: connected");
            case EXTRACT -> I18N.msg("Pipe side: extracting");
            default -> I18N.msg("Pipe side: off");
        }, true);
        return InteractionResult.CONSUME;
    }

    /** The side the player pointed at: the arm the hit is on, or the face of the core. */
    static Direction sideHit(BlockPos pos, BlockHitResult hit) {
        Vec3 v = hit.getLocation().subtract(Vec3.atCenterOf(pos));
        double ax = Math.abs(v.x), ay = Math.abs(v.y), az = Math.abs(v.z), m = Math.max(ax, Math.max(ay, az));
        if (m < 3.5 / 16) return hit.getDirection();
        if (m == ax) return v.x > 0 ? Direction.EAST : Direction.WEST;
        if (m == ay) return v.y > 0 ? Direction.UP : Direction.DOWN;
        return v.z > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** The pipe's item: how to use it in the tooltip. */
    public static class Item extends BlockItem implements mods.eln.wiki.WikiInfo {
        public Item(Block block, Properties p) {
            super(block, p);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            super.appendHoverText(stack, ctx, lines, flag);
            lines.add(Component.literal(I18N.tr("Moves any liquid: crude, fuels, water")));
            lines.add(Component.literal(I18N.tr("Empty hand on a side: connected, extract, off")));
            lines.add(Component.literal(I18N.tr("Up to %1$ L/s from each extracting side", RATE * 20 / FluidStoreEntity.MB_PER_L)));
        }

        /** The mini-guide: flow, side modes, what it connects to. */
        @Override
        public void wikiLines(List<String> out) {
            new mods.eln.wiki.Guide(out).data()
                .row(I18N.tr("Flow"), I18N.tr("%1$ mB per tick (%2$ L/s) from each extracting side", RATE, RATE * 20 / FluidStoreEntity.MB_PER_L))
                .row(I18N.tr("Holds"), I18N.tr("nothing: what it pulls goes straight on"))
                .row(I18N.tr("Liquids"), I18N.tr("any: crude, fuels, water, other mods' liquids"))
                .connection()
                .text(I18N.tr("It joins other fuel pipes and anything with a fluid tank: EA machines, barrels, tanks, other mods' tanks."))
                .text(I18N.tr("Each side has three modes; click it with an empty hand to step: connected, extract, off."))
                .works()
                .text(I18N.tr("A side set to extract pulls from the tank on that side and pushes into the connected tanks of the network."))
                .text(I18N.tr("Set extract only on the side of the source, for example the pump or the column segment."));
        }
    }
}
