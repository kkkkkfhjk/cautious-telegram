package com.cursedspirit.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("cursedspirit", "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    public static void register() {
        int id = 0;
        INSTANCE.registerMessage(id++, CapturePacket.class,
                CapturePacket::encode, CapturePacket::decode, CapturePacket::handle);
        INSTANCE.registerMessage(id++, OpenPanelRequestPacket.class,
                OpenPanelRequestPacket::encode, OpenPanelRequestPacket::decode, OpenPanelRequestPacket::handle);
        INSTANCE.registerMessage(id++, PanelDataPacket.class,
                PanelDataPacket::encode, PanelDataPacket::decode, PanelDataPacket::handle);
        INSTANCE.registerMessage(id++, ReleaseRequestPacket.class,
                ReleaseRequestPacket::encode, ReleaseRequestPacket::decode, ReleaseRequestPacket::handle);
    }
}
