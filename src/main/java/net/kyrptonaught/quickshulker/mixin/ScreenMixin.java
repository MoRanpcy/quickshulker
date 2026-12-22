package net.kyrptonaught.quickshulker.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.kyrptonaught.quickshulker.QuickShulker;
import net.kyrptonaught.quickshulker.client.ClientUtil;
import net.kyrptonaught.quickshulker.client.QuickShulkerClient;
import net.kyrptonaught.quickshulker.util.MouseDraggedHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLMouse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class ScreenMixin {

    @Shadow
    @Final
    protected AbstractContainerMenu menu;

    @Shadow private boolean skipNextRelease;

    @Shadow
    protected abstract @Nullable SlotWidget getHoveredSlot();

    @Inject(method = "init", at = @At("TAIL"))
    private void fixMouse(CallbackInfo ci) {
        if (QuickShulker.lastMouseX != 0 && QuickShulker.lastMouseY != 0) {
            SDLMouse.SDL_WarpMouseInWindow(Minecraft.getInstance().getWindow().handle(), (float) QuickShulker.lastMouseX, (float) QuickShulker.lastMouseY);
            QuickShulker.lastMouseY = 0;
            QuickShulker.lastMouseX = 0;
        }
    }


    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void QS$keyPressed(KeyEvent input, CallbackInfoReturnable<Boolean> cir) {
        if (QuickShulker.getConfig().keybingInInv) {
            if (QuickShulkerClient.getKeybinding().matches(input.input(), InputConstants.Type.KEYBOARD)) {
                if (handleTrigger())
                    cir.setReturnValue(true);
            }
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void QS$mousePressed(MouseButtonEvent click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        if (QuickShulker.getConfig().rightClickInv) {
            if (this.menu.getCarried().isEmpty() && click.isRightMouse()) {
                SlotWidget hoveredSlotWidget = getHoveredSlot();
                if (hoveredSlotWidget != null && hoveredSlotWidget.slot().getItem().getCount() == 1) {
                    if (handleTrigger()) {
                        this.skipNextRelease = true;
                        cir.setReturnValue(true);
                        return;
                    }
                }
            }
        }
        if (QuickShulker.getConfig().keybingInInv) {
            if (QuickShulkerClient.getKeybinding().matches(click.button(), InputConstants.Type.MOUSE)) {
                if (handleTrigger()) {
                    this.skipNextRelease = true;
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
    }

    @Inject(
            method = "extractContents(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractLabels(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void QS$drawForeground(GuiGraphicsExtractor graphics, CallbackInfo ci){
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        MouseDraggedHandler.beforeDrawForeground(screen, graphics);
    }

    @Unique
    private boolean handleTrigger() {
        SlotWidget hoveredSlotWidget = getHoveredSlot();
        if (hoveredSlotWidget != null) {
            return isValid(hoveredSlotWidget.slot().getItem(), ClientUtil.getSlotId(menu, hoveredSlotWidget.slot()));
        }
        return false;
    }

    @Unique
    private boolean isValid(ItemStack stack, int id) {
        SlotWidget hoveredSlotWidget = getHoveredSlot();
        if (hoveredSlotWidget != null && hoveredSlotWidget.slot().container instanceof Inventory)
            if (ClientUtil.CheckAndSend(stack, id)) {
                QuickShulker.lastMouseX = ((MouseHandlerAccessor) Minecraft.getInstance().mouseHandler).getXpos();
                QuickShulker.lastMouseY = ((MouseHandlerAccessor) Minecraft.getInstance().mouseHandler).getYpos();
                return true;
            }
        return false;
    }
}
