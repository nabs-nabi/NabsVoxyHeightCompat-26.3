package io.github.nabs.voxyheight.mixin;

import io.github.nabs.voxyheight.HeightGeometry;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.nabs.voxyheight.HeightStorageBudget;
import me.cortex.voxy.common.config.section.SectionStorage;
import me.cortex.voxy.client.VoxyClientInstance;
import me.cortex.voxy.commonImpl.WorldIdentifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = VoxyClientInstance.class, remap = false)
abstract class VoxyStorageHeightMixin {
    @ModifyExpressionValue(method = "createStorage", at = @At(value = "INVOKE",
            target = "Lme/cortex/voxy/commonImpl/WorldIdentifier;getWorldId()Ljava/lang/String;"))
    private String nabs$heightCache(String key, WorldIdentifier id) {
        return key + ((HeightGeometry) id).nabs$cacheSuffix();
    }

    @Inject(method = "createStorage", at = @At("RETURN"))
    private void nabs$applyBudget(WorldIdentifier id, CallbackInfoReturnable<SectionStorage> cir) {
        if (!((HeightGeometry) id).nabs$cacheSuffix().isEmpty()) {
            ((HeightStorageBudget) cir.getReturnValue()).nabs$useExpandedBudget();
        }
    }
}
