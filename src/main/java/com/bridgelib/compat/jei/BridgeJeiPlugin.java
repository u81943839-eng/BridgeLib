package com.bridgelib.compat.jei;

import com.bridgelib.BridgeLib;
import com.bridgelib.api.BridgeJEI;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@JeiPlugin
public final class BridgeJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID = BridgeLib.id("jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipes(final IRecipeRegistration registration) {
        for (final Map.Entry<Item, List<List<Component>>> entry : BridgeJEI.snapshotInfo().entrySet()) {
            final ItemStack stack = new ItemStack(entry.getKey());
            for (final List<Component> lines : entry.getValue()) {
                registration.addIngredientInfo(stack, VanillaTypes.ITEM_STACK, lines.toArray(new Component[0]));
            }
        }
    }

    @Override
    public void onRuntimeAvailable(final IJeiRuntime runtime) {
        final IIngredientManager manager = runtime.getIngredientManager();
        BridgeJEI.bindRuntime(items -> hide(manager, items));
    }

    @Override
    public void onRuntimeUnavailable() {
        BridgeJEI.unbindRuntime();
    }

    private static void hide(final IIngredientManager manager, final Collection<Item> items) {
        final List<ItemStack> stacks = new ArrayList<>(items.size());
        for (final Item item : items) {
            stacks.add(new ItemStack(item));
        }
        Minecraft.getInstance().execute(() -> manager.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, stacks));
    }
}
