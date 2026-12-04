package com.cursedspirit.network;

import com.cursedspirit.client.PanelScreen;
import com.cursedspirit.item.SpiritPanelItem;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** 服务端 -> 客户端：面板内的生物列表，客户端收到后打开 GUI */
public class PanelDataPacket {

    public static class Entry {
        public final String name;
        public final float health, maxHealth, attack, armor;

        public Entry(String name, float health, float maxHealth, float attack, float armor) {
            this.name = name;
            this.health = health;
            this.maxHealth = maxHealth;
            this.attack = attack;
            this.armor = armor;
        }
    }

    public final List<Entry> entries;

    public PanelDataPacket(List<Entry> entries) {
        this.entries = entries;
    }

    public static List<Entry> collect(ItemStack stack) {
        List<Entry> out = new ArrayList<>();
        ListTag list = SpiritPanelItem.getEntities(stack);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag data = list.getCompound(i);
            out.add(new Entry(
                    SpiritPanelItem.getEntityName(data),
                    data.getFloat("Health"),
                    SpiritPanelItem.getAttributeBase(data, Attributes.MAX_HEALTH, 20.0F),
                    SpiritPanelItem.getAttributeBase(data, Attributes.ATTACK_DAMAGE, 0.0F),
                    SpiritPanelItem.getAttributeBase(data, Attributes.ARMOR, 0.0F)));
        }
        return out;
    }

    public static void encode(PanelDataPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entries.size());
        for (Entry e : msg.entries) {
            buf.writeUtf(e.name);
            buf.writeFloat(e.health);
            buf.writeFloat(e.maxHealth);
            buf.writeFloat(e.attack);
            buf.writeFloat(e.armor);
        }
    }

    public static PanelDataPacket decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Entry> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(new Entry(buf.readUtf(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat()));
        }
        return new PanelDataPacket(list);
    }

    public static void handle(PanelDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> Minecraft.getInstance().setScreen(new PanelScreen(msg.entries)));
        ctx.get().setPacketHandled(true);
    }
}
