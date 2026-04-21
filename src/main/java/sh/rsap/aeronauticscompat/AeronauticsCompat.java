package sh.rsap.aeronauticscompat;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;

@Mod(AeronauticsCompat.MOD_ID)
public final class AeronauticsCompat {

    public static final String MOD_ID = "aeronauticscompat";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final AeronauticsCompatConfig CONFIG;
    private static final ModConfigSpec CONFIG_SPEC;

    static {
        Pair<AeronauticsCompatConfig, ModConfigSpec> pair =
                new ModConfigSpec.Builder().configure(AeronauticsCompatConfig::new);
        CONFIG = pair.getLeft();
        CONFIG_SPEC = pair.getRight();
    }

    public AeronauticsCompat(IEventBus bus, ModContainer container) {
        bus.addListener(this::commonSetup);
        container.registerConfig(ModConfig.Type.CLIENT, CONFIG_SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        ModList mods = ModList.get();
        if (mods.isLoaded("etched")) {
            // Loaded reflectively so the class isn't linked when Etched is absent.
            try {
                Class.forName("sh.rsap.aeronauticscompat.etched.YoutubeSourceRegistrar")
                        .getMethod("register")
                        .invoke(null);
            } catch (Throwable t) {
                LOGGER.error("[AeronauticsCompat] Failed to register YouTube source", t);
            }
        } else {
            LOGGER.info("[AeronauticsCompat] Etched not present; YouTube source skipped.");
        }

        LOGGER.info("[AeronauticsCompat] Sable={} Etched={} WaterFrames={}",
                mods.isLoaded("sable"), mods.isLoaded("etched"), mods.isLoaded("waterframes"));
    }
}
