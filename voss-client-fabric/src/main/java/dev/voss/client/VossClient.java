package dev.voss.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

public final class VossClient implements ClientModInitializer {
    public static final String MOD_ID = "vossclient";
    public static final VossConfig CONFIG = new VossConfig();
    private static KeyMapping openMenuKey;
    private static int tickCounter;
    private static final Set<String> currentlyAlerted = new HashSet<>();

    @Override
    public void onInitializeClient() {
        CONFIG.load();
        KeyMapping.Category category = new KeyMapping.Category(
                Identifier.fromNamespaceAndPath(MOD_ID, "main")
        );
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.vossclient.open_menu",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F6,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenuKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new VossScreen());
                } else if (client.screen instanceof VossScreen) {
                    client.setScreen(null);
                }
            }
            checkStaffNearby(client);
        });
    }

    private static void checkStaffNearby(Minecraft client) {
        if (!CONFIG.alertsEnabled || client.level == null || client.player == null) {
            currentlyAlerted.clear();
            return;
        }
        if (++tickCounter % 10 != 0) return;

        Set<String> detectedThisPass = new HashSet<>();
        for (Player other : client.level.players()) {
            if (other == client.player) continue;
            String username = other.getGameProfile().getName();
            String normalized = username.toLowerCase(Locale.ROOT);
            if (!CONFIG.staffNames.contains(normalized)) continue;
            double distance = client.player.distanceTo(other);
            if (distance <= CONFIG.alertRange) {
                detectedThisPass.add(normalized);
                if (!currentlyAlerted.contains(normalized)) {
                    String message = "§5[VOSS] §dSTAFF NEARBY §7- " + username
                            + " §8(" + Math.round(distance) + " blocks)";
                    client.player.displayClientMessage(Component.literal(message), false);
                    VossScreen.addAlert(username + " nearby · " + Math.round(distance) + " blocks");
                }
            }
        }
        currentlyAlerted.clear();
        currentlyAlerted.addAll(detectedThisPass);
    }

    public static final class VossConfig {
        public boolean oreEspEnabled = false;
        public boolean blockEspEnabled = false;
        public boolean alertsEnabled = true;
        public int alertRange = 32;
        public final Set<String> selectedOres = new HashSet<>();
        public final Set<String> selectedBlocks = new HashSet<>();
        public final Set<String> staffNames = new HashSet<>();
        private final Path file = FabricLoader.getInstance().getConfigDir().resolve("voss-client.properties");

        public VossConfig() {
            selectedOres.add("minecraft:diamond_ore");
            selectedOres.add("minecraft:deepslate_diamond_ore");
            selectedOres.add("minecraft:ancient_debris");
        }

        public void load() {
            if (!Files.exists(file)) return;
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(file)) {
                p.load(in);
                oreEspEnabled = Boolean.parseBoolean(p.getProperty("oreEspEnabled", "false"));
                blockEspEnabled = Boolean.parseBoolean(p.getProperty("blockEspEnabled", "false"));
                alertsEnabled = Boolean.parseBoolean(p.getProperty("alertsEnabled", "true"));
                alertRange = clamp(parseInt(p.getProperty("alertRange"), 32), 8, 128);
                loadSet(p.getProperty("selectedOres", ""), selectedOres);
                loadSet(p.getProperty("selectedBlocks", ""), selectedBlocks);
                loadSet(p.getProperty("staffNames", ""), staffNames);
            } catch (IOException e) {
                System.err.println("[VOSS] Could not read config: " + e.getMessage());
            }
        }

        public void save() {
            Properties p = new Properties();
            p.setProperty("oreEspEnabled", Boolean.toString(oreEspEnabled));
            p.setProperty("blockEspEnabled", Boolean.toString(blockEspEnabled));
            p.setProperty("alertsEnabled", Boolean.toString(alertsEnabled));
            p.setProperty("alertRange", Integer.toString(alertRange));
            p.setProperty("selectedOres", String.join(",", selectedOres));
            p.setProperty("selectedBlocks", String.join(",", selectedBlocks));
            p.setProperty("staffNames", String.join(",", staffNames));
            try {
                Files.createDirectories(file.getParent());
                try (OutputStream out = Files.newOutputStream(file)) {
                    p.store(out, "VOSS Client settings");
                }
            } catch (IOException e) {
                System.err.println("[VOSS] Could not save config: " + e.getMessage());
            }
        }

        private static void loadSet(String value, Set<String> target) {
            if (value == null || value.isBlank()) return;
            target.clear();
            for (String part : value.split(",")) {
                String item = part.trim();
                if (!item.isEmpty()) target.add(item.toLowerCase(Locale.ROOT));
            }
        }

        private static int parseInt(String value, int fallback) {
            try { return Integer.parseInt(value); }
            catch (NumberFormatException ignored) { return fallback; }
        }

        private static int clamp(int value, int min, int max) {
            return Math.max(min, Math.min(max, value));
        }
    }
}
