package com.guiutils.mixin;

import com.guiutils.Panel;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After an item is drawn: makes it dark or light when you search for something. */
@Mixin(AbstractContainerScreen.class)
abstract class SlotMixin {
    @Inject(method = "extractSlot", at = @At("RETURN"))
    private void guiutils$light(CallbackInfo info, @Local(argsOnly = true) GuiGraphicsExtractor g, @Local(argsOnly = true) Slot slot) {
        Panel.light(this, g, slot);
    }
}
