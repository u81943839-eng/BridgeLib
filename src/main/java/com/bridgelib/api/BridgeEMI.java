package com.bridgelib.api;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public final class BridgeEMI {

    private static final Set<Item> HIDDEN = ConcurrentHashMap.newKeySet();
    private static final Map<Item, CopyOnWriteArrayList<List<Component>>> INFO = new ConcurrentHashMap<>();

    private BridgeEMI() {
    }

    public static void hideItem(final Item item) {
        Objects.requireNonNull(item, "item");
        hideItems(Collections.singleton(item));
    }

    public static void hideItems(final Collection<Item> items) {
        Objects.requireNonNull(items, "items");
        for (final Item item : items) {
            Objects.requireNonNull(item, "item");
            if (item != Items.AIR) {
                HIDDEN.add(item);
            }
        }
    }

    public static void addInfo(final Item item, final Component... lines) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(lines, "lines");
        if (item == Items.AIR || lines.length == 0) {
            return;
        }
        final List<Component> copy = new ArrayList<>(lines.length);
        for (final Component line : lines) {
            copy.add(Objects.requireNonNull(line, "line"));
        }
        INFO.computeIfAbsent(item, key -> new CopyOnWriteArrayList<>()).add(List.copyOf(copy));
    }

    public static boolean isHidden(final Item item) {
        return HIDDEN.contains(item);
    }

    public static Set<Item> snapshotHidden() {
        return Set.copyOf(HIDDEN);
    }

    public static Map<Item, List<List<Component>>> snapshotInfo() {
        final Map<Item, List<List<Component>>> result = new LinkedHashMap<>();
        for (final Map.Entry<Item, CopyOnWriteArrayList<List<Component>>> entry : INFO.entrySet()) {
            result.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        return Collections.unmodifiableMap(result);
    }
}