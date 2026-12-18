package com.bridgelib.compat.jade;

import com.bridgelib.BridgeLib;
import com.bridgelib.api.BridgeJade;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class BridgeJadePlugin implements IWailaPlugin {

    @Override
    public void registerClient(final IWailaClientRegistration registration) {
        registration.registerBlockComponent(BlockProvider.INSTANCE, Block.class);
        registration.registerEntityComponent(EntityProvider.INSTANCE, Entity.class);
    }

    private enum BlockProvider implements IBlockComponentProvider {
        INSTANCE;

        private static final ResourceLocation UID = BridgeLib.id("block_tooltip");

        @Override
        public void appendTooltip(final ITooltip tooltip, final BlockAccessor accessor, final IPluginConfig config) {
            for (final Component line : BridgeJade.collectBlockTooltips(accessor.getBlockState())) {
                tooltip.add(line);
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }

    private enum EntityProvider implements IEntityComponentProvider {
        INSTANCE;

        private static final ResourceLocation UID = BridgeLib.id("entity_tooltip");

        @Override
        public void appendTooltip(final ITooltip tooltip, final EntityAccessor accessor, final IPluginConfig config) {
            for (final Component line : BridgeJade.collectEntityTooltips(accessor.getEntity())) {
                tooltip.add(line);
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }
}
