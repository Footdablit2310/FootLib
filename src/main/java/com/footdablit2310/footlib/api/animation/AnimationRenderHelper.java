package com.footdablit2310.footlib.api.animation;

import com.footdablit2310.footlib.api.animation.obj.AnimatableBakedQuad;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Creates per-render quad copies; cached BakedModel quads are never mutated. */
public final class AnimationRenderHelper {
    private static final int VERTEX_STRIDE = 8;
    private static final int POSITION_OFFSET = 0;
    private static final int NORMAL_OFFSET = 7;

    private AnimationRenderHelper() {}

    public static BakedModel wrap(BakedModel model, Map<Integer, AnimationTransform> pose) {
        if (pose.isEmpty()) return model;
        return new AnimatedModel(model, pose);
    }

    public static List<BakedQuad> transformQuads(
            List<BakedQuad> source,
            Map<Integer, AnimationTransform> pose
    ) {
        if (source.isEmpty() || pose.isEmpty()) return source;
        List<BakedQuad> transformed = new ArrayList<>(source.size());
        for (BakedQuad quad : source) {
            if (!(quad instanceof AnimatableBakedQuad tagged)) {
                transformed.add(quad);
                continue;
            }
            AnimationTransform transform = pose.get(tagged.footlib$getAnimPartIndex());
            transformed.add(transform == null ? quad : transformQuad(quad, transform));
        }
        return transformed;
    }

    private static BakedQuad transformQuad(BakedQuad quad, AnimationTransform transform) {
        int[] vertices = quad.getVertices().clone();
        if (vertices.length != VERTEX_STRIDE * 4) {
            throw new IllegalArgumentException("Unsupported baked quad vertex format: " + vertices.length);
        }

        Vector3d pivot = transform.pivot();
        Vector3d translation = transform.translation();
        Quaterniond rotation = transform.rotation();

        for (int vertex = 0; vertex < 4; vertex++) {
            int offset = vertex * VERTEX_STRIDE;
            Vector3d position = new Vector3d(
                    Float.intBitsToFloat(vertices[offset + POSITION_OFFSET]),
                    Float.intBitsToFloat(vertices[offset + POSITION_OFFSET + 1]),
                    Float.intBitsToFloat(vertices[offset + POSITION_OFFSET + 2])
            );
            position.sub(pivot);
            rotation.transform(position);
            position.add(pivot).add(translation);
            vertices[offset + POSITION_OFFSET] = Float.floatToRawIntBits((float) position.x);
            vertices[offset + POSITION_OFFSET + 1] = Float.floatToRawIntBits((float) position.y);
            vertices[offset + POSITION_OFFSET + 2] = Float.floatToRawIntBits((float) position.z);

            int normalIndex = offset + NORMAL_OFFSET;
            int packedNormal = vertices[normalIndex];
            Vector3d normal = new Vector3d(
                    (byte) (packedNormal & 255) / 127.0,
                    (byte) ((packedNormal >> 8) & 255) / 127.0,
                    (byte) ((packedNormal >> 16) & 255) / 127.0
            );
            if (normal.lengthSquared() > 1.0E-8) {
                rotation.transform(normal).normalize();
                int nx = Math.clamp((int) Math.round(normal.x * 127.0), -127, 127);
                int ny = Math.clamp((int) Math.round(normal.y * 127.0), -127, 127);
                int nz = Math.clamp((int) Math.round(normal.z * 127.0), -127, 127);
                vertices[normalIndex] = (packedNormal & 0xFF000000)
                        | (nx & 255) | ((ny & 255) << 8) | ((nz & 255) << 16);
            }
        }

        Vector3d faceNormal = new Vector3d(
                quad.getDirection().getStepX(),
                quad.getDirection().getStepY(),
                quad.getDirection().getStepZ()
        );
        rotation.transform(faceNormal);
        Direction direction = Direction.getNearest(faceNormal.x, faceNormal.y, faceNormal.z);

        BakedQuad copy = new BakedQuad(
                vertices, quad.getTintIndex(), direction, quad.getSprite(),
                quad.isShade(), quad.hasAmbientOcclusion()
        );
        if (copy instanceof AnimatableBakedQuad taggedCopy
                && quad instanceof AnimatableBakedQuad original) {
            taggedCopy.footlib$setAnimPartIndex(original.footlib$getAnimPartIndex());
        }
        return copy;
    }

    private static final class AnimatedModel extends BakedModelWrapper<BakedModel> {
        private final Map<Integer, AnimationTransform> pose;

        private AnimatedModel(BakedModel original, Map<Integer, AnimationTransform> pose) {
            super(original);
            this.pose = Map.copyOf(pose);
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
            return transformQuads(super.getQuads(state, side, random), pose);
        }

        @Override
        public List<BakedQuad> getQuads(
                BlockState state,
                Direction side,
                RandomSource random,
                ModelData modelData,
                RenderType renderType
        ) {
            return transformQuads(super.getQuads(state, side, random, modelData, renderType), pose);
        }
    }
}
