package mods.eln.oil;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import mods.eln.Eln;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The oil lakes of a level (Reservoir), saved with it, with a chunk index for lookups. */
public final class ReservoirData extends SavedData {
    public static final Codec<ReservoirData> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.INT.fieldOf("next_id").forGetter(d -> d.nextId),
        Reservoir.CODEC.listOf().fieldOf("reservoirs").forGetter(d -> new ArrayList<>(d.byId.values())),
        Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("keys", Map.of()).forGetter(d -> {
            Map<String, Integer> m = new java.util.HashMap<>();
            d.byKey.forEach((k, v) -> m.put(Long.toString(k), v));
            return m;
        })
    ).apply(i, ReservoirData::new));

    /** The file name under data/ (the later versions' eln:oil_reservoirs, as a 1.21.1 data name). */
    public static final String NAME = Eln.MODID + "_oil_reservoirs";

    public static final SavedData.Factory<ReservoirData> TYPE = new SavedData.Factory<>(ReservoirData::new,
        (tag, registries) -> CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, tag.get("data")).resultOrPartial(Eln.LOG::error)
            .orElseGet(ReservoirData::new), null);

    @Override
    public net.minecraft.nbt.CompoundTag save(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, this).resultOrPartial(Eln.LOG::error).ifPresent(t -> tag.put("data", t));
        return tag;
    }

    private int nextId;
    private final Map<Integer, Reservoir> byId = new LinkedHashMap<>();
    private final Long2ObjectOpenHashMap<List<Reservoir>> byChunk = new Long2ObjectOpenHashMap<>();

    /** Generated lakes by their start key (LakeShape.key): each made once. */
    private final Map<Long, Integer> byKey = new java.util.HashMap<>();

    public ReservoirData() {
        this(1, List.of(), Map.of());
    }

    private ReservoirData(int nextId, List<Reservoir> list, Map<String, Integer> keys) {
        this.nextId = nextId;
        for (Reservoir r : list) add(r);
        keys.forEach((k, v) -> byKey.put(Long.parseLong(k), v));
    }

    public Reservoir byKey(long key) {
        Integer id = byKey.get(key);
        return id == null ? null : byId.get(id);
    }

    void setKey(Reservoir r, long key) {
        byKey.put(key, r.id);
        setDirty();
    }

    public static ReservoirData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE, NAME);
    }

    private void add(Reservoir r) {
        byId.put(r.id, r);
        for (int cx = r.minX >> 4; cx <= (r.minX + r.sizeX - 1) >> 4; cx++)
            for (int cz = r.minZ >> 4; cz <= (r.minZ + r.sizeZ - 1) >> 4; cz++)
                byChunk.computeIfAbsent(ChunkPos.asLong(cx, cz), k -> new ArrayList<>(1)).add(r);
    }

    /** A new lake (worldgen, tests): columns' bottom cells and masks over a box; amount in mB. */
    public Reservoir create(int minX, int minZ, int sizeX, int sizeZ, int[] floor, int[] mask, long amount) {
        Reservoir r = new Reservoir(nextId++, minX, minZ, sizeX, sizeZ, floor, mask, 0, -1);
        r.amount = Math.max(0, Math.min(amount, r.capacity()));
        add(r);
        setDirty();
        return r;
    }

    public void remove(Reservoir r) {
        byId.remove(r.id);
        for (var list : byChunk.values()) list.remove(r);
        setDirty();
    }

    public Reservoir byId(int id) {
        return byId.get(id);
    }

    public Collection<Reservoir> all() {
        return byId.values();
    }

    public List<Reservoir> inChunk(int cx, int cz) {
        List<Reservoir> l = byChunk.get(ChunkPos.asLong(cx, cz));
        return l == null ? List.of() : l;
    }

    /** The lake the block is a cell of, or null. */
    public Reservoir at(BlockPos pos) {
        for (Reservoir r : inChunk(pos.getX() >> 4, pos.getZ() >> 4))
            if (r.contains(pos.getX(), pos.getY(), pos.getZ())) return r;
        return null;
    }

    void changed() {
        setDirty();
    }
}
