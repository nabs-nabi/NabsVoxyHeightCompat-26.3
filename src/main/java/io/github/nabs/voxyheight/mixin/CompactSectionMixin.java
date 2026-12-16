package io.github.nabs.voxyheight.mixin;
import java.util.Arrays;
import me.cortex.voxy.common.world.WorldSection;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=WorldSection.class, remap=false)
abstract class CompactSectionMixin {
    @Shadow long[] data;
    @Unique private long nabs$value;
    // The tracker has exclusively retired this section before publishing to its LRU.
    @Inject(method="trySetFreed",at=@At("RETURN"))
    private void nabs$compact(CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && data!=null &&
                Arrays.equals(data,0,data.length-1,data,1,data.length)) {
            nabs$value=data[0];
            data=null;
        }
    }
    @Inject(method="primeForReuse",at=@At("HEAD"))
    private void nabs$expand(CallbackInfo ci) {
        if (data==null) {
            data=new long[WorldSection.SECTION_VOLUME];
            Arrays.fill(data,nabs$value);
        }
    }
    @Inject(method="_releaseArray",at=@At("HEAD"),cancellable=true)
    private void nabs$skipMissingArray(CallbackInfo ci) {
        if (data==null) ci.cancel();
    }
}
