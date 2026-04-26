package com.cobblemon.mod.common.api.storage.pc.link;

import net.minecraft.server.level.ServerPlayer;

public abstract class ProximityPCLink {
    public boolean isPermitted(ServerPlayer player) { return false; }
}
