package com.guiutils;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.resources.Identifier;

/** Buttons that make chests and your inventory easier: sort, search, take everything out and put everything in. */
public final class GuiUtils implements ClientModInitializer {
    static Config config = new Config();
    static KeyMapping sortKey;

    @Override
    public void onInitializeClient() {
        config = Store.load("guiutils", Config.class, Config::new);
        sortKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.guiutils.sort", InputConstants.Type.KEYSYM, InputConstants.KEY_R, KeyMapping.Category.register(Identifier.fromNamespaceAndPath("guiutils", "guiutils"))));
        ClientTickEvents.END_CLIENT_TICK.register(Clicks::tick);
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (mc.player != null && screen instanceof AbstractContainerScreen<?> box && !(screen instanceof CreativeModeInventoryScreen)) new Panel(mc, box);
        });
    }

    static Screen options(Screen parent) {
        return new OptionsScreen(parent, List.of(
                OptionsScreen.Row.toggle("sort", () -> config.sort, on -> config.sort = on),
                OptionsScreen.Row.choice("order", Config.Order.class, () -> config.order, order -> config.order = order),
                OptionsScreen.Row.toggle("hotbar", () -> config.hotbar, on -> config.hotbar = on),
                OptionsScreen.Row.toggle("search", () -> config.search, on -> config.search = on),
                OptionsScreen.Row.toggle("move", () -> config.move, on -> config.move = on)),
                () -> Store.save("guiutils", config));
    }
}
