package com.footdablit2310.footlib.api.generic_base.block;

import com.footdablit2310.footlib.api.rotation.RotationAPI;
import com.footdablit2310.footlib.api.rotation.RotationConfigManager;
import com.footdablit2310.footlib.api.rotation.RotationSettings;
import com.footdablit2310.footlib.api.rotation.item.RotationItems;
import com.footdablit2310.footlib.api.rotation.item.RotationToolItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class FootRotatableBlock extends Block {
    public FootRotatableBlock(Properties properties) {
        super(properties);
    }

    public void setPlacedBy(
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull BlockState state,
            @Nullable LivingEntity placer,
            @NotNull ItemStack stack,
            short xRotate,
            short yRotate
    ) {
        super.setPlacedBy(level, pos, state, placer, stack);

        if (level.isClientSide || !(placer instanceof Player player)) {
            return;
        }

        @Nullable BlockEntity blockEntity = level.getBlockEntity(pos);

        if (!RotationAPI.isRotatable(blockEntity)) {
            return;
        }

        RotationSettings settings =
                RotationConfigManager.getSettings(state);

        if (settings == null) {
            return;
        }

        ItemStack offhand = player.getOffhandItem();

        double step;

        if (offhand.getItem() instanceof RotationToolItem rotatorItem) {
            step = Math.max(rotatorItem.precisionDegrees(), settings.rotationStepDegrees());
        } else {
            step = 90.0;
        }

        double x = settings.allowedAxes().contains("x")
                ? snapToStep(player.getXRot() + xRotate, step)
                : 0.0;

        double y = settings.allowedAxes().contains("y")
                ? snapToStep(player.getYRot() + yRotate, step)
                : 0.0;

        RotationAPI.applyEulerInput(
                blockEntity,
                x,
                y,
                0.0,
                step
        );
    }

    private static double snapToStep(double angle, double step) {
        return Math.rint(angle / step) * step;
    }
    
}
