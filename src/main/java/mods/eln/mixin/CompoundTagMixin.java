package mods.eln.mixin;

import mods.eln.compat.ElnCompoundTagExt;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;

/** Makes CompoundTag implement {@link ElnCompoundTagExt} at runtime (interfaces.json does it at compile time). */
@Mixin(CompoundTag.class)
public abstract class CompoundTagMixin implements ElnCompoundTagExt {
}
