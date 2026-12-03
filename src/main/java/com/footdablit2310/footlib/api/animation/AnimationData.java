package com.footdablit2310.footlib.api.animation;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.joml.Matrix4d;

import java.util.Map;

/** Per-BlockEntity playback state; animation definitions remain client resource data. */
public final class AnimationData {
    public static final String NBT_KEY = "FootLibAnimation";

    private String lastAnimationName = "";
    private long startedAtGameTime;

    public String lastAnimationName() { return lastAnimationName; }
    public long startedAtGameTime() { return startedAtGameTime; }

    public void play(String animationName, long gameTime) {
        if (animationName == null || animationName.isBlank()) {
            throw new IllegalArgumentException("Animation name cannot be blank");
        }
        lastAnimationName = animationName;
        startedAtGameTime = gameTime;
    }

    public Map<Integer, Matrix4d> evaluate(
            AnimationDefinition definition,
            long gameTime,
            float partialTick
    ) {
        if (lastAnimationName.isBlank() || definition == null) return Map.of();

        double elapsed = Math.max(0.0,
                ((gameTime - startedAtGameTime) + partialTick) / 20.0);
        double duration = definition.durationSeconds();

        return switch (definition.endState()) {
            case HOLD -> elapsed >= duration
                    ? definition.finalTransforms()
                    : definition.evaluate(elapsed);
            case RESET -> elapsed >= duration
                    ? Map.of()
                    : definition.evaluate(elapsed);
            case LOOP_REVERSE -> {
                double period = duration * 2.0;
                double phase = elapsed % period;
                if (phase > duration) phase = period - phase;
                yield definition.evaluate(phase);
            }
        };
    }

    public void save(CompoundTag parent) {
        CompoundTag tag = new CompoundTag();
        tag.putString("lastAnimationName", lastAnimationName);
        tag.putLong("startedAtGameTime", startedAtGameTime);
        parent.put(NBT_KEY, tag);
    }

    public void load(CompoundTag parent) {
        lastAnimationName = "";
        startedAtGameTime = 0L;
        if (!parent.contains(NBT_KEY, Tag.TAG_COMPOUND)) return;
        CompoundTag tag = parent.getCompound(NBT_KEY);
        lastAnimationName = tag.getString("lastAnimationName");
        startedAtGameTime = tag.getLong("startedAtGameTime");
        if (lastAnimationName.isBlank()) {
            lastAnimationName = "";
            startedAtGameTime = 0L;
        }
    }
}
