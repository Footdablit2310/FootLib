package com.footdablit2310.footlib.api.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Base renderer for animated block entities. The block's normal baked-model
 * rendering must be suppressed (for example with RenderShape.INVISIBLE), because
 * this renderer draws that model with the evaluated per-instance OBJ pose.
 */
public abstract class FootAnimatedBlockEntityRenderer<T extends FootAnimatedBlockEntity>
        implements BlockEntityRenderer<T> {

    protected FootAnimatedBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(
            T blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        BlockState state = blockEntity.getBlockState();
        if (blockEntity.getLevel() == null) return;

        BakedModel baseModel = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        var pose = AnimationAPI.getPose(blockEntity, partialTick);
        BakedModel animatedModel = AnimationRenderHelper.wrap(baseModel, pose);

        ModelData modelData = baseModel.getModelData(
                blockEntity.getLevel(),
                blockEntity.getBlockPos(),
                state,
                ModelData.EMPTY
        );
        RenderType renderType = getRenderType(blockEntity, state);
        var random = RandomSource.create();
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(
                poseStack.last(),
                bufferSource.getBuffer(renderType),
                state,
                animatedModel,
                1.0F, 1.0F, 1.0F,
                packedLight,
                packedOverlay,
                modelData,
                renderType
        );
    }

    /** Override for translucent or cutout animated block models. */
    protected RenderType getRenderType(T blockEntity, BlockState state) {
        return RenderType.solid();
    }
}
