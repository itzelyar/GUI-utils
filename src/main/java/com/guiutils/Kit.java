package com.guiutils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** An order for your inventory: which item belongs in which slot. */
final class Kit {
    /** All your kits, in config/guiutils_kits.json */
    static final class All {
        List<Kit> kits = new ArrayList<>();
    }

    /** One item. The detail is the potion or the enchantments. */
    static final class Thing {
        String item = "";
        String detail = "";
    }

    private static final List<TagKey<Item>> SAME = List.of(ItemTags.SWORDS, ItemTags.AXES, ItemTags.PICKAXES, ItemTags.SHOVELS, ItemTags.HOES, ItemTags.SPEARS, ItemTags.HEAD_ARMOR, ItemTags.CHEST_ARMOR, ItemTags.LEG_ARMOR, ItemTags.FOOT_ARMOR, ItemTags.BOATS);
    /** The slots of your inventory: 0 to 8 the hotbar, 9 to 35 the rest, 36 to 39 the armor and 40 the other hand. */
    static final int ARMOR = 36, HAND = 40;

    String name = "";
    Map<Integer, Thing> things = new TreeMap<>();

    /** The order that you have now. */
    static Kit of(Inventory inventory, String name) {
        Kit kit = new Kit();
        kit.name = name;
        kit.learn(inventory);
        return kit;
    }

    void learn(Inventory inventory) {
        this.things.clear();
        for (int i = 0; i <= HAND; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            Thing thing = new Thing();
            thing.item = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            thing.detail = detail(stack);
            this.things.put(i, thing);
        }
    }

    private static String detail(ItemStack stack) {
        Optional<String> potion = Optional.ofNullable(stack.get(DataComponents.POTION_CONTENTS)).flatMap(PotionContents::potion).flatMap(Holder::unwrapKey).map(key -> "potion " + key.identifier());
        if (potion.isPresent()) return potion.get();
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, stack.getEnchantments());
        return enchantments.entrySet().stream().map(entry -> entry.getKey().getRegisteredName() + " " + entry.getIntValue()).sorted().collect(Collectors.joining(", "));
    }

    /** For the picture in the menu. */
    static ItemStack show(Thing thing) {
        Item item = BuiltInRegistries.ITEM.getOptional(Identifier.parse(thing.item)).orElse(null);
        if (item == null) return ItemStack.EMPTY;
        if (thing.detail.startsWith("potion ")) {
            Optional<Holder.Reference<Potion>> potion = BuiltInRegistries.POTION.get(Identifier.parse(thing.detail.substring(7)));
            if (potion.isPresent()) return PotionContents.createItemStack(item, potion.get());
        }
        ItemStack stack = new ItemStack(item);
        if (!thing.detail.isEmpty()) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    /** How good this stack fits: 4 is exactly the same, 3 has other enchantments, 2 is the same kind of tool, 1 is other food, 0 is wrong. */
    static int fits(Thing thing, ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(thing.item)) {
            String detail = detail(stack);
            return detail.equals(thing.detail) ? 4 : detail.startsWith("potion ") || thing.detail.startsWith("potion ") ? 0 : 3;
        }
        ItemStack wanted = show(thing);
        if (wanted.isEmpty()) return 0;
        for (TagKey<Item> tag : SAME) if (stack.is(tag) && wanted.is(tag)) return 2;
        return meal(stack) && meal(wanted) ? 1 : 0;
    }

    /** Normal food. Golden apples aren't, you eat them for something else. */
    private static boolean meal(ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        return food != null && !food.canAlwaysEat();
    }

    /** Which stack goes where: the key is the slot of the kit, the value is where the stack is now. */
    static Map<Integer, Integer> plan(Kit kit, Inventory inventory) {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < ARMOR; i++) free.add(i);
        if (kit.things.containsKey(HAND)) free.add(HAND);
        Map<Integer, Integer> plan = new TreeMap<>();
        for (int level = 4; level > 0; level--) {
            for (Map.Entry<Integer, Thing> want : kit.things.entrySet()) {
                int slot = want.getKey();
                if (plan.containsKey(slot) || slot >= ARMOR && slot < HAND && !inventory.getItem(slot).isEmpty()) continue; // you wear something already
                int best = -1;
                for (int from : free) {
                    if (fits(want.getValue(), inventory.getItem(from)) == level && (best < 0 || better(inventory.getItem(from), inventory.getItem(best), from == slot))) best = from;
                }
                if (best < 0) continue;
                plan.put(slot, best);
                free.remove((Integer) best);
            }
        }
        return plan;
    }

    private static boolean better(ItemStack a, ItemStack b, boolean right) {
        int compare = Integer.compare(a.getMaxDamage(), b.getMaxDamage());
        if (compare == 0) compare = Integer.compare(a.getCount(), b.getCount());
        return compare > 0 || compare == 0 && right;
    }
}
