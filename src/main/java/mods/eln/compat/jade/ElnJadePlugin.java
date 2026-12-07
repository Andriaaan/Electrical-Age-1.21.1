package mods.eln.compat.jade;

import mods.eln.node.NodeBlock;
import mods.eln.node.NodeBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

import java.util.Map;

/**
 * Jade (26.x's WAILA; Baughn: on Incognito) for every EA node: the device's own probe lines (getWaila, as 1.12's WAILA
 * showed them), from the server. A headline always; the full details while sneaking, or always with the config
 * probe.details (ElnConfig). Loaded by Jade only when it is installed.
 */
@WailaPlugin
public class ElnJadePlugin implements IWailaPlugin {
    static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath("eln", "node");
    /** Lines shown without details. */
    static final int HEADLINE = 3;

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(Server.INSTANCE, NodeBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Client.INSTANCE, NodeBlock.class);
    }

    /** The device's lines, ordered: key TAB value. */
    static Map<String, String> lines(BlockAccessor acc, boolean details) {
        if (!(acc.getBlockEntity() instanceof NodeBlockEntity be) || !(be.getNode() instanceof mods.eln.node.NodeBase node)) return Map.of();
        if (node instanceof mods.eln.node.voxel.VoxelNode v) {
            // an element hosted there under the crosshair, else the parts
            var h = acc.getHitResult().getLocation();
            var p = acc.getPosition();
            double x = h.x - p.getX(), y = h.y - p.getY(), z = h.z - p.getZ();
            int el = v.elementAt(x, y, z, 0);
            if (el < 0 && v.partAt(x, y, z) < 0) el = v.elementAt(x, y, z, 2);
            if (el >= 0 && v.sideElementList[el] != null) return v.sideElementList[el].getWaila();
            return v.getWaila(details);
        }
        if (node instanceof mods.eln.node.transparent.TransparentNode t && t.element != null) return t.element.getWaila();
        if (node instanceof mods.eln.node.six.SixNode s && be instanceof mods.eln.node.six.SixNodeEntity se) {
            var side = mods.eln.node.six.SixNodeBlock.sideAt(se, acc.getPosition(), acc.getHitResult());
            if (side != null && s.sideElementList[side.getInt()] != null) return s.sideElementList[side.getInt()].getWaila();
        }
        return Map.of();
    }

    /**
     * The header: on a voxel block the device, pipe or cable under the crosshair (the block is "Pipes and Cables"); on a
     * six-node block the device on the face looked at (the block is "Electrical Age Device").
     */
    static String title(BlockAccessor acc) {
        if (!(acc.getBlockEntity() instanceof NodeBlockEntity be)) return null;
        if (be.getNode() instanceof mods.eln.node.six.SixNode s && !(s instanceof mods.eln.node.voxel.VoxelNode)
            && be instanceof mods.eln.node.six.SixNodeEntity se) {
            var side = mods.eln.node.six.SixNodeBlock.sideAt(se, acc.getPosition(), acc.getHitResult());
            var el = side == null ? null : s.sideElementList[side.getInt()];
            return el == null ? null : nameKey(el.sixNodeElementDescriptor.parentItem, el.sixNodeElementDescriptor.name);
        }
        if (!(be.getNode() instanceof mods.eln.node.voxel.VoxelNode v)) return null;
        var h = acc.getHitResult().getLocation();
        var p = acc.getPosition();
        double x = h.x - p.getX(), y = h.y - p.getY(), z = h.z - p.getZ();
        int pi = v.partAt(x, y, z);
        int el = v.elementAt(x, y, z, 0);
        if (el < 0 && pi < 0) el = v.elementAt(x, y, z, 2);
        if (el >= 0 && v.sideElementList[el] != null)
            return nameKey(v.sideElementList[el].sixNodeElementDescriptor.parentItem, v.sideElementList[el].sixNodeElementDescriptor.name);
        if (pi < 0) return null;
        var part = v.parts.get(pi);
        if (part instanceof mods.eln.node.voxel.CablePart c) return phraseKey(mods.eln.node.voxel.CablePart.TIERS[c.tier].name());
        if (part instanceof mods.eln.node.voxel.PipePart pp) return phraseKey(pp.tier == 0 ? "Iron Pipe" : "Alloy Pipe");
        return null;
    }

    /** "lang key|English name": the client shows the name in its own language (a server only knows English). */
    static String nameKey(net.minecraft.world.item.Item item, String english) {
        return (item == null ? "" : item.getDescriptionId()) + "|" + english;
    }

    /** "lang key|English" for a fixed English phrase (lang key as I18N.tr's). */
    static String phraseKey(String english) {
        return mods.eln.i18n.I18N.encodeLangKey(english) + "|" + english;
    }

    /** The header from the server's title: a "key|English" name translated here, else the text as it is. */
    static Component titleComponent(String title) {
        int bar = title.indexOf('|');
        if (bar < 0) return Component.literal(title);
        String key = title.substring(0, bar), english = title.substring(bar + 1);
        return key.isEmpty() ? Component.literal(english) : Component.translatableWithFallback(key, english);
    }

    enum Server implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor acc) {
            // (all of it: the client cuts it to the headline unless the player sneaks or the config asks for details)
            Map<String, String> m;
            try {
                m = lines(acc, true);
            } catch (RuntimeException e) {
                return;   // (a device mid-change: no lines this time)
            }
            String title = title(acc);
            if (title != null) tag.putString("elnTitle", title);
            if (m == null || m.isEmpty()) return;
            ListTag list = new ListTag();
            for (var e : m.entrySet()) list.add(StringTag.valueOf(e.getKey() + "\t" + e.getValue()));
            tag.put("elnProbe", list);
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }

    enum Client implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor acc, IPluginConfig config) {
            String title = mods.eln.compat.Nbt.getStringOr(acc.getServerData(), "elnTitle", "");
            if (!title.isEmpty()) tooltip.replace(snownee.jade.api.JadeIds.CORE_OBJECT_NAME, titleComponent(title));
            var list = mods.eln.compat.Nbt.getListOrEmpty(acc.getServerData(), "elnProbe");
            boolean details = mods.eln.Eln.wailaEasyMode || acc.showDetails() || acc.getPlayer() != null && acc.getPlayer().isShiftKeyDown();
            int n = details ? list.size() : Math.min(HEADLINE, list.size());
            for (int i = 0; i < n; i++) {
                String s = list.getString(i);
                int t = s.indexOf('\t');
                tooltip.add(t < 0 ? Component.literal(s) : Component.literal(s.substring(0, t) + ": ").append(Component.literal(s.substring(t + 1).trim())));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }
}
