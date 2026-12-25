package com.copycatsarches.content.arch;

import com.copycatsarches.arch.ModBlockStateProperties;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.AssemblyTransform;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public class CopycatVerticalArchModelCore extends AbstractArchModelCore {

    @Override
    public AssemblyTransform archTransform(BlockState state) {
        Direction facing = state.getValue(ModBlockStateProperties.FACING);
        int rot = (int) facing.toYRot();
        return t -> t.rotateZ(-90).rotateY(rot);
    }
}
