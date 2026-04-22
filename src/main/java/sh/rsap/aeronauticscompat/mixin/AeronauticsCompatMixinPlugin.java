package sh.rsap.aeronauticscompat.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Gates each mixin on the required target mod(s) being present. A mixin is
 * applied only if every marker class it depends on resolves.
 *
 * <p>If a required mod is missing the mixin is silently skipped — the rest
 * of AeronauticsCompat (config, logs, other mixins) keeps working.
 */
public class AeronauticsCompatMixinPlugin implements IMixinConfigPlugin {

    private static final String SABLE = "dev.ryanhcode.sable.sound.SoundInstanceDelegated";
    private static final String ETCHED = "gg.moonflower.etched.api.sound.StopListeningSound";
    private static final String WATERFRAMES = "me.srrapero720.waterframes.WaterFrames";
    private static final String CITADEL = "com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.AdvancedPathNavigate";

    /** Per-mixin marker-class requirements (all must resolve to apply). */
    private static final Map<String, String[]> REQUIREMENTS = Map.of(
            "sh.rsap.aeronauticscompat.mixin.etched.EtchedStopListeningSoundMixin",
            new String[]{SABLE, ETCHED},
            "sh.rsap.aeronauticscompat.mixin.waterframes.WaterFramesSableDistanceMixin",
            new String[]{SABLE, WATERFRAMES},
            "sh.rsap.aeronauticscompat.mixin.citadel.CitadelAdvancedPathNavigateMixin",
            new String[]{SABLE, CITADEL}
    );

    @Override
    public void onLoad(String mixinPackage) {
        ClassLoader cl = AeronauticsCompatMixinPlugin.class.getClassLoader();
        System.out.println("[AeronauticsCompat] Mod detection: "
                + "sable=" + resolves(SABLE, cl)
                + " etched=" + resolves(ETCHED, cl)
                + " waterframes=" + resolves(WATERFRAMES, cl)
                + " citadel=" + resolves(CITADEL, cl));
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String[] markers = REQUIREMENTS.get(mixinClassName);
        if (markers == null) return true;
        ClassLoader cl = AeronauticsCompatMixinPlugin.class.getClassLoader();
        for (String m : markers) {
            if (!resolves(m, cl)) return false;
        }
        return true;
    }

    private static boolean resolves(String fqn, ClassLoader cl) {
        // IMPORTANT: don't use Class.forName here — it *defines* the class even
        // with initialize=false, which trips Mixin's "target loaded too early"
        // check if we happen to probe a class that another mixin wants to
        // transform. getResource only looks for the .class file on the
        // classpath; it does not load it.
        String resource = fqn.replace('.', '/') + ".class";
        return cl.getResource(resource) != null;
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String t, ClassNode c, String m, IMixinInfo i) {}
    @Override public void postApply(String t, ClassNode c, String m, IMixinInfo i) {}
}
