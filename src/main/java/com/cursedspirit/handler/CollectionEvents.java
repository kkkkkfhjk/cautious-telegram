package com.cursedspirit.handler;

import com.cursedspirit.Config;
import com.cursedspirit.capability.PlayerCollection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/** 能力挂载 + 死亡/跨维度时的数据转移 */
@Mod.EventBusSubscriber(modid = "cursedspirit")
public class CollectionEvents {

    public static final Capability<PlayerCollection> COLLECTION =
            CapabilityManager.get(new CapabilityToken<PlayerCollection>() {});

    private static final ResourceLocation ID =
            new ResourceLocation("cursedspirit", "collection");

    @SubscribeEvent
    public void onAttach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(ID, new Provider());
        }
    }

    /** 死亡或切换维度时，把收藏复制到新玩家实例 */
    @SubscribeEvent
    public void onClone(PlayerEvent.Clone event) {
        if (!Config.KEEP_ON_DEATH && event.isWasDeath()) return;
        Player original = event.getOriginal();
        Player player = event.getPlayer();
        original.getCapability(COLLECTION).ifPresent(src ->
                player.getCapability(COLLECTION).ifPresent(dst -> dst.copyFrom(src)));
    }

    private static class Provider implements ICapabilityProvider {
        private final PlayerCollection collection = new PlayerCollection();
        private final LazyOptional<PlayerCollection> optional = LazyOptional.of(() -> collection);

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable net.minecraft.core.Direction side) {
            return COLLECTION.orEmpty(cap, optional);
        }
    }
}
