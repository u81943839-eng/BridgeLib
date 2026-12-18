package com.bridgelib.compat.curios;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import top.theillusivec4.curios.api.CuriosApi;

public final class BridgeCuriosCompat {

    private BridgeCuriosCompat() {
    }

    public static boolean isEquipped(final LivingEntity entity, final Item item) {
        return CuriosApi.getCuriosInventory(entity)
                .map(handler -> handler.isEquipped(item))
                .orElse(false);
    }
}