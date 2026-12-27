package dev.voss.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class VossScreen extends Screen {
    private enum Tab { ESP, ALERTS, SETTINGS, MISC, ABOUT }
    private static Tab activeTab = Tab.ESP;
    private static final Deque<String> ALERT_HISTORY = new ArrayDeque<>();
    private static final int PURPLE = 0xFFB34CFF;
    private static final int SOFT_PURPLE = 0xFFD8B2FF;
    private static final int PANEL = 0xF10B0811;
    private static final int PANEL_2 = 0xFF171020;
    private static final int BORDER = 0xFF65219B;

    private EditBox oreSearch;
    private EditBox blockSearch;
    private EditBox staffNames;
    private EditBox rangeField;
    private int oreOffset;
    private int blockOffset;
    private List<String> allBlockIds = List.of();
    private List<String> oreIds = List.of();
    private Button oreToggle;
    private Button blockToggle;
    private Button alertToggle;

    public VossScreen() {
        super(Component.literal("VOSS CLIENT"));
        refreshRegistryLists();
    }

    public static void addAlert(String text) {
        ALERT_HISTORY.addFirst(text);
        while (ALERT_HISTORY.size() > 8) ALERT_HISTORY.removeLast();
    }

    private void refreshRegistryLists() {
        allBlockIds = BuiltInRegistries.BLOCK.keySet().stream()
                .map(Identifier::toString).sorted().toList();
        oreIds = allBlockIds.stream().filter(id -> {
            String path = id.substring(id.indexOf(':') + 1);
            return path.endsWith("_ore") || path.equals("ancient_debris");
        }).toList();
    }

    @Override
    protected void init() {
        clearWidgets();
        int x = (width - 680) / 2;
        int y = (height - 420) / 2;
        int tabY = y + 56;
        addTabButton(x + 18, tabY, "ESP", Tab.ESP);
        addTabButton(x + 148, tabY, "Alerts", Tab.ALERTS);
        addTabButton(x + 278, tabY, "Settings", Tab.SETTINGS);
        addTabButton(x + 408, tabY, "Misc", Tab.MISC);
        addTabButton(x + 538, tabY, "About", Tab.ABOUT);

        if (activeTab == Tab.ESP) {
            oreSearch = new EditBox(font, x + 30, y + 120, 294, 22, Component.literal("Search ores"));
            oreSearch.setHint(Component.literal("Search ores..."));
            addRenderableWidget(oreSearch);
            blockSearch = new EditBox(font, x + 356, y + 120, 294, 22, Component.literal("Search blocks"));
            blockSearch.setHint(Component.literal("Search every block by name or ID..."));
            addRenderableWidget(blockSearch);
            oreToggle = addRenderableWidget(Button.builder(toggleText("Ore ESP", VossClient.CONFIG.oreEspEnabled), b -> {
                VossClient.CONFIG.oreEspEnabled = !VossClient.CONFIG.oreEspEnabled;
                b.setMessage(toggleText("Ore ESP", VossClient.CONFIG.oreEspEnabled));
                VossClient.CONFIG.save();
            }).bounds(x + 30, y + 91, 135, 22).build());
            blockToggle = addRenderableWidget(Button.builder(toggleText("Block ESP", VossClient.CONFIG.blockEspEnabled), b -> {
                VossClient.CONFIG.blockEspEnabled = !VossClient.CONFIG.blockEspEnabled;
                b.setMessage(toggleText("Block ESP", VossClient.CONFIG.blockEspEnabled));
                VossClient.CONFIG.save();
            }).bounds(x + 356, y + 91, 135, 22).build());
        } else if (activeTab == Tab.ALERTS) {
            staffNames = new EditBox(font, x + 30, y + 142, 620, 24, Component.literal("Staff usernames"));
            staffNames.setValue(String.join(", ", VossClient.CONFIG.staffNames));
            staffNames.setHint(Component.literal("Staff usernames separated by commas"));
            addRenderableWidget(staffNames);
            rangeField = new EditBox(font, x + 30, y + 204, 90, 24, Component.literal("Range"));
            rangeField.setValue(Integer.toString(VossClient.CONFIG.alertRange));
            rangeField.setFilter(s -> s.isEmpty() || s.matches("\\d{0,3}"));
            addRenderableWidget(rangeField);
            alertToggle = addRenderableWidget(Button.builder(toggleText("Admin alerts", VossClient.CONFIG.alertsEnabled), b -> {
                VossClient.CONFIG.alertsEnabled = !VossClient.CONFIG.alertsEnabled;
                b.setMessage(toggleText("Admin alerts", VossClient.CONFIG.alertsEnabled));
                VossClient.CONFIG.save();
            }).bounds(x + 30, y + 252, 150, 24).build());
            addRenderableWidget(Button.builder(Component.literal("Save alert settings"), b -> saveAlertSettings())
                    .bounds(x + 190, y + 252, 180, 24).build());
        } else if (activeTab == Tab.SETTINGS) {
            addRenderableWidget(Button.builder(Component.literal("Reset selections"), b -> {
                VossClient.CONFIG.selectedOres.clear();
                VossClient.CONFIG.selectedBlocks.clear();
                VossClient.CONFIG.save();
            }).bounds(x + 30, y + 112, 170, 24).build());
        }
    }

    private static Component toggleText(String name, boolean enabled) {
        return Component.literal(name + ": " + (enabled ? "ON" : "OFF"));
    }

    private void addTabButton(int x, int y, String label, Tab tab) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            if (activeTab != tab) {
                activeTab = tab;
                oreOffset = 0;
                blockOffset = 0;
                init();
            }
        }).bounds(x, y, 122, 24).build());
    }

    private void saveAlertSettings() {
        VossClient.CONFIG.staffNames.clear();
        for (String name : staffNames.getValue().split(",")) {
            String trimmed = name.trim().toLowerCase(Locale.ROOT);
            if (!trimmed.isEmpty()) VossClient.CONFIG.staffNames.add(trimmed);
        }
        try {
            VossClient.CONFIG.alertRange = Math.max(8, Math.min(128, Integer.parseInt(rangeField.getValue())));
        } catch (NumberFormatException ignored) {
            VossClient.CONFIG.alertRange = 32;
        }
        VossClient.CONFIG.save();
        rangeField.setValue(Integer.toString(VossClient.CONFIG.alertRange));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        int x = (width - 680) / 2;
        int y = (height - 420) / 2;
        g.fill(x, y, x + 680, y + 420, PANEL);
        g.fill(x, y, x + 680, y + 3, PURPLE);
        g.fill(x, y + 82, x + 680, y + 84, BORDER);
        g.renderOutline(x, y, 680, 420, PURPLE);
        g.drawString(font, "VOSS", x + 22, y + 19, 0xFFFFFFFF);
        g.drawString(font, "CLIENT", x + 80, y + 19, PURPLE);
        g.drawString(font, "PREMIUM  ·  1.0.0", x + 510, y + 21, SOFT_PURPLE);
        g.drawString(font, "F6  Toggle menu", x + 24, y + 397, SOFT_PURPLE);

        switch (activeTab) {
            case ESP -> renderEsp(g, x, y);
            case ALERTS -> renderAlerts(g, x, y);
            case SETTINGS -> renderSettings(g, x, y);
            case MISC -> renderMisc(g, x, y);
            case ABOUT -> renderAbout(g, x, y);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderEsp(GuiGraphics g, int x, int y) {
        g.fill(x + 18, y + 88, x + 336, y + 378, PANEL_2);
        g.fill(x + 344, y + 88, x + 662, y + 378, PANEL_2);
        g.drawString(font, "ORE ESP", x + 30, y + 105, PURPLE);
        g.drawString(font, "BLOCK ESP", x + 356, y + 105, PURPLE);
        g.drawString(font, "Search and select ore blocks", x + 30, y + 151, SOFT_PURPLE);
        g.drawString(font, "Search all registered blocks", x + 356, y + 151, SOFT_PURPLE);

        List<String> visibleOres = filtered(oreIds, oreSearch == null ? "" : oreSearch.getValue());
        List<String> visibleBlocks = filtered(allBlockIds, blockSearch == null ? "" : blockSearch.getValue());
        drawRows(g, visibleOres, VossClient.CONFIG.selectedOres, x + 30, y + 180, oreOffset, 7);
        drawRows(g, visibleBlocks, VossClient.CONFIG.selectedBlocks, x + 356, y + 180, blockOffset, 7);
        g.drawString(font, "Right-click a row to select only that block. Scroll over a list to browse.", x + 30, y + 383, SOFT_PURPLE);
    }

    private List<String> filtered(List<String> source, String query) {
        String q = query == null ? "" : query.toLowerCase(Locale.ROOT).trim();
        if (q.isEmpty()) return source;
        return source.stream().filter(id -> id.toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    private void drawRows(GuiGraphics g, List<String> values, Set<String> selected, int x, int y, int offset, int count) {
        for (int i = 0; i < count; i++) {
            int index = offset + i;
            if (index >= values.size()) break;
            String id = values.get(index);
            int rowY = y + i * 27;
            boolean active = selected.contains(id);
            g.fill(x, rowY, x + 294, rowY + 23, active ? 0xFF32134A : 0xFF100C17);
            g.renderOutline(x, rowY, 294, 23, active ? PURPLE : BORDER);
            String label = id.substring(id.indexOf(':') + 1).replace('_', ' ');
            g.drawString(font, label, x + 8, rowY + 7, active ? 0xFFFFFFFF : SOFT_PURPLE);
            g.drawString(font, active ? "[x]" : "[ ]", x + 263, rowY + 7, active ? PURPLE : 0xFF887394);
        }
    }

    private void renderAlerts(GuiGraphics g, int x, int y) {
        g.fill(x + 20, y + 92, x + 660, y + 374, PANEL_2);
        g.drawString(font, "ADMIN ALERT SYSTEM", x + 30, y + 108, PURPLE);
        g.drawString(font, "Add known staff usernames from the server's public staff list.", x + 30, y + 126, SOFT_PURPLE);
        g.drawString(font, "Detection is username-based; servers do not expose a universal admin flag.", x + 30, y + 178, 0xFFFFC98A);
        g.drawString(font, "Alert radius (8–128 blocks)", x + 30, y + 190, SOFT_PURPLE);
        g.drawString(font, "Recent alerts", x + 30, y + 294, PURPLE);
        int lineY = y + 313;
        if (ALERT_HISTORY.isEmpty()) {
            g.drawString(font, "No alerts yet.", x + 30, lineY, 0xFFB7A6C5);
        } else {
            for (String alert : ALERT_HISTORY) {
                if (lineY > y + 365) break;
                g.drawString(font, "• " + alert, x + 30, lineY, SOFT_PURPLE);
                lineY += 15;
            }
        }
    }

    private void renderSettings(GuiGraphics g, int x, int y) {
        g.fill(x + 20, y + 92, x + 660, y + 374, PANEL_2);
        g.drawString(font, "SETTINGS", x + 30, y + 110, PURPLE);
        g.drawString(font, "Menu key: F6", x + 30, y + 142, SOFT_PURPLE);
        g.drawString(font, "Configuration: .minecraft/config/voss-client.properties", x + 30, y + 164, SOFT_PURPLE);
        g.drawString(font, "Selected ores: " + VossClient.CONFIG.selectedOres.size(), x + 30, y + 198, SOFT_PURPLE);
        g.drawString(font, "Selected blocks: " + VossClient.CONFIG.selectedBlocks.size(), x + 30, y + 220, SOFT_PURPLE);
    }

    private void renderMisc(GuiGraphics g, int x, int y) {
        g.fill(x + 20, y + 92, x + 660, y + 374, PANEL_2);
        g.drawString(font, "MISC", x + 30, y + 110, PURPLE);
        g.drawString(font, "This tab is reserved for extra client options.", x + 30, y + 145, SOFT_PURPLE);
    }

    private void renderAbout(GuiGraphics g, int x, int y) {
        g.fill(x + 20, y + 92, x + 660, y + 374, PANEL_2);
        g.drawString(font, "VOSS CLIENT", x + 30, y + 110, PURPLE);
        g.drawString(font, "Minecraft Java 1.21.11 · Fabric · Client-side", x + 30, y + 145, SOFT_PURPLE);
        g.drawString(font, "Black / purple interface · Searchable registry selectors · Staff watchlist alerts", x + 30, y + 168, SOFT_PURPLE);
        g.drawString(font, "Only use client-side highlights on worlds and servers where permitted.", x + 30, y + 207, 0xFFFFC98A);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = (width - 680) / 2;
        int y = (height - 420) / 2;
        if (mouseY >= y + 56 && mouseY <= y + 80) {
            int idx = (int) ((mouseX - (x + 18)) / 130);
            if (idx >= 0 && idx < 5) {
                activeTab = Tab.values()[idx];
                init();
                return true;
            }
        }
        if (activeTab == Tab.ESP && mouseY >= y + 180 && mouseY < y + 180 + 7 * 27) {
            int row = (int) ((mouseY - (y + 180)) / 27);
            if (mouseX >= x + 30 && mouseX <= x + 324) {
                toggleSelection(filtered(oreIds, oreSearch.getValue()), VossClient.CONFIG.selectedOres, oreOffset + row, button);
                VossClient.CONFIG.save();
                return true;
            }
            if (mouseX >= x + 356 && mouseX <= x + 650) {
                toggleSelection(filtered(allBlockIds, blockSearch.getValue()), VossClient.CONFIG.selectedBlocks, blockOffset + row, button);
                VossClient.CONFIG.save();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void toggleSelection(List<String> visible, Set<String> selection, int index, int button) {
        if (index < 0 || index >= visible.size()) return;
        String chosen = visible.get(index);
        if (button == 1) {
            selection.clear();
            selection.add(chosen);
        } else if (button == 0) {
            if (!selection.add(chosen)) selection.remove(chosen);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (activeTab == Tab.ESP) {
            int x = (width - 680) / 2;
            int y = (height - 420) / 2;
            int step = verticalAmount < 0 ? 1 : -1;
            if (mouseY >= y + 180 && mouseY < y + 180 + 7 * 27) {
                if (mouseX >= x + 30 && mouseX <= x + 324) {
                    oreOffset = Math.max(0, Math.min(Math.max(0, filtered(oreIds, oreSearch.getValue()).size() - 7), oreOffset + step));
                    return true;
                }
                if (mouseX >= x + 356 && mouseX <= x + 650) {
                    blockOffset = Math.max(0, Math.min(Math.max(0, filtered(allBlockIds, blockSearch.getValue()).size() - 7), blockOffset + step));
                    return true;
                }
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void onClose() {
        VossClient.CONFIG.save();
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
