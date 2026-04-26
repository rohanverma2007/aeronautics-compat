package me.desht.pneumaticcraft.common.block;

import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public abstract class AbstractPneumaticCraftBlock extends Block {
    protected AbstractPneumaticCraftBlock(Properties properties) {
        super(properties);
    }

    public void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean isMoving) {}
}
