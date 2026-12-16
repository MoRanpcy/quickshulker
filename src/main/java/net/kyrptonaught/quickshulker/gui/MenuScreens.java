package net.kyrptonaught.quickshulker.gui;

import net.kyrptonaught.quickshulker.gui.screen.BundleItemMenu;
import net.kyrptonaught.quickshulker.gui.screen.BundleItemScreen;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

public class MenuScreens {

    public static void registerMenuScreens(){
        Identifier menuTypeId = BuiltInRegistries.MENU.getKey(MenuTypes.BUNDLE_ITEM);
        ResourceKey<ScreenConstructor<?, ?>> key = ResourceKey.create(ClientRegistries.MENU_SCREEN, menuTypeId);
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, key,
                (ScreenConstructor<BundleItemMenu, BundleItemScreen>) BundleItemScreen::new);
    }
}
