package com.copycatsarches.content.arch;

import com.copycatsarches.arch.ModBlockStateProperties;
import com.copycatsplus.copycats.CCBlockStateProperties.Side;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.AssemblyTransform;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

public class CopycatArchLayerModelCore extends AbstractArchModelCore {

    @Override
    protected int archLayers(BlockState state) {
        return state.getValue(ModBlockStateProperties.LAYERS);
    }

    @Override
    public AssemblyTransform archTransform(BlockState state) {
        Direction facing = state.getValue(ModBlockStateProperties.FACING);
        Half half = state.getValue(ModBlockStateProperties.HALF);
        Side side = state.getValue(ModBlockStateProperties.SIDE);
        int rot = (int) facing.toYRot();
        boolean flipY = half == Half.TOP;
        boolean flipX = side == Side.RIGHT;
        return t -> t.flipX(flipX).flipY(flipY).rotateY(rot);
    }
}
