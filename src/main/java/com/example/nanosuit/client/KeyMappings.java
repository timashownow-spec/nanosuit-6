package com.example.nanosuit.client;

import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class KeyMappings {
    private KeyMappings() {}

    public static final String CATEGORY = "key.categories.nanosuit";

    /** Включить / выключить костюм. */
    public static final KeyMapping TOGGLE = new KeyMapping("key.nanosuit.toggle", GLFW.GLFW_KEY_G, CATEGORY);
    /** Выдвинуть / убрать руку-пушку. */
    public static final KeyMapping CANNON = new KeyMapping("key.nanosuit.cannon", GLFW.GLFW_KEY_V, CATEGORY);
    /** Включить / выключить реактивный полёт. */
    public static final KeyMapping FLIGHT = new KeyMapping("key.nanosuit.flight", GLFW.GLFW_KEY_R, CATEGORY);
    /** Снять / надеть маску (шлем) костюма или меха. */
    public static final KeyMapping MASK = new KeyMapping("key.nanosuit.mask", GLFW.GLFW_KEY_H, CATEGORY);
    /** Надеть / снять меха-броню (усиленные пластины). */
    public static final KeyMapping MECH = new KeyMapping("key.nanosuit.mech", GLFW.GLFW_KEY_B, CATEGORY);
    /** Открыть окно отдельного слота. */
    public static final KeyMapping OPEN = new KeyMapping("key.nanosuit.open", GLFW.GLFW_KEY_N, CATEGORY);
}
