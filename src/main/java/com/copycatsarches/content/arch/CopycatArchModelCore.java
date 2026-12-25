package com.copycatsarches.content.arch;

import com.copycatsarches.arch.ModBlockStateProperties;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.AssemblyTransform;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

public class CopycatArchModelCore extends AbstractArchModelCore {

    @Override
    public AssemblyTransform archTransform(BlockState state) {
        Direction facing = state.getValue(ModBlockStateProperties.FACING);
        Half half = state.getValue(ModBlockStateProperties.HALF);
        int rot = (int) facing.toYRot();
        boolean flipY = half == Half.TOP;
        return t -> t.flipY(flipY).rotateY(rot);
    }
}
