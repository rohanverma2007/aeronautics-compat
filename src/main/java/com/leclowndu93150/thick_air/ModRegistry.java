package com.leclowndu93150.thick_air;

import com.leclowndu93150.thick_air.capability.AirBubblePositions;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.neoforged.neoforge.attachment.AttachmentType;

import java.util.function.Supplier;

public final class ModRegistry {
    private ModRegistry() {}

    public static final Supplier<AttachmentType<AirBubblePositions>> AIR_BUBBLE_POSITIONS = () -> null;
}
