package io.github.nabs.voxyheight;

import java.util.concurrent.atomic.LongAdder;
import me.cortex.voxy.commonImpl.WorldIdentifier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.network.chat.Component;

public final class VoxyHeightStats implements ClientModInitializer {
    public static final LongAdder UNIFORM_AIR = new LongAdder();
    public static final LongAdder COMPACT_LIGHT = new LongAdder();

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                ClientCommands.literal("nabsvoxy").then(ClientCommands.literal("stats").executes(ctx -> {
                    var source = ctx.getSource();
                    var world = WorldIdentifier.ofEngineNullable(source.getClient().level);
                    String limit = world != null && ((HeightStorageBudget) world.storage).nabs$usesExpandedBudget()
                            ? Integer.toString(HeightStorageBudget.EXPANDED_CACHE_LIMIT) : "default";
                    var heap = Runtime.getRuntime();
                    long heapUsed = (heap.totalMemory() - heap.freeMemory()) >> 20;
                    long heapMax = heap.maxMemory() >> 20;
                    String queue = world != null && world.instanceIn != null
                            ? Integer.toString(world.instanceIn.getIngestService().getTaskCount()) : "unavailable";
                    source.sendFeedback(Component.literal("Voxy Height Compat (this session) | uniform air: "
                            + UNIFORM_AIR.sum() + " | compacted light snapshots: " + COMPACT_LIGHT.sum()
                            + " | ingest queue: " + queue + " | spare cache limit: " + limit
                            + " | heap MiB: " + heapUsed + "/" + heapMax));
                    return 1;
                }))));
    }
}



