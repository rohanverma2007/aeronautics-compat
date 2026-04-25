package sh.rsap.aeronauticscompat.compat;

import com.mojang.logging.LogUtils;
import net.minecraft.core.Position;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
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

    /** Reflective handle on {@code ActiveSableCompanion.getAllIntersecting(Level, BoundingBox3dc)}. */
    private static volatile Method GET_ALL_INTERSECTING_METHOD;

    /** {@code BoundingBox3d(double, double, double, double, double, double)} ctor handle. */
    private static volatile Constructor<?> BB3D_CTOR;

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

            return resolvePlotChunkBoundsForSubLevel(subLevel);
        } catch (Throwable t) {
            return null;
        }
    }

    public static List<ChunkPos> getTrackingPlotChunks(Entity entity) {
        int[] bounds = getTrackingPlotChunkBounds(entity);
        if (bounds == null) return Collections.emptyList();
        ArrayList<ChunkPos> out = new ArrayList<>();
        for (int x = bounds[0]; x <= bounds[2]; x++) {
            for (int z = bounds[1]; z <= bounds[3]; z++) {
                out.add(new ChunkPos(x, z));
            }
        }
        return out;
    }

    public static List<ChunkPos> getNearbyPlotChunks(Level level, Vec3 center, double searchRadius) {
        if (INSTANCE == null) return Collections.emptyList();

        try {
            Method getAll = GET_ALL_INTERSECTING_METHOD;
            if (getAll == null) {
                // Resolve once. The signature is getAllIntersecting(Level, BoundingBox3dc).
                for (Method m : INSTANCE.getClass().getMethods()) {
                    if ("getAllIntersecting".equals(m.getName())
                            && m.getParameterCount() == 2
                            && m.getParameterTypes()[0] == Level.class) {
                        getAll = m;
                        getAll.setAccessible(true);
                        GET_ALL_INTERSECTING_METHOD = getAll;
                        break;
                    }
                }
                if (getAll == null) return Collections.emptyList();
            }

            // Build a BoundingBox3d covering [center - r, center + r].
            // The interface BoundingBox3dc has a concrete impl BoundingBox3d
            // in the same package; walk the name to find it.
            Constructor<?> ctor = BB3D_CTOR;
            if (ctor == null) {
                Class<?> bbCls = getAll.getParameterTypes()[1];
                String name = bbCls.getName();
                if (name.endsWith("c")) name = name.substring(0, name.length() - 1);
                Class<?> concrete = Class.forName(name);
                ctor = concrete.getConstructor(double.class, double.class, double.class,
                        double.class, double.class, double.class);
                ctor.setAccessible(true);
                BB3D_CTOR = ctor;
            }

            Object bb = ctor.newInstance(
                    center.x - searchRadius, center.y - searchRadius, center.z - searchRadius,
                    center.x + searchRadius, center.y + searchRadius, center.z + searchRadius
            );

            Object iterable = getAll.invoke(INSTANCE, level, bb);
            if (!(iterable instanceof Iterable<?>)) return Collections.emptyList();

            ArrayList<ChunkPos> out = new ArrayList<>();
            for (Object subLevel : (Iterable<?>) iterable) {
                int[] bounds = resolvePlotChunkBoundsForSubLevel(subLevel);
                if (bounds == null) continue;
                for (int cx = bounds[0]; cx <= bounds[2]; cx++) {
                    for (int cz = bounds[1]; cz <= bounds[3]; cz++) {
                        out.add(new ChunkPos(cx, cz));
                    }
                }
            }
            return out;
        } catch (Throwable t) {
            return Collections.emptyList();
        }
    }

    private static int[] resolvePlotChunkBoundsForSubLevel(Object subLevel) throws Exception {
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

        return new int[] {
                blockMinX >> 4,
                blockMinZ >> 4,
                blockMaxX >> 4,
                blockMaxZ >> 4
        };
    }
}
