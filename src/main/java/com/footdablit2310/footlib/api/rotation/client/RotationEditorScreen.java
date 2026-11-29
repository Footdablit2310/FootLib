package com.footdablit2310.footlib.api.rotation.client;

import com.footdablit2310.footlib.api.rotation.menu.RotationMenu;
import com.footdablit2310.footlib.api.rotation.network.RotationSubmitPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Euler X/Y/Z degree editor with a direct quaternion W component. */
public final class RotationEditorScreen extends AbstractContainerScreen<RotationMenu> {
    private EditBox xField, yField, zField, wField;
    private Component statusMessage;
    private int statusColor = 0xFFFF5555;

    public RotationEditorScreen(RotationMenu menu, net.minecraft.world.entity.player.Inventory inventory,
            Component title) {
        super(menu, inventory, title);
        this.imageWidth = 220;
        this.imageHeight = 154;
    }

    @Override
    protected void init() {
        super.init();
        int left = (width - imageWidth) / 2;
        int top = (height - imageHeight) / 2;
        xField = field(left + 12, top + 35, "X", menu.initialInput().x);
        yField = field(left + 62, top + 35, "Y", menu.initialInput().y);
        zField = field(left + 112, top + 35, "Z", menu.initialInput().z);
        wField = field(left + 162, top + 35, "W", menu.initialInput().w);
        xField.setEditable(menu.allowedAxes().contains("x"));
        yField.setEditable(menu.allowedAxes().contains("y"));
        zField.setEditable(menu.allowedAxes().contains("z"));
        wField.setEditable(menu.allowedAxes().contains("w"));
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> submit())
                .bounds(left + 112, top + 126, 96, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(left + 12, top + 126, 96, 20).build());
    }

    private EditBox field(int x, int y, String label, double value) {
        EditBox box = new EditBox(font, x, y, 42, 20, Component.literal(label));
        box.setValue(Double.toString(value));
        box.setMaxLength(32);
        addRenderableWidget(box);
        return box;
    }

    private void submit() {
        try {
            double x = Double.parseDouble(xField.getValue());
            double y = Double.parseDouble(yField.getValue());
            double z = Double.parseDouble(zField.getValue());
            double w = Double.parseDouble(wField.getValue());
            PacketDistributor.sendToServer(new RotationSubmitPayload(menu.blockPos(), x, y, z, w));
        } catch (NumberFormatException ignored) {
            statusMessage = Component.translatable("gui.footlib.rotation.error.invalid_number");
            statusColor = 0xFFFF5555;
        }
    }

    /** Called by the server response payload on the client thread. */
    public void setServerMessage(Component message, boolean success) {
        if (success) {
            minecraft.player.displayClientMessage(message, false);
            minecraft.setScreen(null);
            return;
        }
        statusMessage = message;
        statusColor = 0xFFFF5555;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF202020);
        graphics.drawString(font, "Euler angles (degrees) + quaternion W", leftPos + 12, topPos + 16, 0xFFFFFF);
        graphics.drawString(font, "X°", leftPos + 12, topPos + 25, 0xA0A0A0);
        graphics.drawString(font, "Y°", leftPos + 62, topPos + 25, 0xA0A0A0);
        graphics.drawString(font, "Z°", leftPos + 112, topPos + 25, 0xA0A0A0);
        graphics.drawString(font, "W", leftPos + 162, topPos + 25, 0xA0A0A0);
        if (statusMessage != null) {
            graphics.drawWordWrap(font, statusMessage, leftPos + 12, topPos + 73, imageWidth - 24, statusColor);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
