package com.guiutils;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Buttons that make chests and your inventory easier: sort, search, take everything out and put everything in. */
public final class GuiUtils implements ClientModInitializer {
    static Config config = new Config();
    static Kit.All kits = new Kit.All();
    static KeyMapping sortKey;

    @Override
    public void onInitializeClient() {
        config = Store.load("guiutils", Config.class, Config::new);
        kits = Store.load("guiutils_kits", Kit.All.class, Kit.All::new);
        sortKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.guiutils.sort", InputConstants.Type.KEYSYM, InputConstants.KEY_R, KeyMapping.Category.register(Identifier.fromNamespaceAndPath("guiutils", "guiutils"))));
        ClientTickEvents.END_CLIENT_TICK.register(Clicks::tick);
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (mc.player != null && screen instanceof AbstractContainerScreen<?> box && !(screen instanceof CreativeModeInventoryScreen)) new Panel(mc, box);
        });
    }

    static void saveKits() { Store.save("guiutils_kits", kits); }

    static Screen options(Screen parent) {
        List<OptionsScreen.Row> rows = new ArrayList<>(List.of(
                OptionsScreen.Row.toggle("sort", () -> config.sort, on -> config.sort = on),
                OptionsScreen.Row.choice("order", Config.Order.class, () -> config.order, order -> config.order = order),
                OptionsScreen.Row.toggle("hotbar", () -> config.hotbar, on -> config.hotbar = on),
                OptionsScreen.Row.toggle("search", () -> config.search, on -> config.search = on),
                OptionsScreen.Row.toggle("move", () -> config.move, on -> config.move = on),
                OptionsScreen.Row.toggle("kits", () -> config.kits, on -> config.kits = on)));
        String server = PvpServers.here(Minecraft.getInstance());
        if (server != null) { // only for the server where you are now. On a PvP server you can't turn them on
            rows.add(new OptionsScreen.Row("kits_here", () -> PvpServers.pvp(server) ? Component.translatable("guiutils.option.kits_here.pvp") : config.noKits.contains(server) ? CommonComponents.OPTION_OFF : CommonComponents.OPTION_ON, () -> {
                if (!PvpServers.pvp(server) && !config.noKits.remove(server)) config.noKits.add(server);
            }));
        }
        return new OptionsScreen(parent, rows, () -> Store.save("guiutils", config));
    }
}
