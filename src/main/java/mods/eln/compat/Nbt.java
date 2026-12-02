package mods.eln.compat;

import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;

/**
 * The defaulting NBT getters of later versions (CompoundTag.getIntOr(key, fallback)...), for 1.21.1: each returns the
 * fallback when the key is missing or holds a tag of another kind, as the later versions do. Kotlin has the same as
 * extension functions (NbtExt.kt).
 */
public final class Nbt {
    private Nbt() {
    }

    private static NumericTag number(CompoundTag t, String key) {
        return t.get(key) instanceof NumericTag n ? n : null;
    }

    public static double getDoubleOr(CompoundTag t, String key, double fallback) {
        NumericTag n = number(t, key);
        return n == null ? fallback : n.getAsDouble();
    }

    public static float getFloatOr(CompoundTag t, String key, float fallback) {
        NumericTag n = number(t, key);
        return n == null ? fallback : n.getAsFloat();
    }

    public static long getLongOr(CompoundTag t, String key, long fallback) {
        NumericTag n = number(t, key);
        return n == null ? fallback : n.getAsLong();
    }

    public static int getIntOr(CompoundTag t, String key, int fallback) {
        NumericTag n = number(t, key);
        return n == null ? fallback : n.getAsInt();
    }

    public static short getShortOr(CompoundTag t, String key, short fallback) {
        NumericTag n = number(t, key);
        return n == null ? fallback : n.getAsShort();
    }

    public static byte getByteOr(CompoundTag t, String key, byte fallback) {
        NumericTag n = number(t, key);
        return n == null ? fallback : n.getAsByte();
    }

    public static boolean getBooleanOr(CompoundTag t, String key, boolean fallback) {
        NumericTag n = number(t, key);
        return n == null ? fallback : n.getAsByte() != 0;
    }

    public static String getStringOr(CompoundTag t, String key, String fallback) {
        return t.get(key) instanceof StringTag s ? s.getAsString() : fallback;
    }

    public static CompoundTag getCompoundOrEmpty(CompoundTag t, String key) {
        return t.get(key) instanceof CompoundTag c ? c : new CompoundTag();
    }

    /** The compound under the key, or null. */
    public static CompoundTag getCompoundOrNull(CompoundTag t, String key) {
        return t.get(key) instanceof CompoundTag c ? c : null;
    }

    public static ListTag getListOrEmpty(CompoundTag t, String key) {
        return t.get(key) instanceof ListTag l ? l : new ListTag();
    }

    public static int[] getIntArrayOr(CompoundTag t, String key, int[] fallback) {
        return t.get(key) instanceof IntArrayTag a ? a.getAsIntArray() : fallback;
    }

    public static long[] getLongArrayOr(CompoundTag t, String key, long[] fallback) {
        return t.get(key) instanceof LongArrayTag a ? a.getAsLongArray() : fallback;
    }

    public static byte[] getByteArrayOr(CompoundTag t, String key, byte[] fallback) {
        return t.get(key) instanceof ByteArrayTag a ? a.getAsByteArray() : fallback;
    }

    /** A list entry as a compound, empty if it is not one. */
    public static CompoundTag getCompoundOrEmpty(ListTag l, int index) {
        return l.getCompound(index);
    }
}
