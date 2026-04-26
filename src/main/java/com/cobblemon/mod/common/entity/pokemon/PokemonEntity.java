package com.cobblemon.mod.common.entity.pokemon;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;

public abstract class PokemonEntity extends PathfinderMob {
    protected PokemonEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }
}
