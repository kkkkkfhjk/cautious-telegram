package com.cursedspirit.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class KeyBindings {
    public static final KeyMapping CAPTURE_KEY = new KeyMapping(
            "key.cursedspirit.capture",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R, // 默认按键 R
            "category.cursedspirit"
    );
}
