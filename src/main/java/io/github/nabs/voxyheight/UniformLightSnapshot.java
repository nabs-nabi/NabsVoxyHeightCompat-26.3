package io.github.nabs.voxyheight;

import java.util.Arrays;
import net.minecraft.world.level.chunk.DataLayer;

public final class UniformLightSnapshot extends DataLayer {
    private static final UniformLightSnapshot[] VALUES = new UniformLightSnapshot[16];

    static {
        for (int value = 0; value < VALUES.length; value++) {
            VALUES[value] = new UniformLightSnapshot(value);
        }
    }

    private final int value;

    private UniformLightSnapshot(int value) {
        super(value);
        this.value = value;
    }

    public static DataLayer of(int value) {
        return VALUES[value];
    }

    @Override
    public byte[] getData() {
        byte[] data = new byte[DataLayer.SIZE];
        Arrays.fill(data, (byte) (value | value << 4));
        return data;
    }

    @Override
    public DataLayer copy() {
        return new DataLayer(value);
    }

    @Override
    public void set(int x, int y, int z, int value) {
        throw new UnsupportedOperationException("Voxy light snapshots are immutable");
    }

    @Override
    public void fill(int value) {
        throw new UnsupportedOperationException("Voxy light snapshots are immutable");
    }
}

