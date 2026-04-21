package sh.rsap.aeronauticscompat.compat;

import com.mojang.logging.LogUtils;
import net.minecraft.core.Position;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Reflective bridge to Sable's {@code SableCompanion}. We don't compile
 * against Sable; lookups short-circuit to a no-op when the class isn't
 * present so the mod stays loadable without Sable.
 */
public final class SableBridge {

    private static final Logger LOGGER = LogUtils.getLogger();

    private SableBridge() {}

    private static final String[] CANDIDATE_FQNS = {
            "dev.ryanhcode.sable.companion.SableCompanion",
            "dev.ryanhcode.sable.SableCompanion",
    };

    private static final Object INSTANCE;
    /** {@code double distanceSquaredWithSubLevels(Level, Position, Position)} */
    private static final Method DIST_SQ_METHOD;

    static {
        Object inst = null;
        Method dist = null;
        String foundFqn = null;

        for (String fqn : CANDIDATE_FQNS) {
            try {
                Class<?> cls = Class.forName(fqn);
                Field f = cls.getField("INSTANCE");
                f.setAccessible(true);
                inst = f.get(null);
                dist = cls.getMethod("distanceSquaredWithSubLevels",
                        Level.class, Position.class, Position.class);
                dist.setAccessible(true);
                foundFqn = fqn;
                break;
            } catch (Throwable ignored) {
                // try next FQN
            }
        }

        INSTANCE = inst;
        DIST_SQ_METHOD = dist;

        if (INSTANCE != null && DIST_SQ_METHOD != null) {
            LOGGER.info("[AeronauticsCompat] SableBridge bound to {}", foundFqn);
        } else {
            LOGGER.info("[AeronauticsCompat] SableBridge inactive (Sable not resolved).");
        }
    }

    public static boolean isAvailable() {
        return INSTANCE != null && DIST_SQ_METHOD != null;
    }

    /**
     * Compute the squared distance between two points including any sub-level
     * transforms. Returns {@code Double.NaN} when Sable isn't available — the
     * caller should fall back to vanilla distance in that case.
     */
    public static double distanceSquaredWithSubLevels(Level level, Position a, Position b) {
        if (!isAvailable()) return Double.NaN;
        try {
            return (Double) DIST_SQ_METHOD.invoke(INSTANCE, level, a, b);
        } catch (Throwable t) {
            return Double.NaN;
        }
    }
}
