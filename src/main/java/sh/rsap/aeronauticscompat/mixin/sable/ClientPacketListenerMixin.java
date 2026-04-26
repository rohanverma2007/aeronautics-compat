package sh.rsap.aeronauticscompat.mixin.sable;

import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {

    private static final int PLOT_CHUNK_THRESHOLD = 1_000_000;

    @Redirect(
            method = "handleForgetLevelChunk",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/ClientChunkCache;drop(Lnet/minecraft/world/level/ChunkPos;)V"
            )
    )
    private void aeronauticscompat$skipPlotChunkDrop(ClientChunkCache cache, ChunkPos chunkPos) {
        if (Math.abs(chunkPos.x) > PLOT_CHUNK_THRESHOLD || Math.abs(chunkPos.z) > PLOT_CHUNK_THRESHOLD) {
            return;
        }
        cache.drop(chunkPos);
    }
}
