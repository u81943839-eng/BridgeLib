package com.bridgelib.api;

import com.bridgelib.BridgeLib;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

public final class BridgeJade {

    private static final Map<Block, CopyOnWriteArrayList<Function<BlockState, Component>>> BLOCKS = new ConcurrentHashMap<>();
    private static final Map<EntityType<?>, CopyOnWriteArrayList<Function<Entity, Component>>> ENTITIES = new ConcurrentHashMap<>();

    private BridgeJade() {
    }

    public static void addBlockTooltip(final Block block, final Function<BlockState, Component> provider) {
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(provider, "provider");
        BLOCKS.computeIfAbsent(block, key -> new CopyOnWriteArrayList<>()).add(provider);
    }

    public static void addEntityTooltip(final EntityType<?> type, final Function<Entity, Component> provider) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(provider, "provider");
        ENTITIES.computeIfAbsent(type, key -> new CopyOnWriteArrayList<>()).add(provider);
    }

    public static List<Component> collectBlockTooltips(final BlockState state) {
        if (BLOCKS.isEmpty()) {
            return Collections.emptyList();
        }
        final CopyOnWriteArrayList<Function<BlockState, Component>> providers = BLOCKS.get(state.getBlock());
        return providers == null ? Collections.emptyList() : evaluate(providers, state);
    }

    public static List<Component> collectEntityTooltips(final Entity entity) {
        if (ENTITIES.isEmpty()) {
            return Collections.emptyList();
        }
        final CopyOnWriteArrayList<Function<Entity, Component>> providers = ENTITIES.get(entity.getType());
        return providers == null ? Collections.emptyList() : evaluate(providers, entity);
    }

    private static <T> List<Component> evaluate(final CopyOnWriteArrayList<Function<T, Component>> providers, final T subject) {
        final List<Component> result = new ArrayList<>(providers.size());
        for (final Function<T, Component> provider : providers) {
            try {
                final Component component = provider.apply(subject);
                if (component != null) {
                    result.add(component);
                }
            } catch (final RuntimeException exception) {
                providers.remove(provider);
                BridgeLib.LOGGER.error("Tooltip provider threw an exception and was removed", exception);
            }
        }
        return result;
    }
}
