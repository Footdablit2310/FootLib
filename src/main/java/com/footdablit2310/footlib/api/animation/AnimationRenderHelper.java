package com.footdablit2310.footlib.api.animation;

import com.footdablit2310.footlib.api.animation.obj.AnimatableBakedQuad;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import org.joml.Matrix4d;
import org.joml.Vector3d;

import java.util.Map;

/** Applies composed anchor world matrices to temporary copies of indexed baked quads. */
public final class AnimationRenderHelper {
    private static final int VERTEX_STRIDE = 8;

    private AnimationRenderHelper() {}

    public static BakedQuad animate(BakedQuad source, Map<Integer, Matrix4d> transforms) {
        if (!(source instanceof AnimatableBakedQuad indexed)) return source;
        Matrix4d transform = transforms.get(indexed.footlib$getAnimPartIndex());
        if (transform == null) return source;

        int[] vertices = source.getVertices().clone();
        if (vertices.length != VERTEX_STRIDE * 4) {
            throw new IllegalArgumentException(
                    "Unsupported baked quad vertex format: " + vertices.length + " integers"
            );
        }

        for (int vertex = 0; vertex < 4; vertex++) {
            int offset = vertex * VERTEX_STRIDE;
            Vector3d position = new Vector3d(
                    Float.intBitsToFloat(vertices[offset]),
                    Float.intBitsToFloat(vertices[offset + 1]),
                    Float.intBitsToFloat(vertices[offset + 2])
            );
            transform.transformPosition(position);
            vertices[offset] = Float.floatToRawIntBits((float) position.x);
            vertices[offset + 1] = Float.floatToRawIntBits((float) position.y);
            vertices[offset + 2] = Float.floatToRawIntBits((float) position.z);

            int normalIndex = offset + 7;
            int packedNormal = vertices[normalIndex];
            Vector3d normal = new Vector3d(
                    (byte) (packedNormal & 0xFF) / 127.0,
                    (byte) ((packedNormal >> 8) & 0xFF) / 127.0,
                    (byte) ((packedNormal >> 16) & 0xFF) / 127.0
            );
            if (normal.lengthSquared() > 1.0E-8) {
                transform.transformDirection(normal).normalize();
                int nx = Math.clamp((int) Math.round(normal.x * 127.0), -127, 127);
                int ny = Math.clamp((int) Math.round(normal.y * 127.0), -127, 127);
                int nz = Math.clamp((int) Math.round(normal.z * 127.0), -127, 127);
                vertices[normalIndex] = (packedNormal & 0xFF000000)
                        | (nx & 0xFF) | ((ny & 0xFF) << 8) | ((nz & 0xFF) << 16);
            }
        }

        Direction direction = source.getDirection();
        if (direction != null) {
            Vector3d normal = new Vector3d(
                    direction.getStepX(), direction.getStepY(), direction.getStepZ()
            );
            transform.transformDirection(normal);
            direction = Direction.getNearest(normal.x, normal.y, normal.z);
        }

        return new BakedQuad(
                vertices, source.getTintIndex(), direction, source.getSprite(),
                source.isShade(), source.hasAmbientOcclusion()
        );
    }
}
