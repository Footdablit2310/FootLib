package com.footdablit2310.footlib.api.rotation.client;

import com.footdablit2310.footlib.api.rotation.network.RotationSubmitResultPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Client-only presentation for the rotation submission response. */
public final class RotationSubmitResultClientHandler {
    private RotationSubmitResultClientHandler() {}

    public static void handle(RotationSubmitResultPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;

        Component message = Component.translatable(payload.messageKey());
        if (minecraft.screen instanceof RotationEditorScreen screen) {
            screen.setServerMessage(message, payload.success());
        } else {
            minecraft.player.displayClientMessage(message, false);
        }
    }
}
