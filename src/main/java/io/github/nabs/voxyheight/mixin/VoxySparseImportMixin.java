package io.github.nabs.voxyheight.mixin;

import io.github.nabs.voxyheight.HeightGeometry;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.serialization.Codec;
import java.util.BitSet;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import me.cortex.voxy.common.thread.ServiceManager;
import me.cortex.voxy.common.voxelization.VoxelizedSection;
import me.cortex.voxy.common.world.WorldEngine;
import me.cortex.voxy.common.world.WorldSection;
import me.cortex.voxy.common.world.WorldUpdater;
import me.cortex.voxy.common.world.other.Mapper;
import me.cortex.voxy.commonImpl.importers.WorldImporter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldImporter.class, remap = false)
abstract class VoxySparseImportMixin {
    @Shadow @Final private WorldEngine world;
    @Shadow @Final private Codec<PalettedContainer<BlockState>> blockStateCodec;
    @Unique private Tag nabs$airPalette;
    @Unique private static final ThreadLocal<VoxelizedSection> NABS_EMPTY =
            ThreadLocal.withInitial(VoxelizedSection::createEmpty);
    @Unique private int nabs$minSection;
    @Unique private int nabs$maxSection;
    @Unique private boolean nabs$expanded;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void nabs$recordBounds(WorldEngine engine, Level level, ServiceManager services,
            BooleanSupplier checker, CallbackInfo ci) {
        nabs$minSection = level.getMinSectionY();
        nabs$maxSection = level.getMaxSectionY();
        nabs$expanded = Level.OVERWORLD.equals(level.dimension())
                && (nabs$minSection < -4 || nabs$maxSection >= 20);
        if (nabs$expanded) {
            var empty = new LevelChunkSection(level.palettedContainerFactory());
            nabs$airPalette = blockStateCodec.encodeStart(NbtOps.INSTANCE, empty.getStates()).getOrThrow();
        }
    }

    @Inject(method = "importSectionNBT", at = @At("HEAD"), cancellable = true)
    private void nabs$rejectInvalidSection(int x, int y, int z, CompoundTag tag, CallbackInfo ci) {
        if (y < nabs$minSection || y > nabs$maxSection) {
            ci.cancel();
        }
    }

    @WrapOperation(method = "importChunkNBT", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/nbt/CompoundTag;getList(Ljava/lang/String;)Ljava/util/Optional;"))
    private Optional<ListTag> nabs$clearMissingSections(CompoundTag chunk, String name,
            Operation<Optional<ListTag>> original, CompoundTag input, int regionX, int regionZ) {
        Optional<ListTag> sections = original.call(chunk, name);
        if (!nabs$expanded || sections.isEmpty() || !"minecraft:full".equals(chunk.getStringOr("Status", ""))) {
            return sections;
        }
        int x = chunk.getIntOr("xPos", Integer.MIN_VALUE);
        int z = chunk.getIntOr("zPos", Integer.MIN_VALUE);
        if (x == Integer.MIN_VALUE || z == Integer.MIN_VALUE || x >> 5 != regionX || z >> 5 != regionZ) {
            return sections;
        }

        ListTag hydrated = nabs$preserveLightBelowRoof(sections.get());
        BitSet present = new BitSet(nabs$maxSection - nabs$minSection + 1);
        for (var tag : hydrated) {
            if (tag instanceof CompoundTag section && section.getCompound("block_states").isPresent()) {
                int y = section.getIntOr("Y", Integer.MIN_VALUE);
                if (y >= nabs$minSection && y <= nabs$maxSection) {
                    present.set(y - nabs$minSection);
                }
            }
        }
        nabs$eraseStaleVoxels(x, z, present);
        return Optional.of(hydrated);
    }

    @Unique
    private ListTag nabs$preserveLightBelowRoof(ListTag sections) {
        int lowestLightOnly = Integer.MAX_VALUE;
        for (Tag tag : sections) {
            if (tag instanceof CompoundTag section && nabs$isLightOnly(section)) {
                int y = section.getIntOr("Y", Integer.MIN_VALUE);
                if (y >= nabs$minSection && y <= nabs$maxSection) {
                    lowestLightOnly = Math.min(lowestLightOnly, y);
                }
            }
        }
        if (lowestLightOnly == Integer.MAX_VALUE) {
            return sections;
        }

        // Inspect the highest stored palettes first. Ordinary sections already follow Voxy's original path.
        CompoundTag[] blocksByHeight = new CompoundTag[nabs$maxSection - lowestLightOnly + 1];
        for (Tag tag : sections) {
            if (tag instanceof CompoundTag section) {
                int y = section.getIntOr("Y", Integer.MIN_VALUE);
                if (y >= lowestLightOnly && y <= nabs$maxSection) {
                    blocksByHeight[y - lowestLightOnly] = section.getCompound("block_states").orElse(null);
                }
            }
        }
        int roof = lowestLightOnly - 1;
        for (int i = blocksByHeight.length - 1; i >= 0; i--) {
            CompoundTag palette = blocksByHeight[i];
            if (palette != null && blockStateCodec.parse(NbtOps.INSTANCE, palette).result()
                    .filter(states -> states.maybeHas(state -> !state.isAir())).isPresent()) {
                roof = lowestLightOnly + i;
                break;
            }
        }
        if (roof < lowestLightOnly) {
            return sections;
        }

        ListTag hydrated = new ListTag();
        for (Tag tag : sections) {
            if (tag instanceof CompoundTag section && nabs$isLightOnly(section)) {
                int y = section.getIntOr("Y", Integer.MIN_VALUE);
                if (y >= nabs$minSection && y <= roof) {
                    var withAir = section.copy();
                    withAir.put("block_states", nabs$airPalette);
                    hydrated.add(withAir);
                    continue;
                }
            }
            hydrated.add(tag);
        }
        return hydrated;
    }

    @Unique
    private static boolean nabs$isLightOnly(CompoundTag section) {
        return !section.contains("block_states") && (section.contains("BlockLight") || section.contains("SkyLight"));
    }

    @Unique
    private void nabs$eraseStaleVoxels(int x, int z, BitSet present) {
        int level = WorldEngine.MAX_LOD_LAYER;
        int shift = level + 1;
        int width = 1 << shift;
        int mask = width - 1;
        for (int rootY = nabs$minSection >> shift; rootY <= nabs$maxSection >> shift; rootY++) {
            WorldSection cached = world.acquireIfExists(level, x >> shift, rootY, z >> shift);
            if (cached == null) {
                continue;
            }
            long stale = 0;
            try {
                var data = cached._unsafeGetRawDataArray();
                for (int localY = 0; localY < width; localY++) {
                    int y = (rootY << shift) + localY;
                    if (y >= nabs$minSection && y <= nabs$maxSection && HeightGeometry.isExtendedSection(y)
                            && !present.get(y - nabs$minSection)
                            && !Mapper.isAir(data[WorldSection.getIndex(x & mask, localY, z & mask)])) {
                        stale |= 1L << localY;
                    }
                }
            } finally {
                cached.release();
            }
            while (stale != 0) {
                int localY = Long.numberOfTrailingZeros(stale);
                stale &= stale - 1;
                int y = (rootY << shift) + localY;
                WorldUpdater.insertUpdate(world, NABS_EMPTY.get().setPosition(x, y, z).zero());
            }
        }
    }
}
