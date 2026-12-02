package com.footdablit2310.footlib.api.animation;

import com.footdablit2310.footlib.api.animation.obj.AnimatableBakedQuad;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.Map;

/** Creates per-render transformed copies; cached model quads are never modified. */
public final class AnimationRenderHelper {
    private static final int VERTEX_STRIDE = 8;

    private AnimationRenderHelper() {}

    public static BakedQuad animate(BakedQuad source, Map<Integer, AnimationTransform> transforms) {
        if (!(source instanceof AnimatableBakedQuad indexed)) return source;
        AnimationTransform transform = transforms.get(indexed.footlib$getAnimPartIndex());
        if (transform == null) return source;

        int[] vertices = source.getVertices().clone();
        if (vertices.length != VERTEX_STRIDE * 4) {
            throw new IllegalArgumentException(
                    "Unsupported baked quad vertex format: " + vertices.length + " integers"
            );
        }

        Vector3d pivot = transform.pivot();
        Vector3d translation = transform.translation();
        Quaterniond rotation = transform.rotation();

        for (int vertex = 0; vertex < 4; vertex++) {
            int offset = vertex * VERTEX_STRIDE;
            Vector3d position = new Vector3d(
                    Float.intBitsToFloat(vertices[offset]),
                    Float.intBitsToFloat(vertices[offset + 1]),
                    Float.intBitsToFloat(vertices[offset + 2])
            );

            position.sub(pivot);
            rotation.transform(position);
            position.add(pivot).add(translation);

            vertices[offset] = Float.floatToRawIntBits((float) position.x);
            vertices[offset + 1] = Float.floatToRawIntBits((float) position.y);
            vertices[offset + 2] = Float.floatToRawIntBits((float) position.z);

            int normalIndex = offset + 7;
            int packedNormal = vertices[normalIndex];
            float nx = (byte) (packedNormal & 0xFF) / 127.0F;
            float ny = (byte) ((packedNormal >> 8) & 0xFF) / 127.0F;
            float nz = (byte) ((packedNormal >> 16) & 0xFF) / 127.0F;
            Vector3d normal = new Vector3d(nx, ny, nz);

            if (normal.lengthSquared() > 1.0E-8) {
                rotation.transform(normal).normalize();
                int rx = Math.clamp(Math.round((float) normal.x * 127.0F), -127, 127);
                int ry = Math.clamp(Math.round((float) normal.y * 127.0F), -127, 127);
                int rz = Math.clamp(Math.round((float) normal.z * 127.0F), -127, 127);
                vertices[normalIndex] = (packedNormal & 0xFF000000)
                        | (rx & 0xFF)
                        | ((ry & 0xFF) << 8)
                        | ((rz & 0xFF) << 16);
            }
        }

        Direction direction = source.getDirection();
        if (direction != null) {
            Vector3d normal = new Vector3d(
                    direction.getStepX(), direction.getStepY(), direction.getStepZ()
            );
            rotation.transform(normal);
            direction = Direction.getNearest(normal.x, normal.y, normal.z);
        }

        return new BakedQuad(
                vertices,
                source.getTintIndex(),
                direction,
                source.getSprite(),
                source.isShade(),
                source.hasAmbientOcclusion()
        );
    }
}
