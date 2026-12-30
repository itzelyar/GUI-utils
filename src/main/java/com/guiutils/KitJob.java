package com.guiutils;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;

/** Brings your inventory in the order of a kit. It uses the number keys on the slots, so stacks only change places and nothing gets mixed. */
final class KitJob implements Clicks.Job {
    private final Kit kit;
    private final Inventory inventory;
    private final Deque<Clicks.Click> clicks = new ArrayDeque<>();
    private int rounds;

    KitJob(Kit kit, Inventory inventory) {
        this.kit = kit;
        this.inventory = inventory;
    }

    @Override
    public Clicks.Click next() {
        if (!this.clicks.isEmpty()) return this.clicks.poll();
        if (this.rounds++ > 90) return null;
        Map<Integer, Integer> plan = Kit.plan(this.kit, this.inventory);
        for (Map.Entry<Integer, Integer> move : plan.entrySet()) {
            if (move.getKey().equals(move.getValue())) continue;
            this.swap(move.getKey(), move.getValue());
            return this.clicks.poll();
        }
        for (int i = 0; i < 9; i++) { // things that aren't in the kit go out of the hotbar
            if (plan.containsKey(i) || this.inventory.getItem(i).isEmpty()) continue;
            for (int free = 9; free < Kit.ARMOR; free++) {
                if (plan.containsKey(free) || !this.inventory.getItem(free).isEmpty()) continue;
                this.swap(free, i);
                return this.clicks.poll();
            }
        }
        return null;
    }

    /** The two stacks change places. */
    private void swap(int a, int b) {
        if (key(b)) this.click(a, b);
        else if (key(a)) this.click(b, a);
        else { // with the help of the last slot of the hotbar, it gets its own item back
            this.click(b, 8);
            this.click(a, 8);
            this.click(b, 8);
        }
    }

    private static boolean key(int slot) { return slot < 9 || slot == Kit.HAND; }

    private void click(int slot, int key) { this.clicks.add(new Clicks.Click(menu(slot), key, ContainerInput.SWAP)); }

    /** The same slot in the window of your inventory. */
    private static int menu(int slot) { return slot < 9 ? 36 + slot : slot < Kit.ARMOR ? slot : slot < Kit.HAND ? 44 - slot : 45; }
}
