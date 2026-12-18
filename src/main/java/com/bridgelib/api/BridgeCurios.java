package com.bridgelib.api;

import com.bridgelib.BridgeLib;
import com.bridgelib.compat.curios.BridgeCuriosCompat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

public final class BridgeCurios {

    public static final String MOD_ID = "curios";

    private BridgeCurios() {
    }

    public static boolean isAvailable() {
        return BridgeLib.isLoaded(MOD_ID);
    }

    public static boolean isEquipped(final LivingEntity entity, final Item item) {
        if (entity == null || item == null || !isAvailable()) {
            return false;
        }
        try {
            return BridgeCuriosCompat.isEquipped(entity, item);
        } catch (final LinkageError error) {
            return false;
        }
    }
}