package io.github.nabs.voxyheight.mixin;

import io.github.nabs.voxyheight.HeightGeometry;

import me.cortex.voxy.commonImpl.WorldIdentifier;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Level.class)
abstract class VoxyLevelHeightMixin {
    @Inject(method = "<init>", at = @At("RETURN"), order = 1100)
    private void nabs$recordHeight(CallbackInfo ci) {
        Level level = (Level) (Object) this;
        if (!Level.OVERWORLD.equals(level.dimension())) {
            return;
        }
        WorldIdentifier id = WorldIdentifier.of(level);
        if (id != null) {
            ((HeightGeometry) id).nabs$heightRange(level.getMinSectionY(), level.getMaxSectionY());
        }
    }
}


