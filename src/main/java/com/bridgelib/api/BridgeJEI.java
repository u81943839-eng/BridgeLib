package com.bridgelib.api;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class BridgeJEI {

    private static final Object LOCK = new Object();
    private static final Set<Item> HIDDEN = ConcurrentHashMap.newKeySet();
    private static final Map<Item, CopyOnWriteArrayList<List<Component>>> INFO = new ConcurrentHashMap<>();

    private static Consumer<Collection<Item>> runtimeHider;

    private BridgeJEI() {
    }

    public static void hideItem(final Item item) {
        Objects.requireNonNull(item, "item");
        hideItems(Collections.singleton(item));
    }

    public static void hideItems(final Collection<Item> items) {
        Objects.requireNonNull(items, "items");
        final List<Item> added = new ArrayList<>(items.size());
        synchronized (LOCK) {
            for (final Item item : items) {
                Objects.requireNonNull(item, "item");
                if (item != Items.AIR && HIDDEN.add(item)) {
                    added.add(item);
                }
            }
            if (!added.isEmpty() && runtimeHider != null) {
                runtimeHider.accept(Collections.unmodifiableList(added));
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

    public static void bindRuntime(final Consumer<Collection<Item>> hider) {
        Objects.requireNonNull(hider, "hider");
        synchronized (LOCK) {
            runtimeHider = hider;
            if (!HIDDEN.isEmpty()) {
                hider.accept(new HashSet<>(HIDDEN));
            }
        }
    }

    public static void unbindRuntime() {
        synchronized (LOCK) {
            runtimeHider = null;
        }
    }
}
