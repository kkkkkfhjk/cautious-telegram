package com.cursedspirit.client;

import com.cursedspirit.network.CapturePacket;
import com.cursedspirit.network.ModNetwork;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "cursedspirit", value = Dist.CLIENT)
public class ClientEvents {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            while (KeyBindings.CAPTURE_KEY.consumeClick()) {
                // 按下按键，发送网络包给服务器
                ModNetwork.INSTANCE.sendToServer(new CapturePacket());
            }
        }
    }
}
