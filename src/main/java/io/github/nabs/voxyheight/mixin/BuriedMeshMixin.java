package io.github.nabs.voxyheight.mixin;
import me.cortex.voxy.client.core.rendering.building.*;
import me.cortex.voxy.common.world.*;
import me.cortex.voxy.common.world.other.Mapper;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=RenderDataFactory.class,remap=false)
abstract class BuriedMeshMixin {
    @Shadow @Final private WorldEngine world;
    @Inject(method="generateMesh",at=@At("HEAD"),cancellable=true)
    private void nabs$buried(WorldSection s,CallbackInfoReturnable<BuiltSection> out) {
        long first=s._unsafeGetRawDataArray()[0];
        int block=Mapper.getBlockId(first);
        if (Mapper.isAir(first) || !world.getMapper().getBlockStateFromBlockId(block).is(Blocks.STONE)) return;
        if (!io.github.nabs.voxyheight.Buried.enclosed(s,block,(x,y,z)->world.acquireIfExists(s.lvl,x,y,z))) return;
        out.setReturnValue(BuiltSection.emptyWithChildren(s.key,s.getNonEmptyChildren()));
    }
}

