package com.guiutils;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The menu with your kits. Click on one and your inventory comes in its order. */
final class KitScreen extends Screen {
    private static final int WIDE = 298, HIGH = 156, LIST = 112, ROW = 18, ROWS = 6, DARK = 0xFF404040;
    private static final String[] PEN = {"....##.", "...#yy#", "..#yy#.", ".#yy#..", "#yy#...", "#o#....", "##....."};
    private static final String[] DISK = {"#######", "#wbbbw#", "#wbbbw#", "#wwwww#", "#w###w#", "#w#w#w#", "#######"};
    private static final String[] CROSS = {"rr...rr", "rrr.rrr", ".rrrrr.", "..rrr..", ".rrrrr.", "rrr.rrr", "rr...rr"};

    private record Spot(int x, int y, int w, int h, Runnable press) {
        boolean has(double mx, double my) { return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h; }
    }

    private List<Spot> spots = List.of();
    private EditBox name;
    private int left, top, scroll, renaming = -1, deleting = -1;

    KitScreen() { super(Component.translatable("guiutils.kits")); }

    @Override
    protected void init() {
        this.left = (this.width - WIDE) / 2;
        this.top = (this.height - HIGH) / 2;
        String typed = this.name == null ? "" : this.name.getValue();
        this.name = new EditBox(this.font, this.left + 8, this.top + HIGH - 22, LIST, 14, Component.translatable("guiutils.kits.name"));
        this.name.setHint(Component.translatable("guiutils.kits.name").withColor(0xFF9A9A9A));
        this.name.setMaxLength(24);
        this.name.setValue(typed);
        this.addRenderableWidget(this.name);
    }

    private static List<Kit> kits() { return GuiUtils.kits.kits; }

    private Inventory inventory() { return this.minecraft.player.getInventory(); }

    // ---------------------------------------------------------------- what you can do

    static void use(Minecraft mc, Kit kit) {
        if (!PvpServers.kits(mc) || Clicks.busy() || !mc.player.inventoryMenu.getCarried().isEmpty()) return;
        Clicks.run(mc.player.inventoryMenu, new KitJob(kit, mc.player.getInventory()));
    }

    private void save() {
        String typed = this.name.getValue().strip();
        if (this.renaming >= 0 && this.renaming < kits().size()) {
            if (!typed.isEmpty()) kits().get(this.renaming).name = typed;
            this.renaming = -1;
        } else {
            kits().add(Kit.of(this.inventory(), typed.isEmpty() ? Component.translatable("guiutils.kits.number", kits().size() + 1).getString() : typed));
            this.scroll = kits().size();
        }
        this.name.setValue("");
        GuiUtils.saveKits();
    }

    private void rename(int index) {
        this.renaming = index;
        this.name.setValue(kits().get(index).name);
        this.setFocused(this.name);
    }

    private void delete(int index) {
        if (this.deleting != index) { // the first click only asks
            this.deleting = index;
            return;
        }
        this.deleting = this.renaming = -1;
        kits().remove(index);
        GuiUtils.saveKits();
    }

    @Override
    public void onClose() { this.minecraft.gui.setScreen(new InventoryScreen(this.minecraft.player)); }

    // ---------------------------------------------------------------- what you see

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        this.spots = new ArrayList<>();
        int l = this.left, t = this.top;
        window(g, l, t, WIDE, HIGH);
        g.text(this.font, this.title, l + 8, t + 7, DARK, false);
        this.scroll = Math.clamp(this.scroll, 0, Math.max(0, kits().size() - ROWS));
        Kit pointed = null;
        int y = t + 20;
        g.fill(l + 7, y - 1, l + 9 + LIST, y + ROWS * ROW + 1, 0xFF373737);
        g.fill(l + 8, y, l + 9 + LIST, y + ROWS * ROW + 1, 0xFFFFFFFF);
        g.fill(l + 8, y, l + 8 + LIST, y + ROWS * ROW, 0xFF8B8B8B);
        for (int i = this.scroll; i < Math.min(kits().size(), this.scroll + ROWS); i++) {
            Kit kit = kits().get(i);
            int index = i, top = y + (i - this.scroll) * ROW, x = l + 8;
            boolean over = mouseX >= x && mouseX < x + LIST && mouseY >= top && mouseY < top + ROW;
            boolean ask = this.deleting == i;
            if (over) pointed = kit;
            else if (ask) this.deleting = -1;
            g.fill(x, top, x + LIST, top + ROW - 1, ask && over ? 0xFFC98A84 : i == this.renaming ? 0xFFF0DFA0 : over ? 0xFFCDD8FF : 0xFFC6C6C6);
            g.text(this.font, ask && over ? Component.translatable("guiutils.kits.sure").getString() : this.cut(kit.name, LIST - (over ? 44 : 10)), x + 5, top + 5, DARK, false);
            if (over) {
                this.icon(g, PEN, x + LIST - 36, top, "rename", mouseX, mouseY, () -> this.rename(index));
                this.icon(g, DISK, x + LIST - 25, top, "overwrite", mouseX, mouseY, () -> {
                    kit.learn(this.inventory());
                    GuiUtils.saveKits();
                });
                this.icon(g, CROSS, x + LIST - 13, top, "delete", mouseX, mouseY, () -> this.delete(index));
            }
            this.spots.add(new Spot(x, top, LIST - 38, ROW - 1, () -> {
                use(this.minecraft, kit);
                this.onClose();
            }));
        }
        if (kits().isEmpty()) {
            int line = y + 6;
            for (var part : this.font.split(Component.translatable("guiutils.kits.empty"), LIST - 10)) {
                g.text(this.font, part, l + 13, line, 0xFFFFFFFF, false);
                line += 10;
            }
        }
        if (kits().size() > ROWS) { // the bar for scrolling
            int all = ROWS * ROW, knob = Math.max(10, all * ROWS / kits().size());
            g.fill(l + 9 + LIST, y + (all - knob) * this.scroll / (kits().size() - ROWS), l + 11 + LIST, y + (all - knob) * this.scroll / (kits().size() - ROWS) + knob, 0xFF555555);
        }
        this.preview(g, pointed, l + 128, y);
        boolean renames = this.renaming >= 0;
        Component text = Component.translatable(renames ? "guiutils.kits.rename_now" : "guiutils.kits.save");
        int bx = l + 128, by = t + HIGH - 22;
        boolean over = mouseX >= bx && mouseX < bx + 162 && mouseY >= by && mouseY < by + 14;
        g.fill(bx, by, bx + 162, by + 14, over ? 0xFFFFFFFF : 0xFF000000);
        g.fill(bx + 1, by + 1, bx + 161, by + 13, 0xFF6E9A5A);
        g.text(this.font, text, bx + (162 - this.font.width(text)) / 2, by + 3, 0xFFFFFFFF, true);
        this.spots.add(new Spot(bx, by, 162, 14, this::save));
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }

    /** The slots with the items of a kit, or what you have now. */
    private void preview(GuiGraphicsExtractor g, Kit kit, int x, int y) {
        Component title = kit == null ? Component.translatable("guiutils.kits.now") : Component.literal(this.cut(kit.name, 160));
        g.text(this.font, title, x, y - 13, DARK, false);
        Map<Integer, Integer> plan = kit == null ? Map.of() : Kit.plan(kit, this.inventory());
        for (int i = 0; i <= Kit.HAND; i++) {
            int sx = i < Kit.ARMOR ? x + i % 9 * 18 : i < Kit.HAND ? x + (39 - i) * 18 : x + 4 * 18 + 6;
            int sy = i < 9 ? y + 91 : i < Kit.ARMOR ? y + 33 + (i / 9 - 1) * 18 : y + 5;
            g.fill(sx, sy, sx + 18, sy + 18, 0xFFFFFFFF);
            g.fill(sx, sy, sx + 17, sy + 17, 0xFF373737);
            g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B8B8B);
            if (kit == null) {
                ItemStack stack = this.inventory().getItem(i);
                if (stack.isEmpty()) continue;
                g.fakeItem(stack, sx + 1, sy + 1);
                g.itemDecorations(this.font, stack, sx + 1, sy + 1);
            } else if (kit.things.containsKey(i)) {
                boolean worn = i >= Kit.ARMOR && i < Kit.HAND && !this.inventory().getItem(i).isEmpty();
                ItemStack stack = Kit.show(kit.things.get(i));
                boolean have = plan.containsKey(i) || worn;
                if (!have) g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF9C6464);
                if (!stack.isEmpty()) g.fakeItem(stack, sx + 1, sy + 1);
                if (!have) g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0x909C6464);
            }
        }
        if (kit != null && plan.size() < kit.things.size()) g.text(this.font, this.cut(Component.translatable("guiutils.kits.missing").getString(), 60), x + 102, y + 10, 0xFF9C4040, false);
    }

    private void icon(GuiGraphicsExtractor g, String[] art, int x, int top, String name, int mouseX, int mouseY, Runnable press) {
        Spot spot = new Spot(x - 2, top, 11, ROW - 1, press);
        if (spot.has(mouseX, mouseY)) {
            g.fill(x - 2, top + 3, x + 9, top + 14, 0xFFFFFFFF);
            g.setTooltipForNextFrame(this.font, Component.translatable("guiutils.kits." + name), mouseX, mouseY);
        }
        IconButton.paint(g, art, x, top + 5);
        this.spots.add(spot);
    }

    /** A window like the ones of Minecraft. */
    private static void window(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        int r = x + w, b = y + h;
        g.fill(x + 1, y, r - 1, b, 0xFF000000);
        g.fill(x, y + 1, r, b - 1, 0xFF000000);
        g.fill(x + 1, y + 1, r - 1, b - 1, 0xFF555555);
        g.fill(x + 1, y + 1, r - 3, b - 3, 0xFFFFFFFF);
        g.fill(x + 3, y + 3, r - 3, b - 3, 0xFFC6C6C6);
    }

    private String cut(String text, int room) { return this.font.width(text) <= room ? text : this.font.plainSubstrByWidth(text, Math.max(0, room - 6)) + "..."; }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Spot spot : this.spots) {
            if (!spot.has(event.x(), event.y())) continue;
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            spot.press().run();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        this.scroll -= (int) Math.signum(scrollY);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.name.isFocused() && (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER)) {
            this.save();
            return true;
        }
        if (event.isEscape() && this.renaming >= 0) {
            this.renaming = -1;
            this.name.setValue("");
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
