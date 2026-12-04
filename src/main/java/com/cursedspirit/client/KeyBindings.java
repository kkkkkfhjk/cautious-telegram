package com.cursedspirit.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class KeyBindings {
    public static final KeyMapping CAPTURE_KEY = new KeyMapping(
            "key.cursedspirit.capture", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.cursedspirit");

    public static final KeyMapping OPEN_PANEL_KEY = new KeyMapping(
            "key.cursedspirit.open_panel", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_P, "category.cursedspirit");
}
