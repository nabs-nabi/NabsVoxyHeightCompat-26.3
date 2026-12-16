package io.github.nabs.voxyheight.mixin;

import io.github.nabs.voxyheight.VoxyIngestJob;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "me.cortex.voxy.common.world.service.VoxelIngestService$IngestSection", remap = false)
abstract class VoxyIngestJobMixin implements VoxyIngestJob {
    @Shadow @Final private int cy;
    @Shadow @Final private LevelChunkSection section;
    @Shadow @Final private DataLayer blockLight;
    @Shadow @Final private DataLayer skyLight;

    @Unique private boolean nabs$aboveRoof;

    @Override
    public void nabs$markAboveRoof() {
        nabs$aboveRoof = true;
    }

    @Override
    public boolean nabs$isAboveRoof() {
        return nabs$aboveRoof;
    }

    @Override public int nabs$sectionY() { return cy; }
    @Override public LevelChunkSection nabs$section() { return section; }
    @Override public DataLayer nabs$blockLight() { return blockLight; }
    @Override public DataLayer nabs$skyLight() { return skyLight; }
}
