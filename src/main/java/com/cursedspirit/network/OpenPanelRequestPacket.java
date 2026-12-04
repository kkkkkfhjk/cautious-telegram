package com.cursedspirit.network;

import com.cursedspirit.item.SpiritPanelItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/** 客户端按键请求打开面板 -> 服务端把面板数据发回去 */
public class OpenPanelRequestPacket {

    public OpenPanelRequestPacket() {}

    public static void encode(OpenPanelRequestPacket msg, net.minecraft.network.FriendlyByteBuf buf) {}

    public static OpenPanelRequestPacket decode(net.minecraft.network.FriendlyByteBuf buf) {
        return new OpenPanelRequestPacket();
    }

    public static void handle(OpenPanelRequestPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) {
                return;
            }
            ItemStack panel = findPanel(player);
            if (panel != null) {
                ModNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
                        new PanelDataPacket(PanelDataPacket.collect(panel)));
            }
        });
        ctx.get().setPacketHandled(true);
    }

    /** 主手优先，其次副手 */
    public static ItemStack findPanel(Player player) {
        if (player.getMainHandItem().getItem() instanceof SpiritPanelItem) {
            return player.getMainHandItem();
        }
        if (player.getOffhandItem().getItem() instanceof SpiritPanelItem) {
            return player.getOffhandItem();
        }
        return null;
    }
}
