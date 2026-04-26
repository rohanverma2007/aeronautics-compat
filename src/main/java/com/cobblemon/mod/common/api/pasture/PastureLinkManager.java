package com.cobblemon.mod.common.api.pasture;

import net.minecraft.server.level.ServerPlayer;

public final class PastureLinkManager {
    public static final PastureLinkManager INSTANCE = new PastureLinkManager();
    private PastureLinkManager() {}
    public static PastureLink getLinkByPlayer(ServerPlayer player) { return null; }
}
