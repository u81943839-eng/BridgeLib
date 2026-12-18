package com.bridgelib;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(BridgeLib.MOD_ID)
public final class BridgeLib {

    public static final String MOD_ID = "bridgelib";
    public static final Logger LOGGER = LogUtils.getLogger();

    public BridgeLib() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(BridgeLib::onCommonSetup);
    }

    private static void onCommonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> LOGGER.info(
                "BridgeLib initialized. Integrations: jei={}, emi={}, jade={}, curios={}",
                isLoaded("jei"),
                isLoaded("emi"),
                isLoaded("jade"),
                isLoaded("curios")
        ));
    }

    public static boolean isLoaded(final String modId) {
        final ModList list = ModList.get();
        return list != null && list.isLoaded(modId);
    }

    public static ResourceLocation id(final String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
