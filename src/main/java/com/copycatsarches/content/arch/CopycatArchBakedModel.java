package com.copycatsarches.content.arch;

import com.copycatsarches.arch.ArchCurveCTHelper;
import com.copycatsarches.arch.ArchPart;
import com.copycatsarches.arch.ModBlockStateProperties;
import com.copycatsplus.copycats.foundation.copycat.ICopycatBlockEntity;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.AssemblyTransform;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.neoforge.CopycatRenderContextNeoForge.CopycatBakedQuad;
import com.copycatsplus.copycats.foundation.copycat.model.neoforge.CopycatModelNeoForge;
import com.copycatsplus.copycats.utility.neoforge.ModelDataUtils;
import com.simibubi.create.AllBlocks;
import net.createmod.ponder.render.VirtualRenderHelper;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Custom {@link CopycatModelNeoForge} for arch copycats that evaluates Create connected textures
 * along curved multi-block inner surfaces and pixel step risers independently from outer flat faces.
 */
public class CopycatArchBakedModel extends CopycatModelNeoForge {

    private static final ModelProperty<ModelData> CURVE_DATA_PROPERTY = new ModelProperty<>();
    private static final ModelProperty<ModelData> RISER_DATA_PROPERTY = new ModelProperty<>();

    private final AbstractArchModelCore archCore;

    public CopycatArchBakedModel(BakedModel originalModel, AbstractArchModelCore core) {
        super(originalModel, core, false);
        this.archCore = core;
    }

    @Override
    public ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter world, BlockPos pos, BlockState state,
                                             ModelData blockEntityData) {
        ModelData.Builder res = super.gatherModelData(builder, world, pos, state, blockEntityData);
        if (VirtualRenderHelper.isVirtual(blockEntityData)
                || !(state.getBlock() instanceof AbstractCopycatArchBlock archBlock)
                || !archBlock.isCTEnabled(state, world, pos)) {
            return res;
        }

        BlockEntity rawBe = world.getBlockEntity(pos);
        if (!(rawBe instanceof ICopycatBlockEntity selfBE)) {
            return res;
        }
        BlockState material = selfBE.getMaterial();
        if (AllBlocks.COPYCAT_BASE.has(material)) {
            return res;
        }

        ArchPart part = state.getValue(ModBlockStateProperties.ARCH_PART);
        double edgeVoxels = archBlock.getEdgeVoxels(state);
        boolean pixel = archBlock.isPixelArch();
        if (part.isPureSolid(edgeVoxels, pixel)) {
            return res;
        }

        ModelData baseSnapshot = res.build();
        AssemblyTransform xform = archCore.archTransform(state);
        ModelData virtualBeData = ModelDataUtils.mergeData(blockEntityData, VirtualRenderHelper.VIRTUAL_DATA).build();

        Set<BlockPos> curveNeighbors = ArchCurveCTHelper.collectTreadTangentPositions(
                world, pos, state, xform, part, edgeVoxels, pixel, material);
        if (!curveNeighbors.isEmpty()) {
            ModelData curveModelData = buildVirtualModelData(world, pos, state, rawBe, virtualBeData, curveNeighbors);
            if (curveModelData != null && !Objects.equals(getWrappedData(curveModelData), getWrappedData(baseSnapshot))) {
                res.with(CURVE_DATA_PROPERTY, curveModelData);
            }
        }

        if (pixel) {
            Set<BlockPos> riserNeighbors = ArchCurveCTHelper.collectRiserTangentPositions(
                    world, pos, state, xform, part, edgeVoxels, material);
            if (!riserNeighbors.isEmpty()) {
                ModelData riserModelData = buildVirtualModelData(world, pos, state, rawBe, virtualBeData, riserNeighbors);
                if (riserModelData != null && !Objects.equals(getWrappedData(riserModelData), getWrappedData(baseSnapshot))) {
                    res.with(RISER_DATA_PROPERTY, riserModelData);
                }
            }
        }

        return res;
    }

    @Nullable
    private ModelData buildVirtualModelData(BlockAndTintGetter world,
                                            BlockPos pos,
                                            BlockState state,
                                            BlockEntity rawBe,
                                            ModelData virtualBeData,
                                            Set<BlockPos> connectedPositions) {
        BlockAndTintGetter virtualWorld = ArchCurveCTHelper.createVirtualCTWorld(
                world, pos, state, rawBe, connectedPositions);
        ModelData.Builder tempBuilder = ModelData.builder();
        super.gatherModelData(tempBuilder, virtualWorld, pos, state, virtualBeData);
        return tempBuilder.build();
    }

    @Override
    protected @NotNull List<CopycatBakedQuad> getQuads(BlockState state, @NotNull RandomSource rand, @NotNull ModelData data, RenderType renderType) {
        ModelData curveData = data.get(CURVE_DATA_PROPERTY);
        ModelData riserData = data.get(RISER_DATA_PROPERTY);
        if ((curveData == null && riserData == null) || VirtualRenderHelper.isVirtual(data)) {
            return super.getQuads(state, rand, data, renderType);
        }

        List<CopycatBakedQuad> combined = new ArrayList<>();
        try {
            AbstractArchModelCore.setRenderPass(ArchModelHelper.ArchRenderPass.FLAT_ONLY);
            combined.addAll(super.getQuads(state, rand, data, renderType));

            AbstractArchModelCore.setRenderPass(ArchModelHelper.ArchRenderPass.CURVE_TREADS);
            combined.addAll(super.getQuads(state, rand, curveData != null ? curveData : data, renderType));

            if (state.getBlock() instanceof AbstractCopycatArchBlock arch && arch.isPixelArch()) {
                AbstractArchModelCore.setRenderPass(ArchModelHelper.ArchRenderPass.CURVE_RISERS);
                combined.addAll(super.getQuads(state, rand, riserData != null ? riserData : data, renderType));
            }
        } finally {
            AbstractArchModelCore.setRenderPass(ArchModelHelper.ArchRenderPass.ALL);
        }
        return combined;
    }
}
