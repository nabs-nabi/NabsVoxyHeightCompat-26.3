package io.github.nabs.voxyheight.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import io.github.nabs.voxyheight.HeightGeometry;
import io.github.nabs.voxyheight.HeightStorageBudget;
import io.github.nabs.voxyheight.UniformAirLight;
import io.github.nabs.voxyheight.UniformLightSnapshot;
import io.github.nabs.voxyheight.VoxyHeightStats;
import io.github.nabs.voxyheight.VoxyIngestJob;
import java.util.Arrays;
import java.util.ArrayList;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import me.cortex.voxy.common.thread.Service;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import java.util.concurrent.ConcurrentLinkedDeque;
import me.cortex.voxy.common.voxelization.ILightingSupplier;
import me.cortex.voxy.common.voxelization.VoxelizedSection;
import me.cortex.voxy.common.world.WorldEngine;
import me.cortex.voxy.common.world.other.Mapper;
import me.cortex.voxy.common.world.service.VoxelIngestService;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerRO;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = VoxelIngestService.class, remap = false)
abstract class VoxyIngestPerformanceMixin {
    @Inject(method = "enqueueIngest", at = @At("HEAD"))
    private void nabs$recordSectionRoof(WorldEngine world, LevelChunk chunk, CallbackInfoReturnable<Boolean> cir,
            @Share("highestBlockSection") LocalIntRef roof) {
        if (((HeightStorageBudget) world.storage).nabs$usesExpandedBudget()) {
            roof.set(chunk.getMinSectionY() + chunk.getHighestFilledSectionIndex());
        } else {
            roof.set(Integer.MAX_VALUE);
        }
    }

    @WrapOperation(method = "enqueueIngest", at = @At(value = "INVOKE",
            target = "Ljava/util/concurrent/ConcurrentLinkedDeque;add(Ljava/lang/Object;)Z"))
    private boolean nabs$markAboveRoof(ConcurrentLinkedDeque<?> queue, Object job, Operation<Boolean> original,
            @Share("pending") LocalRef<ArrayList<Object>> pending,
            @Share("highestBlockSection") LocalIntRef roof) {
        VoxyIngestJob input = (VoxyIngestJob) job;
        if (input.nabs$sectionY() > roof.get()) {
            input.nabs$markAboveRoof();
        }
        if (roof.get()==Integer.MAX_VALUE) return original.call(queue, job);
        if (pending.get()==null) pending.set(new ArrayList<>());
        return pending.get().add(job);
    }

    @Shadow @Final private ConcurrentLinkedDeque<Object> ingestQueue;
    @Shadow @Final private Service service;

    @WrapOperation(method="enqueueIngest",at=@At(value="INVOKE",
            target="Lme/cortex/voxy/common/thread/Service;execute()V"))
    private void nabs$defer(Service worker, Operation<Void> original,
            @Share("pending") LocalRef<ArrayList<Object>> pending) {
        if (pending.get()==null) original.call(worker);
    }

    // Order just this chunk. Older snapshots already queued stay ahead of newer ones.
    @Inject(method="enqueueIngest",at=@At("RETURN"))
    private void nabs$surfaceFirst(WorldEngine world, LevelChunk chunk, CallbackInfoReturnable<Boolean> result,
            @Share("pending") LocalRef<ArrayList<Object>> pending,
            @Share("highestBlockSection") LocalIntRef roof) {
        if (pending.get()==null) return;
        int top=roof.get();
        pending.get().sort(java.util.Comparator.comparingInt(j -> Math.abs(((VoxyIngestJob)j).nabs$sectionY()-top)));
        for (Object job:pending.get()) {
            ingestQueue.add(job);
            try { service.execute(); }
            catch (RuntimeException failure) {
                if (ingestQueue.removeLastOccurrence(job)) world.releaseRef();
                else throw failure;
            }
        }
    }

    @WrapOperation(method = "enqueueIngest", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/DataLayer;copy()Lnet/minecraft/world/level/chunk/DataLayer;"))
    private DataLayer nabs$copyUniformLight(DataLayer light, Operation<DataLayer> original,
            @Share("highestBlockSection") LocalIntRef roof) {
        if (roof.get() == Integer.MAX_VALUE) {
            return original.call(light);
        }
        int value = nabs$uniformValue(light);
        if (value >= 0) {
            VoxyHeightStats.COMPACT_LIGHT.increment();
            return UniformLightSnapshot.of(value);
        }
        return original.call(light);
    }

    @Unique
    private static int nabs$uniformValue(DataLayer light) {
        if (light == null) {
            return 0;
        }
        if (light.isDefinitelyHomogenous()) {
            return light.get(0, 0, 0);
        }
        // A materialized layer already owns a byte array. This read does not allocate.
        byte[] packed = light.getData();
        int first = packed[0] & 255;
        return (first & 15) == (first >> 4)
                && Arrays.equals(packed, 0, packed.length - 1, packed, 1, packed.length) ? first & 15 : -1;
    }

    @Inject(method = "getLightingSupplier", at = @At("HEAD"), cancellable = true)
    private static void nabs$useUniformLighting(@Coerce Object job, CallbackInfoReturnable<ILightingSupplier> cir) {
        VoxyIngestJob input = (VoxyIngestJob) job;
        if (input.nabs$section().getStates().bitsPerEntry()!=0) {
            return;
        }
        int block = nabs$uniformValue(input.nabs$blockLight());
        if (block < 0) {
            return;
        }
        int sky = nabs$uniformValue(input.nabs$skyLight());
        if (sky >= 0) {
            cir.setReturnValue(new UniformAirLight((byte) (block << 4 | sky)));
        }
    }

    @WrapOperation(method = "processJob", at = @At(value = "INVOKE",
            target = "Lme/cortex/voxy/common/voxelization/WorldConversionFactory;convert("
                    + "Lme/cortex/voxy/common/voxelization/VoxelizedSection;Lme/cortex/voxy/common/world/other/Mapper;"
                    + "Lnet/minecraft/world/level/chunk/PalettedContainer;Lnet/minecraft/world/level/chunk/PalettedContainerRO;"
                    + "Lme/cortex/voxy/common/voxelization/ILightingSupplier;)Lme/cortex/voxy/common/voxelization/VoxelizedSection;"))
    private VoxelizedSection nabs$fillUniformAir(VoxelizedSection work, Mapper mapper,
            PalettedContainer<BlockState> blocks, PalettedContainerRO<Holder<Biome>> biomes,
            ILightingSupplier lighting, Operation<VoxelizedSection> original, @Share("uniformAir") LocalBooleanRef fast) {
        if (lighting instanceof UniformAirLight uniform && !blocks.maybeHas(state -> !state.isAir())) {
            Arrays.fill(work.section, Mapper.airWithLight(Byte.toUnsignedInt(uniform.value())));
            work.lvl0NonAirCount = 0;
            fast.set(true);
            VoxyHeightStats.UNIFORM_AIR.increment();
            return work;
        }
        if (lighting instanceof UniformAirLight light && blocks.bitsPerEntry()==0 && biomes.bitsPerEntry()==0) {
            BlockState state=blocks.get(0,0,0);
            long value=mapper.getBaseId(light.value(),state,biomes.get(0,0,0));
            if (mapper.getBlockStateOpacity(value)==15) {
                Arrays.fill(work.section,value);
                work.lvl0NonAirCount=4096;
                fast.set(true);
                return work;
            }
        }
        return original.call(work, mapper, blocks, biomes, lighting);
    }

    @WrapOperation(method = "processJob", at = @At(value = "INVOKE",
            target = "Lme/cortex/voxy/common/voxelization/WorldVoxilizedSectionMipper;mipSection("
                    + "Lme/cortex/voxy/common/voxelization/VoxelizedSection;Lme/cortex/voxy/common/world/other/Mapper;)V"))
    private void nabs$skipUniformMip(VoxelizedSection work, Mapper mapper, Operation<Void> original,
            @Share("uniformAir") LocalBooleanRef fast) {
        if (!fast.get()) {
            original.call(work, mapper);
        }
    }
}


