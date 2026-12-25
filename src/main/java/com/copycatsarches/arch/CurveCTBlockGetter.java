package com.copycatsarches.arch;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

/**
 * Server-safe marker interface implemented by virtual curve CT worlds to guide connected texture lookups
 * along multi-block arch curves and pixel step risers.
 */
public interface CurveCTBlockGetter extends BlockAndTintGetter {

    boolean shouldConnectCurveCT(BlockPos pos);
}
