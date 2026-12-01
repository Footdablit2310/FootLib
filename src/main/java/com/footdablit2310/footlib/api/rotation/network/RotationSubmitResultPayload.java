package com.footdablit2310.footlib.api.rotation.network;

import com.footdablit2310.footlib.api.rotation.client.RotationSubmitResultClientHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/** Server response for a rotation editor submission. */
public record RotationSubmitResultPayload(boolean success, String messageKey)
        implements CustomPacketPayload {
    public static final Type<RotationSubmitResultPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("footlib", "rotation_submit_result"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RotationSubmitResultPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, RotationSubmitResultPayload::success,
                    ByteBufCodecs.STRING_UTF8, RotationSubmitResultPayload::messageKey,
                    RotationSubmitResultPayload::new
            );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RotationSubmitResultPayload payload, IPayloadContext context) {
        if (FMLEnvironment.dist != Dist.CLIENT) return;

        context.enqueueWork(
                () -> RotationSubmitResultClientHandler.handle(payload)
        );
    }
}
