package com.footdablit2310.footlib.api.animation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Map;

/** Public entry point for playing and querying FootLib OBJ animations. */
public final class AnimationAPI {
    private AnimationAPI() {}

    /**
     * Starts an animation immediately.
     *
     * The server stores only the animation name and start game-time. The animation
     * definition and its endstate are loaded from the client resource JSON.
     */
    public static boolean play(BlockEntity blockEntity, String animationName) {
        if (!(blockEntity instanceof FootAnimatedBlockEntity animated)) return false;
        if (animationName == null || animationName.isBlank()) return false;

        Level level = blockEntity.getLevel();
        if (level == null || level.isClientSide()) return false;

        animated.footlib$getAnimationData().play(animationName, level.getGameTime());
        notifyChanged(blockEntity, level);
        return true;
    }

    /** Returns the most recently requested animation name, even after it has ended. */
    public static String getLastAnimation(BlockEntity blockEntity) {
        return blockEntity instanceof FootAnimatedBlockEntity animated
                ? animated.footlib$getAnimationData().lastAnimationName()
                : "";
    }

    /**
     * Returns the current per-instance pose. Call on the logical client, where
     * animation JSON resources are available.
     */
    public static Map<Integer, AnimationTransform> getPose(
            BlockEntity blockEntity,
            float partialTick
    ) {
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
