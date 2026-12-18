package com.bridgelib.core;

import com.bridgelib.BridgeLib;
import com.google.gson.JsonElement;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = BridgeLib.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DynamicRecipeInjector {

    public static final String PACK_ID = BridgeLib.MOD_ID + "_dynamic_recipes";

    private static final byte[] PACK_META = "{\"pack\":{\"description\":\"BridgeLib dynamic recipes\",\"pack_format\":15}}"
            .getBytes(StandardCharsets.UTF_8);

    private static final Map<ResourceLocation, Supplier<JsonElement>> RECIPES = new ConcurrentHashMap<>();

    private DynamicRecipeInjector() {
    }

    public static void register(final ResourceLocation id, final Supplier<? extends JsonElement> json) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(json, "json");
        final Supplier<JsonElement> previous = RECIPES.put(id, json::get);
        if (previous != null) {
            BridgeLib.LOGGER.warn("Dynamic recipe {} was already registered and has been replaced", id);
        }
    }

    public static void register(final ResourceLocation id, final JsonElement json) {
        Objects.requireNonNull(json, "json");
        final JsonElement copy = json.deepCopy();
        register(id, () -> copy);
    }

    public static boolean unregister(final ResourceLocation id) {
        return RECIPES.remove(Objects.requireNonNull(id, "id")) != null;
    }

    public static boolean isRegistered(final ResourceLocation id) {
        return RECIPES.containsKey(Objects.requireNonNull(id, "id"));
    }

    public static int size() {
        return RECIPES.size();
    }

    @SubscribeEvent
    public static void onAddPackFinders(final AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) {
            return;
        }
        event.addRepositorySource(consumer -> {
            final Pack pack = Pack.readMetaAndCreate(
                    PACK_ID,
                    Component.literal("BridgeLib Dynamic Recipes"),
                    true,
                    MemoryPack::new,
                    PackType.SERVER_DATA,
                    Pack.Position.BOTTOM,
                    PackSource.BUILT_IN
            );
            if (pack != null) {
                consumer.accept(pack);
            }
        });
    }

    private static Map<ResourceLocation, byte[]> snapshot() {
        final Map<ResourceLocation, byte[]> out = new HashMap<>(Math.max(16, RECIPES.size() * 2));
        for (final Map.Entry<ResourceLocation, Supplier<JsonElement>> entry : RECIPES.entrySet()) {
            final ResourceLocation id = entry.getKey();
            try {
                final JsonElement json = entry.getValue().get();
                if (json == null) {
                    continue;
                }
                out.put(
                        new ResourceLocation(id.getNamespace(), "recipes/" + id.getPath() + ".json"),
                        json.toString().getBytes(StandardCharsets.UTF_8)
                );
            } catch (final RuntimeException exception) {
                BridgeLib.LOGGER.error("Failed to serialize dynamic recipe {}", id, exception);
            }
        }
        return Map.copyOf(out);
    }

    private static final class MemoryPack extends AbstractPackResources {

        private final Object lock = new Object();
        private volatile Map<ResourceLocation, byte[]> data;

        private MemoryPack(final String name) {
            super(name, true);
        }

        private Map<ResourceLocation, byte[]> data() {
            Map<ResourceLocation, byte[]> local = data;
            if (local == null) {
                synchronized (lock) {
                    local = data;
                    if (local == null) {
                        local = snapshot();
                        data = local;
                    }
                }
            }
            return local;
        }

        @Nullable
        @Override
        public IoSupplier<InputStream> getRootResource(final String... elements) {
            if (elements.length == 1 && "pack.mcmeta".equals(elements[0])) {
                return () -> new ByteArrayInputStream(PACK_META.getBytes(java.nio.charset.StandardCharsets.UTF_8));

            }
            return null;
        }

        @Nullable
        @Override
        public IoSupplier<InputStream> getResource(final PackType type, final ResourceLocation location) {
            if (type != PackType.SERVER_DATA) {
                return null;
            }
            final byte[] bytes = data().get(location);
            if (bytes == null) {
                return null;
            }
            return () -> new ByteArrayInputStream(bytes);
        }

        @Override
        public void listResources(final PackType type, final String namespace, final String path, final ResourceOutput output) {
            if (type != PackType.SERVER_DATA) {
                return;
            }
            final String prefix = path.endsWith("/") ? path : path + "/";
            for (final Map.Entry<ResourceLocation, byte[]> entry : data().entrySet()) {
                final ResourceLocation location = entry.getKey();
                if (location.getNamespace().equals(namespace) && location.getPath().startsWith(prefix)) {
                    final byte[] bytes = entry.getValue();
                    output.accept(location, () -> new ByteArrayInputStream(bytes));
                }
            }
        }

        @Override
        public Set<String> getNamespaces(final PackType type) {
            if (type != PackType.SERVER_DATA) {
                return Set.of();
            }
            final Set<String> namespaces = new HashSet<>();
            for (final ResourceLocation location : data().keySet()) {
                namespaces.add(location.getNamespace());
            }
            return namespaces;
        }

        @Override
        public void close() {
        }
    }
}
