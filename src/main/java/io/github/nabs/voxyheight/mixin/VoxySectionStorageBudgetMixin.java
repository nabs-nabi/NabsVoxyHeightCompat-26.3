package io.github.nabs.voxyheight.mixin;

import io.github.nabs.voxyheight.HeightStorageBudget;
import me.cortex.voxy.common.config.section.SectionStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = SectionStorage.class, remap = false)
abstract class VoxySectionStorageBudgetMixin implements HeightStorageBudget {
    @Unique private boolean nabs$expandedBudget;

    @Override
    public void nabs$useExpandedBudget() {
        nabs$expandedBudget = true;
    }

    @Override
    public boolean nabs$usesExpandedBudget() {
        return nabs$expandedBudget;
    }
}

