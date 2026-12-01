package com.footdablit2310.footlib.api.rotation;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/** Rendering adapter; all stored rotation math stays double precision. */
public final class RotationRenderHelper {
    private RotationRenderHelper() {}

    /** Call after translating the PoseStack to the block origin. */
    public static boolean apply(PoseStack poseStack, BlockEntity blockEntity) {
        var rotation = RotationAPI.getRotation(blockEntity);
        if (rotation.isEmpty()) return false;
        RotationSettings settings = RotationConfigManager.getSettings(blockEntity.getBlockState());
        assert settings != null;
        Vector3d pivot = settings.pivot();
        apply(poseStack, rotation.get(), pivot);
        return true;
    }

    public static void apply(PoseStack poseStack, Quaterniond rotation, Vector3d pivot) {
        poseStack.translate(pivot.x, pivot.y, pivot.z);
        poseStack.mulPose(new Quaternionf((float) rotation.x, (float) rotation.y,
                (float) rotation.z, (float) rotation.w));
        poseStack.translate(-pivot.x, -pivot.y, -pivot.z);
    }


    private static final int VERTEX_STRIDE = 8;

    // DefaultVertexFormat.BLOCK offsets, measured in ints.
    private static final int POSITION_OFFSET = 0;
    private static final int NORMAL_OFFSET = 7;

    public static boolean rotateQuads(
            BlockEntity blockEntity,
            BakedModel model,
            BlockState state,
            Direction direction,
            RandomSource random,
            Consumer<BakedQuad> output
    ) {
        Objects.requireNonNull(blockEntity);
        Objects.requireNonNull(model);
        Objects.requireNonNull(random);
        Objects.requireNonNull(output);

        Optional<Quaterniond> optionalRotation =
                RotationAPI.getRotation(blockEntity);

        if (optionalRotation.isEmpty()) {
            return false;
        }

        RotationSettings settings =
                RotationConfigManager.getSettings(state);

        if (settings == null) {
            return false;
        }

        Quaterniond rotation = new Quaterniond(optionalRotation.get());

        double lengthSquared = rotation.lengthSquared();

        if (lengthSquared < 1.0E-12) {
            return false;
        }

        rotation.normalize();
        Vector3d pivot = settings.pivot();

        for (BakedQuad quad : model.getQuads(state, direction, random)) {
            int[] vertices = quad.getVertices().clone();

            if (vertices.length != VERTEX_STRIDE * 4) {
                throw new IllegalArgumentException(
                        "Unsupported baked quad vertex format: "
                                + vertices.length + " integers"
                );
            }

            for (int vertex = 0; vertex < 4; vertex++) {
                int offset = vertex * VERTEX_STRIDE;

                // Rotate vertex position around the configured pivot.
                Vector3d position = new Vector3d(
                        Float.intBitsToFloat(
                                vertices[offset + POSITION_OFFSET]),
                        Float.intBitsToFloat(
                                vertices[offset + POSITION_OFFSET + 1]),
                        Float.intBitsToFloat(
                                vertices[offset + POSITION_OFFSET + 2])
                );

                position.sub(pivot);
                rotation.transform(position);
                position.add(pivot);

                vertices[offset + POSITION_OFFSET] =
                        Float.floatToRawIntBits((float) position.x);

                vertices[offset + POSITION_OFFSET + 1] =
                        Float.floatToRawIntBits((float) position.y);

                vertices[offset + POSITION_OFFSET + 2] =
                        Float.floatToRawIntBits((float) position.z);

                // Rotate vertex normal.
                int normalIndex = offset + NORMAL_OFFSET;
                int packedNormal = vertices[normalIndex];

                float nx = (byte) (packedNormal & 0xFF) / 127.0F;
                float ny = (byte) ((packedNormal >> 8) & 0xFF) / 127.0F;
                float nz = (byte) ((packedNormal >> 16) & 0xFF) / 127.0F;

                Vector3d normal = new Vector3d(nx, ny, nz);

                if (normal.lengthSquared() > 1.0E-8) {
                    rotation.transform(normal);
                    normal.normalize();

                    int rx = Math.clamp(
                            Math.round((float) normal.x * 127.0F), -127, 127);
                    int ry = Math.clamp(
                            Math.round((float) normal.y * 127.0F), -127, 127);
                    int rz = Math.clamp(
                            Math.round((float) normal.z * 127.0F), -127, 127);

                    vertices[normalIndex] =
                            (packedNormal & 0xFF000000)
                                    | (rx & 0xFF)
                                    | ((ry & 0xFF) << 8)
                                    | ((rz & 0xFF) << 16);
                }
            }

            // BakedQuad stores a cardinal direction for face culling.
            Vector3d faceNormal = new Vector3d(
                    quad.getDirection().getStepX(),
                    quad.getDirection().getStepY(),
                    quad.getDirection().getStepZ()
            );

            rotation.transform(faceNormal);

            Direction rotatedDirection = Direction.getNearest(
                    faceNormal.x,
                    faceNormal.y,
                    faceNormal.z
            );

            output.accept(new BakedQuad(
                    vertices,
                    quad.getTintIndex(),
                    rotatedDirection,
                    quad.getSprite(),
                    quad.isShade(),
                    quad.hasAmbientOcclusion()
            ));
        }

        return true;
    }

    public static boolean rotateQuads(
            BlockEntity blockEntity,
            BakedModel model,
            BlockState state,
            Direction direction,
            RandomSource random,
            ModelData modelData,
            RenderType renderType,
            Consumer<BakedQuad> output
    ) {
        Objects.requireNonNull(blockEntity);
        Objects.requireNonNull(model);
        Objects.requireNonNull(random);
        Objects.requireNonNull(modelData);
        Objects.requireNonNull(output);

        Optional<Quaterniond> optionalRotation = RotationAPI.getRotation(blockEntity);

        if (optionalRotation.isEmpty()) {
            return false;
        }

        RotationSettings settings = RotationConfigManager.getSettings(state);

        if (settings == null) {
            return false;
        }

        Quaterniond rotation = new Quaterniond(optionalRotation.get());

        double lengthSquared = rotation.lengthSquared();

        if (lengthSquared < 1.0E-12) {
            return false;
        }

        rotation.normalize();
        Vector3d pivot = settings.pivot();

        for (BakedQuad quad : model.getQuads(state, direction, random, modelData, renderType)) {
            int[] vertices = quad.getVertices().clone();

            if (vertices.length != 32) {
                throw new IllegalArgumentException(
                        "Unsupported baked quad vertex format: " + vertices.length + " integers"
                );
            }

            for (int vertex = 0; vertex < 4; vertex++) {
                int offset = vertex * 8;

                Vector3d position = new Vector3d(
                        Float.intBitsToFloat(vertices[offset]),
                        Float.intBitsToFloat(vertices[offset + 1]),
                        Float.intBitsToFloat(vertices[offset + 2])
                );

                position.sub(pivot);
                rotation.transform(position);
                position.add(pivot);

                vertices[offset] = Float.floatToRawIntBits((float) position.x);
                vertices[offset + 1] = Float.floatToRawIntBits((float) position.y);
                vertices[offset + 2] = Float.floatToRawIntBits((float) position.z);

                int normalIndex = offset + 7;
                int packedNormal = vertices[normalIndex];

                float nx = (byte) (packedNormal & 255) / 127.0F;
                float ny = (byte) (packedNormal >> 8 & 255) / 127.0F;
                float nz = (byte) (packedNormal >> 16 & 255) / 127.0F;

                Vector3d normal = new Vector3d(nx, ny, nz);

                if (normal.lengthSquared() > 1.0E-8) {
                    rotation.transform(normal);
                    normal.normalize();

                    int rx = Math.clamp(Math.round(normal.x * 127.0F), -127, 127);
                    int ry = Math.clamp(Math.round(normal.y * 127.0F), -127, 127);
                    int rz = Math.clamp(Math.round(normal.z * 127.0F), -127, 127);

                    vertices[normalIndex] = packedNormal & 0xFF000000
                            | (rx & 255)
                            | (ry & 255) << 8
                            | (rz & 255) << 16;
                }
            }

            Vector3d faceNormal = new Vector3d(
                    quad.getDirection().getStepX(),
                    quad.getDirection().getStepY(),
                    quad.getDirection().getStepZ()
            );

            rotation.transform(faceNormal);

            Direction rotatedDirection = Direction.getNearest(
                    faceNormal.x, faceNormal.y, faceNormal.z
            );

            output.accept(new BakedQuad(
                    vertices,
                    quad.getTintIndex(),
                    rotatedDirection,
                    quad.getSprite(),
                    quad.isShade(),
                    quad.hasAmbientOcclusion()
            ));
        }

        return true;
    }

}
