package com.footdablit2310.footlib.api.animation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Map;

public final class AnimationAPI {
    private AnimationAPI() {}

    /** Starts an animation immediately on the server. */
    public static boolean play(BlockEntity blockEntity, String animationName) {
        if (!(blockEntity instanceof FootAnimatedBlockEntity animated)) return false;
        Level level = blockEntity.getLevel();
        if (level == null || level.isClientSide()) return false;

        AnimationDefinition definition = AnimationManager.get(blockEntity.getBlockState(), animationName);
        if (definition == null) return false;

        animated.footlib$getAnimationData().play(definition, level.getGameTime());
        notifyChanged(blockEntity, level);
        return true;
    }

    public static String getLastAnimation(BlockEntity blockEntity) {
        return blockEntity instanceof FootAnimatedBlockEntity animated
                ? animated.footlib$getAnimationData().lastAnimationName()
                : "";
    }

    public static Map<Integer, AnimationTransform> getPose(
            BlockEntity blockEntity,
            float partialTick
    ) {
        if (!(blockEntity instanceof FootAnimatedBlockEntity animated)) return Map.of();
        Level level = blockEntity.getLevel();
        if (level == null) return Map.of();

        AnimationData data = animated.footlib$getAnimationData();
        AnimationDefinition definition = AnimationManager.get(
                blockEntity.getBlockState(), data.lastAnimationName()
        );
        return data.evaluate(definition, level.getGameTime(), partialTick);
    }

    private static void notifyChanged(BlockEntity blockEntity, Level level) {
        blockEntity.setChanged();
        BlockPos pos = blockEntity.getBlockPos();
        level.sendBlockUpdated(pos, blockEntity.getBlockState(), blockEntity.getBlockState(), 3);
    }
}
