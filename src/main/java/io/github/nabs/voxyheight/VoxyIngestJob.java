package io.github.nabs.voxyheight;

import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunkSection;

public interface VoxyIngestJob {
    int nabs$sectionY();
    void nabs$markAboveRoof();
    boolean nabs$isAboveRoof();
    LevelChunkSection nabs$section();
    DataLayer nabs$blockLight();
    DataLayer nabs$skyLight();
}
