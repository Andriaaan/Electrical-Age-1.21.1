package mods.eln.gametest;

import mods.eln.metallurgy.ArcFurnaceElement;
import mods.eln.metallurgy.BlastFurnaceElement;
import mods.eln.metallurgy.CokeOvenElement;
import mods.eln.metallurgy.Metallurgy;
import mods.eln.misc.Direction;
import mods.eln.node.transparent.TransparentNodeElement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * The metallurgy scene (the visual check's): along +x from the origin, all facing -z, a coke oven in its 3x3x3 brick
 * shell, a blast furnace in its 3x3x4 shell with a 50 V source on its blower, an electric arc furnace on 200 V and a
 * low pressure boiler; each loaded with what it works on, the blast furnace's hearth hot. The ground (x -1..17,
 * y 0..5, z -3..3 from the origin) is cleared first, and
 * items lying around it removed.
 */
public final class MetallurgyScene {
    private MetallurgyScene() {
    }

    /** The controllers, for the screenshots' GUIs. */
    public static CokeOvenElement oven;
    public static BlastFurnaceElement blast;
    public static ArcFurnaceElement arc;

    public static void build(ServerLevel level, BlockPos o) {
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-1, 0, -3), o.offset(17, 5, 3))) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        // (an earlier run's furnaces, broken by the clearing, drop what they held)
        for (var item : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(o).inflate(24)))
            item.discard();
        var bricks = Metallurgy.REFRACTORY_BRICKS.get().defaultBlockState();
        // coke oven: shell x 0..2, y 0..2, z 0..2, hollow (1, 1, 1), door at (1, 1, 0)
        for (BlockPos p : BlockPos.betweenClosed(o, o.offset(2, 2, 2)))
            if (!p.equals(o.offset(1, 1, 1)) && !p.equals(o.offset(1, 1, 0))) level.setBlock(p, bricks, 3);
        oven = (CokeOvenElement) transparent(level, "Coke Oven", o.offset(1, 1, 0), Direction.ZN);
        oven.inventory.setItem(CokeOvenElement.COAL_SLOT, new ItemStack(Items.COAL, 24));
        oven.inventory.setItem(CokeOvenElement.COKE_SLOT, new ItemStack(Metallurgy.COKE.get(), 5));
        // blast furnace: shell x 5..7, y 0..3, z 0..2, the middle column open, hearth at (6, 0, 0)
        for (BlockPos p : BlockPos.betweenClosed(o.offset(5, 0, 0), o.offset(7, 3, 2))) {
            int x = p.getX() - o.getX(), z = p.getZ() - o.getZ();
            if ((x == 6 && z == 1) || (x == 6 && z == 0 && p.getY() == o.getY())) continue;
            level.setBlock(p, bricks, 3);
        }
        blast = (BlastFurnaceElement) transparent(level, "Blast Furnace", o.offset(6, 0, 0), Direction.ZN);
        blast.inventory.setItem(BlastFurnaceElement.ORE_SLOT, new ItemStack(Items.RAW_IRON, 32));
        blast.inventory.setItem(BlastFurnaceElement.COKE_SLOT, new ItemStack(Metallurgy.COKE.get(), 16));
        blast.inventory.setItem(BlastFurnaceElement.FLUX_SLOT, new ItemStack(Items.CALCITE, 8));
        blast.inventory.setItem(BlastFurnaceElement.IRON_SLOT, new ItemStack(Metallurgy.PIG_IRON.get(), 3));
        blast.inventory.setItem(BlastFurnaceElement.SLAG_SLOT, new ItemStack(Metallurgy.SLAG.get(), 1));
        blast.hearth.Tc = 1350;
        source(level, o.offset(6, 0, -1), o.offset(5, 0, -1), "Low Voltage Cable", 50);
        // arc furnace at (11, 0, 0), power on its left flank, and a low pressure boiler
        arc = (ArcFurnaceElement) transparent(level, "Electric Arc Furnace", o.offset(11, 0, 0), Direction.ZN);
        arc.inventory.setItem(ArcFurnaceElement.IRON_SLOT, new ItemStack(Metallurgy.PIG_IRON.get(), 12));
        arc.inventory.setItem(ArcFurnaceElement.ELECTRODE_SLOT, new ItemStack(Metallurgy.GRAPHITE_ELECTRODE.get()));
        arc.inventory.setItem(ArcFurnaceElement.STEEL_SLOT, new ItemStack(Metallurgy.STEEL_INGOT.get(), 4));
        BlockPos side = o.offset(11, 0, 0).relative(arc.front.left().toEnumFacing());
        source(level, side, side.offset(0, 0, -1), "Medium Voltage Cable", 200);
        transparent(level, "Low Pressure Boiler", o.offset(15, 0, 0), Direction.ZN);
    }

    static TransparentNodeElement transparent(ServerLevel level, String name, BlockPos p, Direction front) {
        var d = mods.eln.Eln.transparentNodeItem.all().get(LabCommands.transparentId(name));
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        var node = ((mods.eln.node.transparent.TransparentNodeItem) d.parentItem).placeAt(d.newItemStack(), player, level, p, Direction.YN);
        if (node == null) throw new IllegalStateException("placing " + name + " at " + p + " failed");
        node.element.front = front;
        node.element.reconnect();
        return node.element;
    }

    /** A cable at c and an electrical source at s set to u volts. */
    static void source(ServerLevel level, BlockPos c, BlockPos s, String cable, float u) {
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        six(level, player, cable, c);
        var src = (mods.eln.sixnode.electricalsource.ElectricalSourceElement) six(level, player, "Electrical Source", s);
        var bos = new java.io.ByteArrayOutputStream();
        try (var out = new java.io.DataOutputStream(bos)) {
            out.writeByte(mods.eln.sixnode.electricalsource.ElectricalSourceElement.setVoltageId);
            out.writeFloat(u);
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
        src.networkUnserialize(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bos.toByteArray())));
    }

    static mods.eln.node.six.SixNodeElement six(ServerLevel level, net.minecraft.world.entity.player.Player player, String name, BlockPos p) {
        mods.eln.node.six.SixNodeDescriptor d = null;
        for (var e : mods.eln.Eln.sixNodeItem.all().values()) if (e.name.equals(name)) d = e;
        if (d == null) throw new IllegalStateException("no six node " + name);
        ((mods.eln.node.six.SixNodeItem) d.parentItem).placeAt(d.newItemStack(), player, level, p, Direction.YN);
        var node = mods.eln.node.NodeManager.instance.getNodeFromCoordonate(new mods.eln.misc.Coordonate(p, level));
        return ((mods.eln.node.six.SixNode) node).getElement(Direction.YN);
    }
}
