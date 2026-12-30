package com.guiutils;

import java.util.LinkedHashSet;
import java.util.Set;

/** The settings. They are in config/guiutils.json, and you can change them in Mod Menu. */
final class Config {
    enum Order { TYPE, NAME, AMOUNT }

    boolean sort = true;
    Order order = Order.TYPE;
    boolean hotbar = false;
    boolean search = true;
    boolean move = true;
    boolean kits = false;
    /** Servers where you turned the kits off yourself. */
    Set<String> noKits = new LinkedHashSet<>();
}
