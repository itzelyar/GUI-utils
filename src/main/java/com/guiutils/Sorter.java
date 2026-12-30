package com.guiutils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Sorts slots with normal clicks. First it puts half stacks together, then every stack goes to its place: it takes one, clicks on the slot
 * where it belongs, and goes on with the stack that was there.
 */
final class Sorter implements Clicks.Job {
    private record Kind(ItemStack item, int amount) {}

    private final AbstractContainerMenu menu;
    private final List<Slot> slots = new ArrayList<>();
    private final Config.Order order;
    private boolean joining = true;
    private int hole = -1, first = -1;

    Sorter(AbstractContainerMenu menu, List<Slot> where, Config.Order order) {
        this.menu = menu;
        this.order = order;
        for (Slot slot : where) {
            if (!slot.getItem().has(DataComponents.BUNDLE_CONTENTS)) this.slots.add(slot); // items would go into the bundle
        }
    }

    @Override
    public Clicks.Click next() {
        ItemStack hand = this.menu.getCarried();
        if (this.joining) {
            Clicks.Click click = this.join(hand);
            if (click != null) return click;
            this.joining = false;
        }
        List<ItemStack> want = this.plan(hand);
        if (hand.isEmpty()) {
            int start = this.first;
            this.first = -1;
            if (start < 0 || this.right(want, start)) start = this.start(want);
            if (start < 0) return null;
            this.hole = start;
            return this.click(start);
        }
        int target = -1;
        for (int i = 0; i < this.slots.size(); i++) {
            if (same(want.get(i), hand) && !this.right(want, i) && (target < 0 || i == this.hole)) target = i;
        }
        if (target < 0) return this.putDown();
        ItemStack there = this.item(target);
        if (target != this.hole && there.getCount() > hand.getCount() && ItemStack.isSameItemSameComponents(there, hand)) {
            this.first = target; // a full stack is where the half one belongs: a click does nothing, so the full stack has to go first
            return this.putDown();
        }
        return this.click(target);
    }

    private Clicks.Click join(ItemStack hand) {
        for (int i = 0; i < this.slots.size(); i++) {
            ItemStack stack = hand.isEmpty() ? this.item(i) : hand;
            if (stack.isEmpty() || hand.isEmpty() && !this.half(i)) continue;
            for (int j = hand.isEmpty() ? this.slots.size() - 1 : 0; hand.isEmpty() ? j > i : j < this.slots.size(); j += hand.isEmpty() ? -1 : 1) {
                if (this.half(j) && ItemStack.isSameItemSameComponents(stack, this.item(j))) return this.click(j);
            }
            if (!hand.isEmpty()) return this.putDown();
        }
        return null;
    }

    /** What has to be in every slot at the end. */
    private List<ItemStack> plan(ItemStack hand) {
        List<Kind> kinds = new ArrayList<>();
        this.count(kinds, hand);
        for (int i = 0; i < this.slots.size(); i++) this.count(kinds, this.item(i));
        Comparator<Kind> compare = Comparator.comparingInt(kind -> BuiltInRegistries.ITEM.getId(kind.item().getItem()));
        if (this.order == Config.Order.NAME) compare = Comparator.<Kind, String>comparing(kind -> kind.item().getHoverName().getString().toLowerCase(Locale.ROOT)).thenComparing(compare);
        if (this.order == Config.Order.AMOUNT) compare = Comparator.<Kind>comparingInt(kind -> -kind.amount()).thenComparing(compare);
        kinds.sort(compare.thenComparing(kind -> kind.item().getHoverName().getString()).thenComparingInt(kind -> kind.item().getDamageValue()).thenComparingInt(kind -> ItemStack.hashItemAndComponents(kind.item())));
        List<ItemStack> want = new ArrayList<>();
        for (Kind kind : kinds) {
            int left = kind.amount(), max = Math.max(1, this.slots.getFirst().getMaxStackSize(kind.item()));
            while (left > 0) {
                want.add(kind.item().copyWithCount(Math.min(left, max)));
                left -= max;
            }
        }
        while (want.size() < this.slots.size()) want.add(ItemStack.EMPTY);
        return want;
    }

    private void count(List<Kind> kinds, ItemStack stack) {
        if (stack.isEmpty()) return;
        for (int i = 0; i < kinds.size(); i++) {
            Kind kind = kinds.get(i);
            if (ItemStack.isSameItemSameComponents(kind.item(), stack)) {
                kinds.set(i, new Kind(kind.item(), kind.amount() + stack.getCount()));
                return;
            }
        }
        kinds.add(new Kind(stack, stack.getCount()));
    }

    private int start(List<ItemStack> want) {
        int start = -1;
        for (int i = 0; i < this.slots.size(); i++) {
            ItemStack stack = this.item(i);
            if (stack.isEmpty() || this.right(want, i)) continue;
            if (ItemStack.isSameItemSameComponents(stack, want.get(i))) return i;
            if (start < 0) start = i;
        }
        return start;
    }

    private Clicks.Click putDown() {
        if (this.hole >= 0 && this.item(this.hole).isEmpty()) return this.click(this.hole);
        for (int i = this.slots.size() - 1; i >= 0; i--) if (this.item(i).isEmpty()) return this.click(i);
        return null;
    }

    private Clicks.Click click(int i) { return Clicks.Click.left(this.slots.get(i).index); }

    private ItemStack item(int i) { return this.slots.get(i).getItem(); }

    private boolean half(int i) { return !this.item(i).isEmpty() && this.item(i).getCount() < this.slots.get(i).getMaxStackSize(this.item(i)); }

    private boolean right(List<ItemStack> want, int i) { return same(this.item(i), want.get(i)); }

    private static boolean same(ItemStack a, ItemStack b) { return a.getCount() == b.getCount() && ItemStack.isSameItemSameComponents(a, b); }
}
