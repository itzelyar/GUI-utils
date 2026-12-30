package com.guiutils.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where the window of a chest is on the screen. */
@Mixin(AbstractContainerScreen.class)
public interface ScreenAccess {
    @Accessor("leftPos")
    int guiutils$left();

    @Accessor("topPos")
    int guiutils$top();

    @Accessor("imageWidth")
    int guiutils$width();

    @Accessor("hoveredSlot")
    Slot guiutils$hovered();
}
