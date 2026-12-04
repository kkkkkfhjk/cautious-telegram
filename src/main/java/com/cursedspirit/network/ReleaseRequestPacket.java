package com.cursedspirit.network;

import com.cursedspirit.item.SpiritPanelItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 客户端 GUI 点击"放出" -> 服务端放出对应序号的生物 */
public class ReleaseRequestPacket {

    public final int index;

    public ReleaseRequestPacket(int index) {
        this.index = index;
    }

    public static void encode(ReleaseRequestPacket msg, net.minecraft.network.FriendlyByteBuf buf) {
        buf.writeVarInt(msg.index);
    }

    public static ReleaseRequestPacket decode(net.minecraft.network.FriendlyByteBuf buf) {
        return new ReleaseRequestPacket(buf.readVarInt());
    }

    public static void handle(ReleaseRequestPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) {
                return;
            }
            ItemStack panel = OpenPanelRequestPacket.findPanel(player);
            if (panel != null) {
                SpiritPanelItem.releaseEntity(player.level(), player, panel, msg.index);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
