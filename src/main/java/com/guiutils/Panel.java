package com.guiutils;

import com.guiutils.mixin.ScreenAccess;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;

/** Everything that this mod adds to one open chest or inventory. */
public final class Panel {
    private static final String[] SORT = {"#######", ".......", "#####..", ".......", "###....", ".......", "#......"};
    private static final String[] TAKE = {"...g...", "...g...", ".ggggg.", "..ggg..", "...g...", ".......", "#######"};
    private static final String[] PUT = {"...b...", "..bbb..", ".bbbbb.", "...b...", "...b...", ".......", "#######"};
    private static final String[] KITS = {"bb.rr.y", "bb.rr.y", ".......", "gg.oo.b", "gg.oo.b", ".......", "#######"};
    private static final Tooltip SEARCH = Tooltip.create(Component.translatable("guiutils.search.info"));
    private static Panel now;

    private record Placed(AbstractWidget widget, int x, int y) {}

    private record Looked(ItemStack stack, boolean found) {}

    private final Minecraft mc;
    private final AbstractContainerScreen<?> screen;
    private final ScreenAccess window;
    private final AbstractContainerMenu menu;
    private final List<Slot> chest = new ArrayList<>(), bag = new ArrayList<>(), hotbar = new ArrayList<>();
    private final List<Placed> placed = new ArrayList<>();
    private final Map<Slot, Looked> looked = new HashMap<>();
    private EditBox box;
    private String[] words = {};

    Panel(Minecraft mc, AbstractContainerScreen<?> screen) {
        this.mc = mc;
        this.screen = screen;
        this.window = (ScreenAccess) screen;
        this.menu = screen.getMenu();
        Inventory inventory = mc.player.getInventory();
        for (Slot slot : this.menu.slots) {
            if (slot.container != inventory) this.chest.add(slot);
            else if (slot.getContainerSlot() < 9) this.hotbar.add(slot);
            else if (slot.getContainerSlot() < 36) this.bag.add(slot);
        }
        if (!isChest(this.menu, this.chest.size())) this.chest.clear();
        if (this.bag.size() != 27 || this.chest.isEmpty() && !(this.menu instanceof InventoryMenu) && !(this.menu instanceof CraftingMenu)) return;
        now = this;
        this.addButtons();
        ScreenEvents.beforeExtract(screen).register((s, g, mouseX, mouseY, delta) -> this.place());
        ScreenEvents.remove(screen).register(s -> {
            if (now == this) now = null;
        });
        ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> !this.key(event));
        ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> {
            if (this.placed.stream().noneMatch(p -> p.y() < 0 && p.widget().isMouseOver(event.x(), event.y()))) return true;
            s.setDragging(false); // Minecraft would throw what you hold, because this is outside of the window
            return false;
        });
        ScreenMouseEvents.beforeMouseClick(screen).register((s, event) -> {
            if (this.box != null && !this.box.isMouseOver(event.x(), event.y())) this.leaveBox();
        });
    }

    private static boolean isChest(AbstractContainerMenu menu, int slots) {
        if (menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu || menu instanceof HopperMenu || menu instanceof DispenserMenu) return true;
        return slots >= 27 && !menu.getClass().getName().startsWith("net.minecraft."); // a chest of a different mod
    }

    private void addButtons() {
        Config config = GuiUtils.config;
        Slot corner = this.bag.get(8);
        int x = corner.x + 6, y = corner.y - 13;
        if (config.sort) {
            this.button("sort_bag", SORT, x, y, () -> this.sort(false));
            x -= 12;
        }
        if (this.menu instanceof InventoryMenu && PvpServers.kits(this.mc)) {
            this.button("kits", KITS, corner.x + 6, config.sort ? y - 12 : y, () -> {
                if (!Clicks.busy() && this.menu.getCarried().isEmpty()) this.mc.gui.setScreen(new KitScreen());
            });
        }
        if (this.chest.isEmpty()) return;
        if (config.move) this.button("put", PUT, x, y, () -> this.put(this.mc.hasShiftDown(), this.mc.hasControlDown()));
        x = this.window.guiutils$width() - 18;
        y = this.chest.getFirst().y - 13;
        int title = 8 + this.mc.font.width(this.screen.getTitle()) + 5;
        boolean above = this.chest.size() >= 27 && title > this.window.guiutils$width() - 72; // the chest has a long name
        if (above) y = -12;
        if (config.move) {
            this.button("take", TAKE, x, y, () -> this.take(this.mc.hasControlDown()));
            x -= 12;
        }
        if (config.sort) {
            this.button("sort_chest", SORT, x, y, () -> this.sort(true));
            x -= 12;
        }
        if (!config.search || this.chest.size() < 27) return;
        int right = x + 10, wide = above ? 80 : Math.min(right - title, 64);
        this.box = new EditBox(this.mc.font, 0, 0, wide, 11, Component.translatable("guiutils.search"));
        this.box.setHint(Component.translatable("guiutils.search").withColor(0xFF9A9A9A));
        this.box.setMaxLength(40);
        this.box.setResponder(text -> {
            this.words = text.isBlank() ? new String[0] : text.toLowerCase(Locale.ROOT).strip().split("\\s+");
            this.looked.clear();
        });
        this.add(this.box, right - wide, y);
    }

    private void button(String name, String[] art, int x, int y, Runnable press) {
        this.add(new IconButton(11, 11, art, Component.translatable("guiutils." + name), Component.translatable("guiutils." + name + ".info"), event -> press.run()), x, y);
    }

    private void add(AbstractWidget widget, int x, int y) {
        this.placed.add(new Placed(widget, x, y));
        Screens.getWidgets(this.screen).add(widget);
        this.place();
    }

    /** The window moves when you open the recipe book, so the buttons have to move too. */
    private void place() {
        if (this.box != null) this.box.setTooltip(this.box.isFocused() ? null : SEARCH);
        for (Placed p : this.placed) p.widget().setPosition(this.window.guiutils$left() + p.x(), this.window.guiutils$top() + p.y());
    }

    private boolean key(KeyEvent event) {
        if (this.box != null && this.box.isFocused()) { // so E is a letter here and doesn't close the chest
            if (event.isEscape() || event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN) this.leaveBox();
            else this.box.keyPressed(event);
            return true;
        }
        if (this.screen.getFocused() instanceof EditBox) return false;
        if (this.box != null && event.hasControlDown() && event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_F) {
            this.screen.setFocused(this.box);
            return true;
        }
        if (GuiUtils.config.sort && GuiUtils.sortKey.matches(event)) {
            Slot slot = this.window.guiutils$hovered();
            this.sort(!this.chest.isEmpty() && (slot == null || this.chest.contains(slot)));
            return true;
        }
        return false;
    }

    private void leaveBox() {
        if (this.box.isFocused()) this.screen.setFocused(null);
        this.box.setFocused(false);
    }

    private void sort(boolean chest) {
        if (Clicks.busy() || !this.menu.getCarried().isEmpty()) return;
        List<Slot> slots = new ArrayList<>(chest ? this.chest : this.bag);
        if (!chest && GuiUtils.config.hotbar) slots.addAll(this.hotbar);
        Clicks.run(this.menu, new Sorter(this.menu, slots, GuiUtils.config.order));
    }

    private void take(boolean onlySame) {
        List<Slot> own = new ArrayList<>(this.bag);
        own.addAll(this.hotbar);
        this.move(this.chest, onlySame ? own : null);
    }

    private void put(boolean withHotbar, boolean onlySame) {
        List<Slot> own = new ArrayList<>(this.bag);
        if (withHotbar) own.addAll(this.hotbar);
        this.move(own, onlySame ? this.chest : null);
    }

    /** Shift-clicks on all of these slots. With "same" only on items that are in one of those slots already. */
    private void move(List<Slot> from, List<Slot> same) {
        if (Clicks.busy() || !this.menu.getCarried().isEmpty()) return;
        Set<Item> only = new HashSet<>();
        if (same != null) for (Slot slot : same) if (slot.hasItem()) only.add(slot.getItem().getItem());
        Iterator<Slot> slots = from.iterator();
        Clicks.run(this.menu, () -> {
            while (slots.hasNext()) {
                Slot slot = slots.next();
                if (slot.hasItem() && slot.mayPickup(this.mc.player) && (same == null || only.contains(slot.getItem().getItem()))) return Clicks.Click.shift(slot.index);
            }
            return null;
        });
    }

    /** Called for every slot after its item is drawn. */
    public static void light(Object screen, GuiGraphicsExtractor g, Slot slot) {
        Panel panel = now;
        if (panel == null || panel.screen != screen || panel.words.length == 0) return;
        int x = slot.x, y = slot.y;
        if (!slot.hasItem() || !panel.found(slot)) {
            g.fill(x, y, x + 16, y + 16, 0xC0787878);
            return;
        }
        int color = 0xFFFFE34D;
        g.fill(x - 1, y - 1, x + 17, y, color);
        g.fill(x - 1, y + 16, x + 17, y + 17, color);
        g.fill(x - 1, y, x, y + 16, color);
        g.fill(x + 16, y, x + 17, y + 16, color);
    }

    private boolean found(Slot slot) {
        ItemStack stack = slot.getItem();
        Looked last = this.looked.get(slot);
        if (last != null && ItemStack.matches(last.stack(), stack)) return last.found();
        StringBuilder text = new StringBuilder();
        this.describe(text, stack);
        ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
        if (contents != null) contents.nonEmptyItemCopyStream().forEach(item -> this.describe(text, item));
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null) bundle.itemCopyStream().forEach(item -> this.describe(text, item));
        String all = text.toString().toLowerCase(Locale.ROOT);
        boolean found = true;
        for (String word : this.words) found &= all.contains(word);
        this.looked.put(slot, new Looked(stack.copy(), found));
        return found;
    }

    /** The name, the English name of the game and everything in the tooltip, like enchantments and potions. */
    private void describe(StringBuilder text, ItemStack stack) {
        text.append(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().replace('_', ' ')).append('\n');
        for (Component line : stack.getTooltipLines(Item.TooltipContext.of(this.mc.level), this.mc.player, TooltipFlag.NORMAL)) text.append(line.getString()).append('\n');
    }
}
