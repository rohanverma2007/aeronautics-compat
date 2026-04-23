package sh.rsap.aeronauticscompat;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;

/**
 * AeronauticsCompat entry point.
 *
 * <p>All of this mod's actual behavior lives in its mixins — see
 * {@code aeronauticscompat.mixins.json} and
 * {@link sh.rsap.aeronauticscompat.mixin.AeronauticsCompatMixinPlugin} for the
 * list of patches and their per-mod gates. This class just logs what's on the
 * classpath at common setup time so crash reports are easier to read.
 */
@Mod(AeronauticsCompat.MOD_ID)
public final class AeronauticsCompat {

    public static final String MOD_ID = "aeronauticscompat";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AeronauticsCompat(IEventBus bus, ModContainer container) {
        bus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        ModList mods = ModList.get();
        LOGGER.info("[AeronauticsCompat] Sable={} Etched={} WaterFrames={} Citadel={}",
                mods.isLoaded("sable"),
                mods.isLoaded("etched"),
                mods.isLoaded("waterframes"),
                mods.isLoaded("citadel"));
    }
}
