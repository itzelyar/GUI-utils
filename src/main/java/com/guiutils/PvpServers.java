package com.guiutils;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/** Kits would be unfair on a PvP server, and you could get banned for it. So they don't exist there. */
final class PvpServers {
    /** PvP servers without "pvp" in their address. */
    private static final List<String> MORE = List.of("minemen.club", "hypixel.net", "cubecraft.net", "bedwarspractice.club", "purple.wtf", "stray.gg", "hoplite.gg");

    private PvpServers() {}

    /** The address of the server without the port, or null in your own world. */
    static String here(Minecraft mc) {
        ServerData server = mc.getCurrentServer();
        return mc.hasSingleplayerServer() || server == null || server.ip == null ? null : clean(server.ip);
    }

    private static String clean(String address) {
        String host = address.strip().toLowerCase(Locale.ROOT);
        int port = host.lastIndexOf(':');
        if (port > 0 && host.indexOf(':') == port) host = host.substring(0, port);
        while (host.endsWith(".")) host = host.substring(0, host.length() - 1);
        return host;
    }

    /** Every address with "pvp" in it, like mcpvp.club and pvphc.com, and some others. */
    static boolean pvp(String address) {
        String host = clean(address);
        return host.contains("pvp") || MORE.stream().anyMatch(name -> host.equals(name) || host.endsWith("." + name));
    }

    static boolean kits(Minecraft mc) {
        String host = here(mc);
        return GuiUtils.config.kits && (host == null || !pvp(host) && !GuiUtils.config.noKits.contains(host));
    }
}
