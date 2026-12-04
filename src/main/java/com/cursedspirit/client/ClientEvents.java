package com.cursedspirit.client;

import com.cursedspirit.network.CapturePacket;
import com.cursedspirit.network.ModNetwork;
import com.cursedspirit.network.OpenPanelRequestPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.apache.commons.lang3.ArrayUtils;

@Mod.EventBusSubscriber(modid = "cursedspirit", value = Dist.CLIENT)
public class ClientEvents {

    private static boolean keysRegistered = false;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();

        // 首次 tick 时把按键注册进游戏（原工程里按键其实没注册过，顺手修掉）
        if (!keysRegistered && mc.options != null) {
            keysRegistered = true;
            mc.options.keyMappings = ArrayUtils.add(mc.options.keyMappings, KeyBindings.CAPTURE_KEY);
            mc.options.keyMappings = ArrayUtils.add(mc.options.keyMappings, KeyBindings.OPEN_PANEL_KEY);
        }

        while (KeyBindings.CAPTURE_KEY.consumeClick()) {
            ModNetwork.INSTANCE.sendToServer(new CapturePacket());
        }

        while (KeyBindings.OPEN_PANEL_KEY.consumeClick()) {
            Player player = mc.player;
            if (player != null && OpenPanelRequestPacket.findPanel(player) != null) {
                ModNetwork.INSTANCE.sendToServer(new OpenPanelRequestPacket());
            }
        }
    }
}
