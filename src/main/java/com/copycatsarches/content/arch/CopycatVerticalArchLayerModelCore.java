package com.copycatsarches.content.arch;

import com.copycatsarches.arch.ModBlockStateProperties;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.AssemblyTransform;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

public class CopycatVerticalArchLayerModelCore extends AbstractArchModelCore {

    @Override
    protected int archLayers(BlockState state) {
        return state.getValue(ModBlockStateProperties.LAYERS);
    }

    @Override
    public AssemblyTransform archTransform(BlockState state) {
        Direction facing = state.getValue(ModBlockStateProperties.FACING);
        Half half = state.getValue(ModBlockStateProperties.HALF);
        int rot = (int) facing.toYRot();
        boolean flipX = half == Half.TOP;
        return t -> t.flipX(flipX).rotateZ(-90).rotateY(rot);
    }
}
