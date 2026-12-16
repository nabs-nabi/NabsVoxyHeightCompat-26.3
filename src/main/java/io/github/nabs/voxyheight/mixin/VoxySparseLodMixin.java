package io.github.nabs.voxyheight.mixin;

import io.github.nabs.voxyheight.HeightGeometry;

import me.cortex.voxy.common.voxelization.VoxelizedSection;
import me.cortex.voxy.common.world.WorldEngine;
import me.cortex.voxy.common.world.WorldUpdater;
import me.cortex.voxy.common.world.other.Mapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldUpdater.class, remap = false)
abstract class VoxySparseLodMixin {
    private static final int MIN_BLOCKS_FOR_SECTION_VOXEL = 64;

    @Inject(method = "insertUpdate", at = @At("HEAD"))
    private static void nabs$limitSparseSectionVoxels(WorldEngine world, VoxelizedSection section, CallbackInfo ci) {
        if (!HeightGeometry.isExtendedSection(section.y) || section.lvl0NonAirCount == 0
                || section.lvl0NonAirCount >= MIN_BLOCKS_FOR_SECTION_VOXEL) {
            return;
        }
        int coarsest = VoxelizedSection.getBaseIndexForLevel(WorldEngine.MAX_LOD_LAYER);
        section.section[coarsest] = Mapper.airWithLight(Mapper.getLightId(section.section[coarsest]));
    }
}


