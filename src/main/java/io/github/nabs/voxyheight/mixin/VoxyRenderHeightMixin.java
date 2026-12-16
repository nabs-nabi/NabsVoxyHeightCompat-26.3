package io.github.nabs.voxyheight.mixin;


import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "me.cortex.voxy.client.core.VoxyRenderSystem", remap = false)
abstract class VoxyRenderHeightMixin {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getMaxSectionY()I", remap = false))
    private int nabs$includeHighestSection(int inclusiveMaxSectionY) {
        // Voxy 0.2.21 subtracts one before converting to a render root, as if the bound were exclusive.
        return inclusiveMaxSectionY + 1;
    }
}


