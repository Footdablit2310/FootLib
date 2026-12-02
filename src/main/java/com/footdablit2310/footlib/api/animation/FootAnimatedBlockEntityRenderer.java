package com.footdablit2310.footlib.api.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Base renderer for blocks whose normal block rendering is disabled.
 * The renderer draws the complete baked OBJ model and applies the current
 * BlockEntity's animation transforms to indexed parts.
 */
public class FootAnimatedBlockEntityRenderer<T extends FootAnimatedBlockEntity>
        implements BlockEntityRenderer<T> {

    public FootAnimatedBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(
            T blockEntity,
            float partialTick,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        if (blockEntity.getLevel() == null) return;

        BlockState state = blockEntity.getBlockState();
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        RenderType renderType = ItemBlockRenderTypes.getRenderType(state, false);
        VertexConsumer consumer = bufferSource.getBuffer(renderType);
        Map<Integer, AnimationTransform> transforms = AnimationAPI.getPose(blockEntity, partialTick);

        for (Direction direction : Direction.values()) {
            renderQuads(blockEntity, model, state, direction, transforms,
                    consumer, poseStack, packedLight, packedOverlay);
        }
        renderQuads(blockEntity, model, state, null, transforms,
                consumer, poseStack, packedLight, packedOverlay);
    }

    private void renderQuads(
            T blockEntity,
            BakedModel model,
            BlockState state,
            Direction direction,
            Map<Integer, AnimationTransform> transforms,
            VertexConsumer consumer,
            PoseStack poseStack,
            int packedLight,
            int packedOverlay
    ) {
        RandomSource random = RandomSource.create(42L);
        for (BakedQuad original : model.getQuads(state, direction, random)) {
            BakedQuad quad = AnimationRenderHelper.animate(original, transforms);
            int tint = quad.getTintIndex() < 0
                    ? 0xFFFFFF
                    : Minecraft.getInstance().getBlockColors().getColor(
                            state, blockEntity.getLevel(), blockEntity.getBlockPos(), quad.getTintIndex()
                    );
            float red = ((tint >> 16) & 0xFF) / 255.0F;
            float green = ((tint >> 8) & 0xFF) / 255.0F;
            float blue = (tint & 0xFF) / 255.0F;
            consumer.putBulkData(
                    poseStack.last(), quad, red, green, blue, 1.0F, packedLight, packedOverlay
            );
        }
    }
}
