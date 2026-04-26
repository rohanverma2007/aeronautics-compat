package sh.rsap.aeronauticscompat;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import sh.rsap.aeronauticscompat.compat.DeferredSoundQueue;

@EventBusSubscriber(modid = AeronauticsCompat.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class AeronauticsCompatClientEvents {

    private AeronauticsCompatClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        DeferredSoundQueue.drain();
    }
}
