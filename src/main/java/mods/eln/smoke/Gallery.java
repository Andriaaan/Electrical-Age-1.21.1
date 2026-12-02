package mods.eln.smoke;

import mods.eln.Eln;
import mods.eln.misc.Coordonate;
import mods.eln.misc.Direction;
import mods.eln.node.six.SixNodeDescriptor;
import mods.eln.node.six.SixNodeItem;
import mods.eln.node.transparent.TransparentNodeDescriptor;
import mods.eln.node.transparent.TransparentNodeItem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Every device placed in rows, unpowered (a small form of the 26.x /elnlab gallery), for looking at the renders: six-node
 * devices 2 blocks apart on a stone floor, then the transparent-node devices 8 apart. Used by the client's visual check.
 */
public final class Gallery {
    private Gallery() {
    }

    public static final int SIX_PER_ROW = 16, BIG_PER_ROW = 8;

    /** Where a row of devices was put, for cameras: its first and last x, its z, and whether it holds big devices. */
    public record Row(int x0, int x1, int z, boolean big) {
    }

    /** Place everything from origin (+x along rows, +z between rows); returns the rows and logs what failed. */
    public static List<Row> build(ServerLevel level, BlockPos origin) {
        var player = FakePlayerFactory.getMinecraft(level);
        List<Row> rows = new ArrayList<>();
        int i = 0, failed = 0;
        List<Map.Entry<Integer, SixNodeDescriptor>> six = new ArrayList<>(Eln.sixNodeItem.all().entrySet());
        for (var e : six) {
            BlockPos p = origin.offset((i % SIX_PER_ROW) * 2, 0, (i / SIX_PER_ROW) * 3);
            i++;
            level.setBlockAndUpdate(p.below(), Blocks.STONE.defaultBlockState());
            SixNodeDescriptor d = e.getValue();
            try {
                if (!((SixNodeItem) d.parentItem).placeAt(d.newItemStack(), player, level, p, Direction.YN)) failed++;
            } catch (RuntimeException ex) {
                failed++;
                Eln.LOG.warn("gallery: {} failed: {}", d.name, ex.toString());
            }
        }
        int sixRows = (i + SIX_PER_ROW - 1) / SIX_PER_ROW;
        for (int r = 0; r < sixRows; r++) rows.add(new Row(origin.getX(), origin.getX() + (SIX_PER_ROW - 1) * 2, origin.getZ() + r * 3, false));
        int z0 = origin.getZ() + sixRows * 3 + 6, t = 0;
        for (var e : Eln.transparentNodeItem.all().entrySet()) {
            BlockPos p = new BlockPos(origin.getX() + (t % BIG_PER_ROW) * 8, origin.getY(), z0 + (t / BIG_PER_ROW) * 10);
            t++;
            TransparentNodeDescriptor d = e.getValue();
            for (BlockPos f : BlockPos.betweenClosed(p.offset(-3, -1, -3), p.offset(3, -1, 3)))
                level.setBlockAndUpdate(f, Blocks.STONE.defaultBlockState());
            try {
                if (((TransparentNodeItem) d.parentItem).placeAt(d.newItemStack(), player, level, p, Direction.YN) == null) {
                    failed++;
                    Eln.LOG.warn("gallery: {} not placed ({})", d.name, d.checkCanPlace(new Coordonate(p, level),
                        d.getFrontFromPlace(Direction.YN, player)));
                }
            } catch (RuntimeException ex) {
                failed++;
                Eln.LOG.warn("gallery: {} failed: {}", d.name, ex.toString());
            }
        }
        int bigRows = (t + BIG_PER_ROW - 1) / BIG_PER_ROW;
        for (int r = 0; r < bigRows; r++)
            rows.add(new Row(origin.getX(), origin.getX() + (BIG_PER_ROW - 1) * 8, z0 + r * 10, true));
        Eln.LOG.info("gallery: {} six-node and {} transparent-node devices, {} failed", i, t, failed);
        return rows;
    }
}
