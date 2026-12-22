package net.kyrptonaught.quickshulker.gui;

import net.kyrptonaught.quickshulker.QuickShulker;
import net.kyrptonaught.quickshulker.gui.screen.BundleItemMenu;
import net.kyrptonaught.quickshulker.gui.screen.BundleItemScreen;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class MenuScreens {

    public static final DeferredRegister<net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<?, ?>> MENU_SCREENS = DeferredRegister.create(
            BuiltInClientRegistries.MENU_SCREEN.key(),
            QuickShulker.MOD_ID);

    public static final Supplier<net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<BundleItemMenu, BundleItemScreen>> BUNDLE_ITEM = MENU_SCREENS.register("bundle_item", () -> BundleItemScreen::new);
}
