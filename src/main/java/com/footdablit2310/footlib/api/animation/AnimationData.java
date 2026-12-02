package com.footdablit2310.footlib.api.animation;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.Map;

public final class AnimationData {
    public static final String NBT_KEY = "FootLibAnimation";

    private String lastAnimationName = "";
    private long startedAtGameTime;
    private boolean playing;
    private Map<Integer, AnimationTransform> finalState = Map.of();

    public String lastAnimationName() { return lastAnimationName; }
    public boolean isPlaying() { return playing; }

    public void play(AnimationDefinition definition, long gameTime) {
        lastAnimationName = definition.name();
        startedAtGameTime = gameTime;
        playing = true;
        finalState = switch (definition.endState()) {
            case HOLD_FRAME -> definition.finalTransforms();
            case RESET, LOOP_AND_REVERSE -> Map.of();
        };
    }

    public Map<Integer, AnimationTransform> evaluate(AnimationDefinition definition, long gameTime, float partialTick) {
        if (!playing || definition == null) return finalState;

        double elapsed = Math.max(0.0,
                ((gameTime - startedAtGameTime) + partialTick) / 20.0);
        double duration = definition.durationSeconds();

        if (definition.endState() == AnimationEndState.LOOP_AND_REVERSE && duration > 0.0) {
            double period = duration * 2.0;
            double phase = elapsed % period;
            if (phase > duration) phase = period - phase;
            return definition.evaluate(phase);
        }

        if (elapsed >= duration) return finalState;
        return definition.evaluate(elapsed);
    }

    public void save(CompoundTag parent) {
        CompoundTag tag = new CompoundTag();
        tag.putString("lastAnimationName", lastAnimationName);
        ListTag transforms = new ListTag();
        finalState.forEach((index, transform) -> {
            CompoundTag entry = new CompoundTag();
            entry.putInt("index", index);
            Vector3d pivot = transform.pivot();
            Quaterniond rotation = transform.rotation();
            Vector3d translation = transform.translation();
            putVector(entry, "pivot", pivot);
            putVector(entry, "translation", translation);
            CompoundTag quaternion = new CompoundTag();
            quaternion.putDouble("x", rotation.x);
            quaternion.putDouble("y", rotation.y);
            quaternion.putDouble("z", rotation.z);
            quaternion.putDouble("w", rotation.w);
            entry.put("rotation", quaternion);
            transforms.add(entry);
        });
        tag.put("finalState", transforms);
        parent.put(NBT_KEY, tag);
    }

    public void load(CompoundTag parent) {
        lastAnimationName = "";
        startedAtGameTime = 0L;
        playing = false;
        finalState = Map.of();
        if (!parent.contains(NBT_KEY, Tag.TAG_COMPOUND)) return;

        try {
            CompoundTag tag = parent.getCompound(NBT_KEY);
            lastAnimationName = tag.getString("lastAnimationName");
            Map<Integer, AnimationTransform> loaded = new HashMap<>();
            ListTag transforms = tag.getList("finalState", Tag.TAG_COMPOUND);
            for (int i = 0; i < transforms.size(); i++) {
                CompoundTag entry = transforms.getCompound(i);
                int index = entry.getInt("index");
                Vector3d pivot = getVector(entry, "pivot");
                Vector3d translation = getVector(entry, "translation");
                CompoundTag q = entry.getCompound("rotation");
                Quaterniond rotation = new Quaterniond(
                        q.getDouble("x"), q.getDouble("y"),
                        q.getDouble("z"), q.getDouble("w")
                );
                loaded.put(index, new AnimationTransform(pivot, rotation, translation));
            }
            finalState = Map.copyOf(loaded);
        } catch (RuntimeException malformed) {
            lastAnimationName = "";
            finalState = Map.of();
            playing = false;
        }
    }

    private static void putVector(CompoundTag tag, String key, Vector3d vector) {
        CompoundTag value = new CompoundTag();
        value.putDouble("x", vector.x);
        value.putDouble("y", vector.y);
        value.putDouble("z", vector.z);
        tag.put(key, value);
    }

    private static Vector3d getVector(CompoundTag tag, String key) {
        CompoundTag value = tag.getCompound(key);
        return new Vector3d(value.getDouble("x"), value.getDouble("y"), value.getDouble("z"));
    }
}
