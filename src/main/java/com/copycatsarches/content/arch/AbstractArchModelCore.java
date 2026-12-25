package com.copycatsarches.content.arch;

import com.copycatsarches.arch.ArchPart;
import com.copycatsarches.arch.ModBlockStateProperties;
import com.copycatsplus.copycats.foundation.copycat.model.CopycatModelCore;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.AssemblyTransform;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.CopycatRenderContext;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared {@link CopycatModelCore} base for arch and arch-layer variants supporting scoped pass rendering.
 */
public abstract class AbstractArchModelCore extends CopycatModelCore {

    private static final ThreadLocal<ArchModelHelper.ArchRenderPass> RENDER_PASS =
            ThreadLocal.withInitial(() -> ArchModelHelper.ArchRenderPass.ALL);

    public static ArchModelHelper.ArchRenderPass getRenderPass() {
        return RENDER_PASS.get();
    }

    public static void setRenderPass(ArchModelHelper.ArchRenderPass pass) {
        if (pass == null || pass == ArchModelHelper.ArchRenderPass.ALL) {
            RENDER_PASS.remove();
        } else {
            RENDER_PASS.set(pass);
        }
    }

    public abstract AssemblyTransform archTransform(BlockState state);

    protected int archLayers(BlockState state) {
        return 8;
    }

    protected double archEdgeVoxels(BlockState state) {
        if (state.getBlock() instanceof AbstractCopycatArchBlock arch) {
            return arch.getEdgeVoxels(state);
        }
        return state.hasProperty(ModBlockStateProperties.EDGE_LAYERS)
                ? state.getValue(ModBlockStateProperties.EDGE_LAYERS) * 2.0
                : state.getValue(ModBlockStateProperties.EDGE_PROFILE).edgeVoxels();
    }

    @Override
    public void emitCopycatQuads(String key, BlockState state, CopycatRenderContext context, BlockState material) {
        ArchPart part = state.getValue(ModBlockStateProperties.ARCH_PART);
        int layers = archLayers(state);
        double edgeVoxels = archEdgeVoxels(state);
        boolean pixel = state.getBlock() instanceof AbstractCopycatArchBlock arch && arch.isPixelArch();
        ArchModelHelper.assembleArch(context, archTransform(state), part, layers, edgeVoxels, pixel, enhanced, getRenderPass());
    }
}
