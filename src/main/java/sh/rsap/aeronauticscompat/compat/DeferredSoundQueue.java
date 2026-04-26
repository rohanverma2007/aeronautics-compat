package sh.rsap.aeronauticscompat.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;

public final class DeferredSoundQueue {

    private DeferredSoundQueue() {}

    /** Single deferred sound entry. */
    private record Entry(double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch) {}

    private static final Deque<Entry> QUEUE = new ArrayDeque<>();

    public static void enqueue(double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch) {
        QUEUE.addLast(new Entry(x, y, z, sound, source, volume, pitch));
    }

    public static void drain() {
        if (QUEUE.isEmpty()) return;

        ClientLevel level = Minecraft.getInstance().level;
        Player player = Minecraft.getInstance().player;
        if (level == null) {
            QUEUE.clear();
            return;
        }

        Entry entry;
        while ((entry = QUEUE.pollFirst()) != null) {
            level.playSound(player, entry.x, entry.y, entry.z, entry.sound, entry.source, entry.volume, entry.pitch);
        }
    }
}
