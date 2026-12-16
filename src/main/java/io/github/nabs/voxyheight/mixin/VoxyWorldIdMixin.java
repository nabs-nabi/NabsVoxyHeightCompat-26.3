package io.github.nabs.voxyheight.mixin;

import io.github.nabs.voxyheight.HeightGeometry;

import me.cortex.voxy.commonImpl.WorldIdentifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = WorldIdentifier.class, remap = false)
abstract class VoxyWorldIdMixin implements HeightGeometry {
    @Unique private String nabs$heightSuffix = "";

    @Override
    public void nabs$heightRange(int minSection, int maxSection) {
        if (minSection < -4 || maxSection >= 20) {
            nabs$heightSuffix = "-nabs-lod2-" + minSection + "_" + maxSection;
        }
    }

    @Override
    public String nabs$cacheSuffix() {
        return nabs$heightSuffix;
    }
}


