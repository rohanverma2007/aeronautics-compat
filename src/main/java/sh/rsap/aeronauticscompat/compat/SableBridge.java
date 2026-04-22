package sh.rsap.aeronauticscompat.compat;

import com.mojang.logging.LogUtils;
import net.minecraft.core.Position;
import net.minecraft.world.entity.Entity;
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
    /** {@code SubLevel getContaining(Entity)} */
    private static final Method GET_CONTAINING_ENTITY_METHOD;

    static {
        Object inst = null;
        Method dist = null;
        Method getContainingEntity = null;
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
                // getContaining(Entity) lives on ActiveSableCompanion (the runtime
                // subclass of SableCompanion). Best-effort lookup against the
                // resolved instance class.
                try {
                    getContainingEntity = inst.getClass().getMethod("getContaining", Entity.class);
                    getContainingEntity.setAccessible(true);
                } catch (NoSuchMethodException ignored) {
                    // older Sable without this overload — leave as null
                }
                foundFqn = fqn;
                break;
            } catch (Throwable ignored) {
                // try next FQN
            }
        }

        INSTANCE = inst;
        DIST_SQ_METHOD = dist;
        GET_CONTAINING_ENTITY_METHOD = getContainingEntity;

        if (INSTANCE != null && DIST_SQ_METHOD != null) {
            LOGGER.info("[AeronauticsCompat] SableBridge bound to {} (membership-check={})",
                    foundFqn, GET_CONTAINING_ENTITY_METHOD != null);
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

    /**
     * Whether the given entity is currently inside a Sable sub-level (i.e.
     * standing on a contraption / ship). Used by the Citadel pathfinding
     * guard to avoid rejecting legitimate paths between two entities that
     * are both on the same contraption — those endpoints have huge
     * world-space coords by design and would otherwise look identical to
     * the sub-level entity bleed-through that the guard exists to catch.
     *
     * <p>Returns {@code false} if Sable isn't loaded, the membership lookup
     * isn't available, or the call throws — all of which are fail-safe:
     * the caller will then fall back to the conservative distance check.
     */
    public static boolean isInSubLevel(Entity entity) {
        if (entity == null || GET_CONTAINING_ENTITY_METHOD == null) return false;
        try {
            return GET_CONTAINING_ENTITY_METHOD.invoke(INSTANCE, entity) != null;
        } catch (Throwable t) {
            return false;
        }
    }
}
