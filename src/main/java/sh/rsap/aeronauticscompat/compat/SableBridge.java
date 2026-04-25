package sh.rsap.aeronauticscompat.compat;

import com.mojang.logging.LogUtils;
import net.minecraft.core.Position;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;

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

    /** {@code SubLevel getContaining(Entity)} — chunkPos-based lookup; null for entities at world-space coords. */
    private static final Method GET_CONTAINING_ENTITY_METHOD;

    private static final Method GET_TRACKING_OR_VEHICLE_METHOD;

    /** Reflective handle on {@code SubLevel.getPlot()} resolved lazily on first call. */
    private static volatile Method GET_PLOT_METHOD;

    /** Reflective handle on {@code LevelPlot.getBoundingBox()} resolved lazily on first call. */
    private static volatile Method GET_PLOT_BOUNDING_BOX_METHOD;

    /** Reflective handles for the bounding-box accessors. */
    private static volatile Method BB_MIN_X, BB_MIN_Z, BB_MAX_X, BB_MAX_Z;

    static {
        Object inst = null;
        Method dist = null;
        Method getContainingEntity = null;
        Method getTrackingOrVehicle = null;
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
                try {
                    getContainingEntity = inst.getClass().getMethod("getContaining", Entity.class);
                    getContainingEntity.setAccessible(true);
                } catch (NoSuchMethodException ignored) {}
                try {
                    getTrackingOrVehicle = inst.getClass().getMethod("getTrackingOrVehicleSubLevel", Entity.class);
                    getTrackingOrVehicle.setAccessible(true);
                } catch (NoSuchMethodException ignored) {}
                foundFqn = fqn;
                break;
            } catch (Throwable ignored) {}
        }

        INSTANCE = inst;
        DIST_SQ_METHOD = dist;
        GET_CONTAINING_ENTITY_METHOD = getContainingEntity;
        GET_TRACKING_OR_VEHICLE_METHOD = getTrackingOrVehicle;

        if (INSTANCE != null && DIST_SQ_METHOD != null) {
            LOGGER.info("[AeronauticsCompat] SableBridge bound to {} (membership-check={}, tracking={})",
                    foundFqn,
                    GET_CONTAINING_ENTITY_METHOD != null,
                    GET_TRACKING_OR_VEHICLE_METHOD != null);
        } else {
            LOGGER.info("[AeronauticsCompat] SableBridge inactive (Sable not resolved).");
        }
    }

    public static boolean isAvailable() {
        return INSTANCE != null && DIST_SQ_METHOD != null;
    }

    public static double distanceSquaredWithSubLevels(Level level, Position a, Position b) {
        if (!isAvailable()) return Double.NaN;
        try {
            return (Double) DIST_SQ_METHOD.invoke(INSTANCE, level, a, b);
        } catch (Throwable t) {
            return Double.NaN;
        }
    }

    public static boolean isInSubLevel(Entity entity) {
        if (entity == null || GET_CONTAINING_ENTITY_METHOD == null) return false;
        try {
            return GET_CONTAINING_ENTITY_METHOD.invoke(INSTANCE, entity) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    public static int[] getTrackingPlotChunkBounds(Entity entity) {
        if (entity == null || INSTANCE == null) return null;
        if (GET_TRACKING_OR_VEHICLE_METHOD == null) return null;

        try {
            Object subLevel = GET_TRACKING_OR_VEHICLE_METHOD.invoke(INSTANCE, entity);
            if (subLevel == null) return null;

            // Lazily resolve SubLevel.getPlot() and LevelPlot.getBoundingBox()
            // off the first non-null sub-level we see — works regardless of
            // whether Sable's class names change between versions, as long as
            // the API methods stay the same.
            Method getPlot = GET_PLOT_METHOD;
            if (getPlot == null) {
                getPlot = subLevel.getClass().getMethod("getPlot");
                getPlot.setAccessible(true);
                GET_PLOT_METHOD = getPlot;
            }
            Object plot = getPlot.invoke(subLevel);
            if (plot == null) return null;

            Method getBb = GET_PLOT_BOUNDING_BOX_METHOD;
            if (getBb == null) {
                getBb = plot.getClass().getMethod("getBoundingBox");
                getBb.setAccessible(true);
                GET_PLOT_BOUNDING_BOX_METHOD = getBb;
            }
            Object bb = getBb.invoke(plot);
            if (bb == null) return null;

            // BoundingBox3ic exposes minX/minZ/maxX/maxZ in BLOCK coords.
            // Resolve once.
            Method minX = BB_MIN_X, minZ = BB_MIN_Z, maxX = BB_MAX_X, maxZ = BB_MAX_Z;
            if (minX == null) {
                minX = bb.getClass().getMethod("minX");
                minZ = bb.getClass().getMethod("minZ");
                maxX = bb.getClass().getMethod("maxX");
                maxZ = bb.getClass().getMethod("maxZ");
                BB_MIN_X = minX; BB_MIN_Z = minZ; BB_MAX_X = maxX; BB_MAX_Z = maxZ;
            }
            int blockMinX = (Integer) minX.invoke(bb);
            int blockMinZ = (Integer) minZ.invoke(bb);
            int blockMaxX = (Integer) maxX.invoke(bb);
            int blockMaxZ = (Integer) maxZ.invoke(bb);

            // Block coords -> chunk coords (>> 4 each)
            return new int[] {
                    blockMinX >> 4,
                    blockMinZ >> 4,
                    blockMaxX >> 4,
                    blockMaxZ >> 4
            };
        } catch (Throwable t) {
            return null;
        }
    }

    public static List<ChunkPos> getTrackingPlotChunks(Entity entity) {
        int[] bounds = getTrackingPlotChunkBounds(entity);
        if (bounds == null) return Collections.emptyList();
        java.util.ArrayList<ChunkPos> out = new java.util.ArrayList<>();
        for (int x = bounds[0]; x <= bounds[2]; x++) {
            for (int z = bounds[1]; z <= bounds[3]; z++) {
                out.add(new ChunkPos(x, z));
            }
        }
        return out;
    }
}
