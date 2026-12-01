package com.footdablit2310.footlib.api.rotation.item;

import com.footdablit2310.footlib.FootLib;
import com.footdablit2310.footlib.api.rotation.menu.RotationMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.NotNull;

public final class RotationItems {
    public static DeferredHolder<Item, RotationToolItem> COPPER;
    public static DeferredHolder<Item, RotationToolItem> IRON;
    public static DeferredHolder<Item, RotationToolItem> GOLD;
    public static DeferredHolder<Item, RotationToolItem> AMETHYST;
    public static DeferredHolder<Item, RotationToolItem> DIAMOND;
    public static DeferredHolder<Item, RotationToolItem> NETHERITE;
    public static DeferredHolder<Item, RotationToolItem> ULTRA_NETHERITE;

    public static DeferredHolder<MenuType<?>, MenuType<RotationMenu>> ROTATION_MENU;

    private RotationItems() {}

    public static void register() {
        ROTATION_MENU = FootLib.FER.<RotationMenu>menu("rotation_editor")
                .factory(RotationMenu::new)
                .register();

        COPPER = register("rotation_tool_copper", "copper");
        IRON = register("rotation_tool_iron", "iron");
        GOLD = register("rotation_tool_gold", "gold");
        AMETHYST = register("rotation_tool_amethyst", "amethyst");
        DIAMOND = register("rotation_tool_diamond", "diamond");
        NETHERITE = register("rotation_tool_netherite", "netherite");
        ULTRA_NETHERITE = register("rotation_tool_ultra_netherite", "ultra_netherite");
    }

    private static @NotNull DeferredHolder<Item, RotationToolItem> register(
            String itemName,
            String tierName
    ) {
        RotationToolTier tier = RotationToolTier.get(tierName);

        return FootLib.FER.item(
                itemName,
                () -> new RotationToolItem(
                        new Item.Properties()
                                .stacksTo(1)
                                .durability(tier.durability()),
                        tier
                )
        ).creativeTab(CreativeModeTabs.TOOLS_AND_UTILITIES).register();
    }
}