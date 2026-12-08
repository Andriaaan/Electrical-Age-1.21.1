package mods.eln.oil.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A fuel pipe's work (server): every {@link #PERIOD} ticks, each extracting side pulls from its block and hands the
 * liquid to the network's connected blocks in turn, as much as each takes. Nothing stays in the pipes, so liquids never
 * mix. Every {@link #RECHECK} ticks the sides are looked at again (an EA machine's node may come after the pipe).
 */
public class FuelPipeEntity extends BlockEntity {
    public static final int PERIOD = 10, RECHECK = 40, MAX_PIPES = 2048;
    int age;
    int turn;

    public FuelPipeEntity(BlockPos pos, BlockState state) {
        super(FuelLogistics.FUEL_PIPE_ENTITY.get(), pos, state);
    }

    void serverTick() {
        age++;
        int phase = (int) Math.floorMod(worldPosition.asLong(), PERIOD);
        if (age % RECHECK == phase) FuelPipeBlock.refresh(level, worldPosition);
        if (age % PERIOD == phase) transfer();
    }

    /** A place liquid goes: the block at pos, through its face. */
    record Target(BlockPos pos, Direction face) {
    }

    /** The network's pipes from here, through sides joined both ways. */
    List<BlockPos> network() {
        List<BlockPos> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(worldPosition);
        seen.add(worldPosition);
        while (!todo.isEmpty() && out.size() < MAX_PIPES) {
            BlockPos p = todo.poll();
            BlockState s = level.getBlockState(p);
            if (!(s.getBlock() instanceof FuelPipeBlock)) continue;
            out.add(p);
            for (Direction d : Direction.values()) {
                if (s.getValue(FuelPipeBlock.prop(d)) != FuelPipeBlock.Side.CONNECTED) continue;
                BlockPos n = p.relative(d);
                if (seen.contains(n) || !level.isLoaded(n)) continue;
                BlockState t = level.getBlockState(n);
                if (t.getBlock() instanceof FuelPipeBlock && t.getValue(FuelPipeBlock.prop(d.getOpposite())) == FuelPipeBlock.Side.CONNECTED) {
                    seen.add(n);
                    todo.add(n);
                }
            }
        }
        return out;
    }

    /** Where liquid can go: every connected (not extracting) side of the network's pipes onto a non-pipe block. */
    List<Target> targets(List<BlockPos> pipes) {
        List<Target> out = new ArrayList<>();
        for (BlockPos p : pipes) {
            BlockState s = level.getBlockState(p);
            for (Direction d : Direction.values()) {
                if (s.getValue(FuelPipeBlock.prop(d)) != FuelPipeBlock.Side.CONNECTED) continue;
                BlockPos n = p.relative(d);
                if (level.getBlockState(n).getBlock() instanceof FuelPipeBlock) continue;
                out.add(new Target(n, d.getOpposite()));
            }
        }
        return out;
    }

    void transfer() {
        BlockState s = getBlockState();
        List<Direction> sources = new ArrayList<>();
        for (Direction d : Direction.values()) if (s.getValue(FuelPipeBlock.prop(d)) == FuelPipeBlock.Side.EXTRACT) sources.add(d);
        if (sources.isEmpty()) return;
        List<Target> targets = targets(network());
        if (targets.isEmpty()) return;
        for (Direction d : sources) {
            BlockPos sp = worldPosition.relative(d);
            IFluidHandler src = level.getCapability(Capabilities.FluidHandler.BLOCK, sp, d.getOpposite());
            if (src == null) continue;
            int budget = FuelPipeBlock.RATE * PERIOD;
            FluidStack offer = src.drain(budget, IFluidHandler.FluidAction.SIMULATE);
            if (offer.isEmpty()) continue;
            int n = targets.size();
            for (int i = 0; i < n && budget > 0; i++) {
                Target t = targets.get((turn + i) % n);
                if (t.pos.equals(sp)) continue;   // (not back into the tank it came from)
                IFluidHandler dst = level.getCapability(Capabilities.FluidHandler.BLOCK, t.pos, t.face);
                if (dst == null || dst.equals(src)) continue;   // (nor into the same tank, met by another pipe)
                FluidStack want = offer.copyWithAmount(budget);
                int fits = dst.fill(want, IFluidHandler.FluidAction.SIMULATE);
                if (fits <= 0) continue;
                FluidStack got = src.drain(offer.copyWithAmount(fits), IFluidHandler.FluidAction.EXECUTE);
                if (got.isEmpty()) break;
                int put = dst.fill(got, IFluidHandler.FluidAction.EXECUTE);
                if (put < got.getAmount()) src.fill(got.copyWithAmount(got.getAmount() - put), IFluidHandler.FluidAction.EXECUTE);
                budget -= put;
            }
            turn++;
        }
    }
}
