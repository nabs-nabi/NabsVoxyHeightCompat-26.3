package io.github.nabs.voxyheight.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.nabs.voxyheight.HeightStorageBudget;
import me.cortex.voxy.common.config.section.SectionStorage;
import me.cortex.voxy.common.world.WorldEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = WorldEngine.class, remap = false)
abstract class VoxyWorldCacheBudgetMixin {
    @ModifyArg(method = "<init>(Lme/cortex/voxy/common/config/section/SectionStorage;"
            + "Lme/cortex/voxy/commonImpl/VoxyInstance;)V", index = 2, at = @At(value = "INVOKE",
            target = "Lme/cortex/voxy/common/world/ActiveSectionTracker;<init>"
                    + "(ILme/cortex/voxy/common/world/ActiveSectionTracker$SectionLoader;"
                    + "ILme/cortex/voxy/common/world/WorldEngine;)V"))
    private int nabs$limitSecondaryCache(int original, @Local(argsOnly = true) SectionStorage storage) {
        return ((HeightStorageBudget) storage).nabs$usesExpandedBudget()
                ? Math.min(original, HeightStorageBudget.EXPANDED_CACHE_LIMIT) : original;
    }
}

