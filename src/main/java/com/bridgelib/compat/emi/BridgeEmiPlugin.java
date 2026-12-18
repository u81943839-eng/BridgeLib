package com.bridgelib.compat.emi;

import com.bridgelib.BridgeLib;
import com.bridgelib.api.BridgeEMI;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Map;
import java.util.Set;

@EmiEntrypoint
public final class BridgeEmiPlugin implements EmiPlugin {

    @Override
    public void register(final EmiRegistry registry) {
        final Set<Item> hidden = BridgeEMI.snapshotHidden();
        if (!hidden.isEmpty()) {
            registry.removeEmiStacks(stack -> {
                final ItemStack itemStack = stack.getItemStack();
                return !itemStack.isEmpty() && hidden.contains(itemStack.getItem());
            });
        }

        for (final Map.Entry<Item, List<List<Component>>> entry : BridgeEMI.snapshotInfo().entrySet()) {
            final Item item = entry.getKey();
            final ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
            if (key == null) {
                continue;
            }
            int index = 0;
            for (final List<Component> lines : entry.getValue()) {
                final ResourceLocation id = BridgeLib.id("info/" + key.getNamespace() + "/" + key.getPath() + "/" + index++);
                registry.addRecipe(new EmiInfoRecipe(List.<EmiIngredient>of(EmiStack.of(item)), lines, id));
            }
        }
    }
}