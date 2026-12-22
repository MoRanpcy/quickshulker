package net.kyrptonaught.quickshulker.mixin;

import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface HandledScreenInvoker {
    @Invoker("getHoveredSlot")
    SlotWidget QS$getHoveredSlot();

    @Invoker("slotClicked")
    void QS$onMouseClick(SlotWidget slot, int slotId, int buttonNum, ContainerInput actionType);

    @Invoker("getContainerClickButton")
    static int QS$getContainerClickButton(MouseButtonEvent event) {
        throw new AssertionError();
    }
}
