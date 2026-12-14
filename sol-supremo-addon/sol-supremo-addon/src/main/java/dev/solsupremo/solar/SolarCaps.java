package dev.solsupremo.solar;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class SolarCaps {
    public static final Capability<SolarData> SOLAR = CapabilityManager.get(new CapabilityToken<>() {});

    private SolarCaps() {}

    public static class Provider implements ICapabilitySerializable<CompoundTag> {
        private final SolarData data = new SolarData();
        private final LazyOptional<SolarData> optional = LazyOptional.of(() -> data);

        @Override
        public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return SOLAR.orEmpty(cap, optional);
        }

        public void invalidate() {
            optional.invalidate();
        }

        @Override
        public CompoundTag serializeNBT() {
            return data.save();
        }

        @Override
        public void deserializeNBT(CompoundTag nbt) {
            data.load(nbt);
        }
    }
}
