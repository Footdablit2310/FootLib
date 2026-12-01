package com.footdablit2310.footlib.api.rotation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Quaterniond;

import java.util.Optional;

/** Public entry point for FootLib's BlockEntity-only quaternion rotation API. */
public final class RotationAPI {
    public static final double PRECISION_TOLERANCE = 1.0E-7;
    private RotationAPI() {}

    public static boolean isRotatable(BlockEntity blockEntity) {
        if (blockEntity == null) {
            return false;
        }
        if (!(blockEntity instanceof RotatableBlockEntity)) return false;
        RotationSettings settings = RotationConfigManager.getSettings(blockEntity.getBlockState());
        return settings != null && settings.enabled();
    }

    /** Returns the effective quaternion; an untouched BlockEntity uses its blockstate default. */
    public static Optional<Quaterniond> getRotation(BlockEntity blockEntity) {
        if (!(blockEntity instanceof RotatableBlockEntity rotatable)) return Optional.empty();
        RotationSettings settings = RotationConfigManager.getSettings(blockEntity.getBlockState());
        if (settings == null || !settings.enabled()) return Optional.empty();
        RotationData data = rotatable.footlib$getRotationData();
        return Optional.of(data.hasCustomRotation() ? data.get() : settings.rotation());
    }

    public static Optional<Quaterniond> getTargetRotation(BlockEntity blockEntity) {
        if (!(blockEntity instanceof RotatableBlockEntity rotatable)) return Optional.empty();
        RotationSettings settings = RotationConfigManager.getSettings(blockEntity.getBlockState());
        if (settings == null || !settings.enabled()) return Optional.empty();
        RotationData data = rotatable.footlib$getRotationData();
        return Optional.of(data.hasCustomRotation() ? data.getTarget() : settings.rotation());
    }

    public static boolean isInterpolating(BlockEntity blockEntity) {
        return blockEntity instanceof RotatableBlockEntity rotatable
                && rotatable.footlib$getRotationData().isInterpolating();
    }

    /**
     * Converts Euler X/Y/Z degrees to quaternion X/Y/Z/W
     * Precision is checked against each Euler angle independently.
     */
    public static boolean applyEulerInput(
            BlockEntity blockEntity,
            double xDegrees,
            double yDegrees,
            double zDegrees,
            double toolPrecisionDegrees
    ) {
        if (!(blockEntity instanceof RotatableBlockEntity rotatable)
                || !isServerSide(blockEntity)) {
            return false;
        }

        RotationSettings settings =
                RotationConfigManager.getSettings(blockEntity.getBlockState());

        if (settings == null || !settings.enabled()) {
            return false;
        }

        if (!Double.isFinite(xDegrees)
                || !Double.isFinite(yDegrees)
                || !Double.isFinite(zDegrees)) {
            throw new IllegalArgumentException("Euler angles must be finite");
        }

        if (!Double.isFinite(toolPrecisionDegrees)
                || toolPrecisionDegrees <= 0.0
                || toolPrecisionDegrees >= 360.0) {
            throw new IllegalArgumentException(
                    "Tool precision must be finite and in (0, 360)"
            );
        }

        RotationData data = rotatable.footlib$getRotationData();

        Quaterniond previousInput = data.getLastInput();
        Quaterniond editorInput = new Quaterniond(
                xDegrees, yDegrees, zDegrees, 0.0
        );

        if (!allowsEulerInput(settings, editorInput, previousInput)) {
            return false;
        }

        double effectiveStep = Math.max(
                settings.rotationStepDegrees(),
                toolPrecisionDegrees
        );

        if (!isMultiple(xDegrees, effectiveStep)
                || !isMultiple(yDegrees, effectiveStep)
                || !isMultiple(zDegrees, effectiveStep)) {
            return false;
        }

        // JOML calculates X, Y, Z and W automatically.
        Quaterniond converted = new Quaterniond().rotationXYZ(
                Math.toRadians(xDegrees),
                Math.toRadians(yDegrees),
                Math.toRadians(zDegrees)
        );

        Quaterniond combined = normalizeQuaternion(
                new Quaterniond(settings.rotation()).mul(converted)
        );

        int duration = settings.smooth()
                ? settings.interpolationTicks()
                : 0;

        if (!data.hasCustomRotation()) {
            data.set(settings.rotation());
        }

        data.setLastInput(editorInput);
        data.setTarget(combined, duration);

        notifyChanged(blockEntity);
        return true;
    }

    private static boolean allowsEulerInput(
            RotationSettings settings,
            Quaterniond input,
            Quaterniond previous
    ) {
        return (settings.allowedAxes().contains("x")
                || Math.abs(input.x - previous.x) <= PRECISION_TOLERANCE)
                && (settings.allowedAxes().contains("y")
                || Math.abs(input.y - previous.y) <= PRECISION_TOLERANCE)
                && (settings.allowedAxes().contains("z")
                || Math.abs(input.z - previous.z) <= PRECISION_TOLERANCE);
    }

    /** Component-wise addition followed by normalization. */
    public static Quaterniond addAndNormalize(Quaterniond first, Quaterniond second) {
        Quaterniond result = new Quaterniond(first.x + second.x, first.y + second.y,
                first.z + second.z, first.w + second.w);
        validateInput(result);
        return normalizeQuaternion(result);
    }

    /**
     * Returns a safely normalized copy of a quaternion.
     * Scaling by the largest component first prevents overflow when inputs
     * contain very large, but finite, values.
     */
    public static Quaterniond normalizeQuaternion(Quaterniond value) {
        validateFiniteComponents(value);
        double max = Math.max(Math.max(Math.abs(value.x), Math.abs(value.y)),
                Math.max(Math.abs(value.z), Math.abs(value.w)));
        if (max == 0.0) throw new IllegalArgumentException("Quaternion must be non-zero");

        Quaterniond scaled = new Quaterniond(value.x / max, value.y / max,
                value.z / max, value.w / max);
        double length = Math.sqrt(scaled.x * scaled.x + scaled.y * scaled.y
                + scaled.z * scaled.z + scaled.w * scaled.w);
        return scaled.mul(1.0 / length);
    }

    public static double representedAngleDegrees(Quaterniond quaternion) {
        validateInput(quaternion);
        double vectorLength = Math.sqrt(quaternion.x * quaternion.x
                + quaternion.y * quaternion.y + quaternion.z * quaternion.z);
        return Math.toDegrees(2.0 * Math.atan2(vectorLength, Math.abs(quaternion.w)));
    }

    private static boolean isMultiple(double angle, double step) {
        if (!Double.isFinite(angle)) return false;
        double quotient = angle / step;
        double nearest = Math.rint(quotient);
        double tolerance = Math.max(1.0E-9, Math.abs(quotient) * 1.0E-10);
        return Math.abs(quotient - nearest) <= tolerance;
    }

    /** Sets an absolute effective rotation. */
    public static boolean setRotation(BlockEntity blockEntity, Quaterniond rotation) {
        if (!(blockEntity instanceof RotatableBlockEntity rotatable) || !isServerSide(blockEntity)) return false;
        RotationSettings settings = RotationConfigManager.getSettings(blockEntity.getBlockState());
        if (settings == null || !settings.enabled()) return false;
        validateInput(rotation);
        rotatable.footlib$getRotationData().set(normalizeQuaternion(rotation));
        notifyChanged(blockEntity);
        return true;
    }

    /** Applies a local-space delta using quaternion multiplication. */
    public static boolean rotate(BlockEntity blockEntity, Quaterniond deltaRotation) {
        if (!(blockEntity instanceof RotatableBlockEntity rotatable) || !isServerSide(blockEntity)) return false;
        RotationSettings settings = RotationConfigManager.getSettings(blockEntity.getBlockState());
        if (settings == null || !settings.enabled()) return false;
        validateInput(deltaRotation);
        Quaterniond effective = getRotation(blockEntity).orElseThrow();
        Quaterniond target = normalizeQuaternion(effective.mul(new Quaterniond(normalizeQuaternion(deltaRotation))));
        RotationData data = rotatable.footlib$getRotationData();
        if (!data.hasCustomRotation()) data.set(effective);
        data.setTarget(target, settings.smooth() ? settings.interpolationTicks() : 0);
        notifyChanged(blockEntity);
        return true;
    }

    public static boolean approximatelyEquals(Quaterniond first, Quaterniond second) {
        boolean same = Math.abs(first.x - second.x) <= PRECISION_TOLERANCE
                && Math.abs(first.y - second.y) <= PRECISION_TOLERANCE
                && Math.abs(first.z - second.z) <= PRECISION_TOLERANCE
                && Math.abs(first.w - second.w) <= PRECISION_TOLERANCE;
        boolean opposite = Math.abs(first.x + second.x) <= PRECISION_TOLERANCE
                && Math.abs(first.y + second.y) <= PRECISION_TOLERANCE
                && Math.abs(first.z + second.z) <= PRECISION_TOLERANCE
                && Math.abs(first.w + second.w) <= PRECISION_TOLERANCE;
        return same || opposite;
    }

    private static boolean isServerSide(BlockEntity blockEntity) {
        Level level = blockEntity.getLevel();
        return level == null || !level.isClientSide();
    }

    private static void validateFiniteComponents(Quaterniond value) {
        if (value == null || !Double.isFinite(value.x) || !Double.isFinite(value.y)
                || !Double.isFinite(value.z) || !Double.isFinite(value.w))
            throw new IllegalArgumentException("Rotation values must be finite");
    }

    private static void validateInput(Quaterniond value) {
        validateFiniteComponents(value);
        if (Math.max(Math.max(Math.abs(value.x), Math.abs(value.y)),
                Math.max(Math.abs(value.z), Math.abs(value.w))) == 0.0)
            throw new IllegalArgumentException("Rotation quaternion must be non-zero");
    }

    private static void notifyChanged(BlockEntity blockEntity) {
        blockEntity.setChanged();
        Level level = blockEntity.getLevel();
        if (level != null) {
            BlockPos pos = blockEntity.getBlockPos();
            level.sendBlockUpdated(pos, blockEntity.getBlockState(), blockEntity.getBlockState(), 3);
        }
    }
}
