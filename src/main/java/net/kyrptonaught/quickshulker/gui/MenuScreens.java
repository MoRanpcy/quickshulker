package net.kyrptonaught.quickshulker.gui;

import net.kyrptonaught.quickshulker.gui.screen.BundleItemScreen;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.WritableRegistry;

public class MenuScreens {

    public static void registerMenuScreens(){
        net.minecraft.client.gui.screens.MenuScreens.register(
                (WritableRegistry<net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN,
                MenuTypes.BUNDLE_ITEM,
                BundleItemScreen::new);
    }
}
