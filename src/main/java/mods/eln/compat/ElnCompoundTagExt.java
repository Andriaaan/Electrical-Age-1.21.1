package mods.eln.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.Set;

/**
 * The defaulting getters of later CompoundTag versions, added to the 1.21.1 CompoundTag by interface injection
 * (interfaces.json) and {@link mods.eln.mixin.CompoundTagMixin}. Each returns the fallback when the key is missing or
 * holds a tag of another kind, as the later versions do.
 */
public interface ElnCompoundTagExt {
    private CompoundTag eln$self() {
        return (CompoundTag) (Object) this;
    }

    private NumericTag eln$number(String key) {
        return eln$self().get(key) instanceof NumericTag n ? n : null;
    }

    default double getDoubleOr(String key, double fallback) {
        NumericTag n = eln$number(key);
        return n == null ? fallback : n.getAsDouble();
    }

    default float getFloatOr(String key, float fallback) {
        NumericTag n = eln$number(key);
        return n == null ? fallback : n.getAsFloat();
    }

    default long getLongOr(String key, long fallback) {
        NumericTag n = eln$number(key);
        return n == null ? fallback : n.getAsLong();
    }

    default int getIntOr(String key, int fallback) {
        NumericTag n = eln$number(key);
        return n == null ? fallback : n.getAsInt();
    }

    default short getShortOr(String key, short fallback) {
        NumericTag n = eln$number(key);
        return n == null ? fallback : n.getAsShort();
    }

    default byte getByteOr(String key, byte fallback) {
        NumericTag n = eln$number(key);
        return n == null ? fallback : n.getAsByte();
    }

    default boolean getBooleanOr(String key, boolean fallback) {
        NumericTag n = eln$number(key);
        return n == null ? fallback : n.getAsByte() != 0;
    }

    default String getStringOr(String key, String fallback) {
        return eln$self().get(key) instanceof StringTag s ? s.getAsString() : fallback;
    }

    default CompoundTag getCompoundOrEmpty(String key) {
        return eln$self().get(key) instanceof CompoundTag c ? c : new CompoundTag();
    }

    default ListTag getListOrEmpty(String key) {
        return eln$self().get(key) instanceof ListTag l ? l : new ListTag();
    }

    default int[] getIntArrayOr(String key, int[] fallback) {
        return eln$self().get(key) instanceof net.minecraft.nbt.IntArrayTag a ? a.getAsIntArray() : fallback;
    }

    default long[] getLongArrayOr(String key, long[] fallback) {
        return eln$self().get(key) instanceof net.minecraft.nbt.LongArrayTag a ? a.getAsLongArray() : fallback;
    }

    default byte[] getByteArrayOr(String key, byte[] fallback) {
        return eln$self().get(key) instanceof net.minecraft.nbt.ByteArrayTag a ? a.getAsByteArray() : fallback;
    }

    /** The compound under the key, or null. */
    default CompoundTag getCompoundOrNull(String key) {
        return eln$self().get(key) instanceof CompoundTag c ? c : null;
    }

    default Set<String> keySet() {
        return eln$self().getAllKeys();
    }

    /** The raw tag, or null; the later versions' get(key) returning a Tag is unchanged, this is for symmetry. */
    default Tag getTagOrNull(String key) {
        return eln$self().get(key);
    }
}
