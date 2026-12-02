package mods.eln.compat

import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag

/* The defaulting NBT getters of later versions, for Kotlin (Java: Nbt). */

fun CompoundTag.getDoubleOr(key: String, fallback: Double): Double = Nbt.getDoubleOr(this, key, fallback)
fun CompoundTag.getFloatOr(key: String, fallback: Float): Float = Nbt.getFloatOr(this, key, fallback)
fun CompoundTag.getLongOr(key: String, fallback: Long): Long = Nbt.getLongOr(this, key, fallback)
fun CompoundTag.getIntOr(key: String, fallback: Int): Int = Nbt.getIntOr(this, key, fallback)
fun CompoundTag.getShortOr(key: String, fallback: Short): Short = Nbt.getShortOr(this, key, fallback)
fun CompoundTag.getByteOr(key: String, fallback: Byte): Byte = Nbt.getByteOr(this, key, fallback)
fun CompoundTag.getBooleanOr(key: String, fallback: Boolean): Boolean = Nbt.getBooleanOr(this, key, fallback)
fun CompoundTag.getStringOr(key: String, fallback: String): String = Nbt.getStringOr(this, key, fallback)
fun CompoundTag.getCompoundOrEmpty(key: String): CompoundTag = Nbt.getCompoundOrEmpty(this, key)
fun CompoundTag.getListOrEmpty(key: String): ListTag = Nbt.getListOrEmpty(this, key)
fun CompoundTag.keySet(): Set<String> = allKeys
