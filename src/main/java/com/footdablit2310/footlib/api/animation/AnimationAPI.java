package com.footdablit2310.footlib.api.animation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Matrix4d;

import java.util.Map;

/** Public entry point for playing and querying named-anchor OBJ animations. */
public final class AnimationAPI {
    private AnimationAPI() {}

    /** Starts an animation immediately on the logical server. */
    public static boolean play(BlockEntity blockEntity, String animationName) {
        if (!(blockEntity instanceof FootAnimatedBlockEntity animated)) return false;
        if (animationName == null || animationName.isBlank()) return false;
        Level level = blockEntity.getLevel();
        if (level == null || level.isClientSide()) return false;

        animated.footlib$getAnimationData().play(animationName, level.getGameTime());
        notifyChanged(blockEntity, level);
        return true;
    }

    public static String getLastAnimation(BlockEntity blockEntity) {
        return blockEntity instanceof FootAnimatedBlockEntity animated
                ? animated.footlib$getAnimationData().lastAnimationName()
                : "";
    }

    /** Returns world-space transforms keyed by the MTL material animation index. */
    public static Map<Integer, Matrix4d> getPose(BlockEntity blockEntity, float partialTick) {
        if (!(blockEntity instanceof FootAnimatedBlockEntity animated)) return Map.of();
        Level level = blockEntity.getLevel();
        if (level == null || !level.isClientSide()) return Map.of();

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
