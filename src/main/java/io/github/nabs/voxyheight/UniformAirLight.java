package io.github.nabs.voxyheight;

import me.cortex.voxy.common.voxelization.ILightingSupplier;

public record UniformAirLight(byte value) implements ILightingSupplier {
    @Override
    public byte supply(int x, int y, int z) {
        return value;
    }
}

