package sh.rsap.aeronauticscompat.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class AeronauticsCompatMixinPlugin implements IMixinConfigPlugin {

    private static final String SABLE = "dev.ryanhcode.sable.sound.SoundInstanceDelegated";
    private static final String ETCHED = "gg.moonflower.etched.api.sound.StopListeningSound";
    private static final String WATERFRAMES = "me.srrapero720.waterframes.WaterFrames";
    private static final String CITADEL = "com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.AdvancedPathNavigate";
    private static final String THICK_AIR = "com.leclowndu93150.thick_air.api.AirQualityHelper";
    private static final String BITS_N_BOBS = "com.kipti.bnb.content.cogwheel_chain.block.CogwheelChainBlockEntity";
    private static final String SIMULATED = "dev.simulated_team.simulated.util.SimAssemblyHelper";
    private static final String PNEUMATIC_CRAFT = "me.desht.pneumaticcraft.common.block.entity.utility.SentryTurretBlockEntity";
    private static final String COBBLEMON = "com.cobblemon.mod.common.api.storage.pc.link.ProximityPCLink";
    private static final String STORAGE_DRAWERS = "com.jaquadro.minecraft.storagedrawers.util.WorldUtils";
    private static final String CHAMELEON = "com.texelsaurus.minecraft.chameleon.util.WorldUtils";
    private static final String CAMERA = "de.maxhenkel.camera.entities.ImageEntity";

    /** Per-mixin marker-class requirements (all must resolve to apply). */
    private static final Map<String, String[]> REQUIREMENTS = Map.ofEntries(
        Map.entry("sh.rsap.aeronauticscompat.mixin.etched.EtchedStopListeningSoundMixin",
                new String[]{SABLE, ETCHED}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.waterframes.WaterFramesSableDistanceMixin",
                new String[]{SABLE, WATERFRAMES}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.citadel.CitadelAdvancedPathNavigateMixin",
                new String[]{SABLE, CITADEL}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.thickair.ThickAirAirQualityHelperMixin",
                new String[]{SABLE, THICK_AIR}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.sable.SubLevelAssemblyHelperMixin",
                new String[]{SABLE, BITS_N_BOBS}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.simulated.SimAssemblyHelperMixin",
                new String[]{SABLE, SIMULATED, BITS_N_BOBS}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.bitsnbobs.CogwheelChainBlockEntityMixin",
                new String[]{SABLE, BITS_N_BOBS}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.pneumaticcraft.SentryTurretEntitySelectorMixin",
                new String[]{SABLE, PNEUMATIC_CRAFT}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.pneumaticcraft.MovingSoundMinigunMixin",
                new String[]{SABLE, PNEUMATIC_CRAFT}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.pneumaticcraft.AbstractPneumaticCraftBlockMixin",
                new String[]{SABLE, PNEUMATIC_CRAFT}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.sable.ClientPacketListenerMixin",
                new String[]{SABLE}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.cobblemon.ProximityPCLinkMixin",
                new String[]{SABLE, COBBLEMON}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.cobblemon.PastureLinkManagerMixin",
                new String[]{SABLE, COBBLEMON}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.cobblemon.PokemonEntityRidingMixin",
                new String[]{SABLE, COBBLEMON}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.storagedrawers.StorageDrawersRayTraceMixin",
                new String[]{SABLE, STORAGE_DRAWERS}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.storagedrawers.ChameleonRayTraceMixin",
                new String[]{SABLE, CHAMELEON}),
        Map.entry("sh.rsap.aeronauticscompat.mixin.camera.CameraFrameAssemblyMixin",
                new String[]{SABLE, CAMERA})
    );
    @Override
    public void onLoad(String mixinPackage) {
        ClassLoader cl = AeronauticsCompatMixinPlugin.class.getClassLoader();
        System.out.println("[AeronauticsCompat] Mod detection: "
                + "sable=" + resolves(SABLE, cl)
                + " etched=" + resolves(ETCHED, cl)
                + " waterframes=" + resolves(WATERFRAMES, cl)
                + " citadel=" + resolves(CITADEL, cl)
                + " thick_air=" + resolves(THICK_AIR, cl)
                + " bnb=" + resolves(BITS_N_BOBS, cl)
                + " simulated=" + resolves(SIMULATED, cl)
                + " pneumaticcraft=" + resolves(PNEUMATIC_CRAFT, cl)
                + " cobblemon=" + resolves(COBBLEMON, cl)
                + " storagedrawers=" + resolves(STORAGE_DRAWERS, cl)
                + " chameleon=" + resolves(CHAMELEON, cl)
                + " camera=" + resolves(CAMERA, cl));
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
