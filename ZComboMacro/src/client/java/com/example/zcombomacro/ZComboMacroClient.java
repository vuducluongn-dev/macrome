package com.example.zcombomacro;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ZComboMacroClient implements ClientModInitializer {
    private static final String MOD_ID = "zcombomacro";
    private static final Path CONFIG = Path.of("config", "z-combo-macro.properties");
    private static final InputConstants.Key KEY_Z = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_Z);
    private static final InputConstants.Key KEY_X = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_X);
    private static final InputConstants.Key KEY_Q = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_Q);
    private static final InputConstants.Key MOUSE_RIGHT = InputConstants.Type.MOUSE.getOrCreate(GLFW.GLFW_MOUSE_BUTTON_RIGHT);

    private KeyMapping activateKey;
    private KeyMapping slowerKey;
    private KeyMapping fasterKey;
    private int delayMs = 50;
    private int step = -1;
    private int ticksUntilNext;
    private InputConstants.Key heldKey;

    // Each entry is one press in the requested sequence: Z, RMB, X, RMB, RMB, Q, RMB.
    private final InputConstants.Key[] sequence = { KEY_Z, MOUSE_RIGHT, KEY_X, MOUSE_RIGHT, MOUSE_RIGHT, KEY_Q, MOUSE_RIGHT };

    @Override
    public void onInitializeClient() {
        loadConfig();
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "controls"));
        activateKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.zcombomacro.activate", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, category));
        slowerKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.zcombomacro.slower", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F6, category));
        fasterKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.zcombomacro.faster", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F7, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> tick(client));
    }

    private void tick(Minecraft client) {
        while (slowerKey.consumeClick()) setDelay(client, Math.min(1000, delayMs + 50));
        while (fasterKey.consumeClick()) setDelay(client, Math.max(50, delayMs - 50));

        if (activateKey.consumeClick() && step < 0) {
            step = 0;
            ticksUntilNext = 0;
            show(client, "Z Combo Macro: started");
        }

        if (step < 0) return;
        if (heldKey != null) {
            KeyMapping.set(heldKey, false);
            heldKey = null;
        }
        if (ticksUntilNext > 0) {
            ticksUntilNext--;
            return;
        }
        if (step >= sequence.length) {
            step = -1;
            show(client, "Z Combo Macro: complete");
            return;
        }

        // One press per game tick (50 ms).
        heldKey = sequence[step++];
        KeyMapping.set(heldKey, true);
        KeyMapping.click(heldKey);
        ticksUntilNext = Math.max(0, (int) Math.ceil(delayMs / 50.0) - 1);
    }

    private void setDelay(Minecraft client, int value) {
        delayMs = value;
        saveConfig();
        show(client, "Macro delay: " + delayMs + " ms (F6 slower / F7 faster)");
    }

    private void show(Minecraft client, String message) {
        if (client.player != null) client.player.displayClientMessage(Component.literal(message), true);
    }

    private void loadConfig() {
        try {
            Files.createDirectories(CONFIG.getParent());
            if (Files.exists(CONFIG)) {
                Properties properties = new Properties();
                try (InputStream in = Files.newInputStream(CONFIG)) { properties.load(in); }
                delayMs = Math.max(50, Math.min(1000, Integer.parseInt(properties.getProperty("delay_ms", "50"))));
            }
        } catch (Exception ignored) { delayMs = 50; }
    }

    private void saveConfig() {
        try {
            Files.createDirectories(CONFIG.getParent());
            Properties properties = new Properties();
            properties.setProperty("delay_ms", Integer.toString(delayMs));
            try (OutputStream out = Files.newOutputStream(CONFIG)) {
                properties.store(out, "Z Combo Macro settings");
            }
        } catch (IOException ignored) { }
    }
}
