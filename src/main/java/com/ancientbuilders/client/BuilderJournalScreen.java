package com.ancientbuilders.client;

import com.ancientbuilders.network.JournalNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Responsive, server-authoritative adventure journal with visual relationship and atlas views. */
public final class BuilderJournalScreen extends Screen {
    private static final Page[] PAGES = {
            new Page("Overview", "overview"), new Page("Campaign", "campaign"),
            new Page("Quests", "quests"), new Page("Bonds", "bonds"),
            new Page("Atlas", "atlas"), new Page("Discoveries", "discoveries"),
            new Page("Factions", "civilizations"), new Page("Families", "families"),
            new Page("Abilities", "abilities"), new Page("Equipment", "equipment"),
            new Page("Diplomacy", "diplomacy"), new Page("Research", "research"),
            new Page("Supply", "supply"), new Page("Market", "market"), new Page("History", "history"),
            new Page("Legacy", "legacy"), new Page("Travel", "travel"),
            new Page("Conversations", "conversations"), new Page("Side Stories", "side_stories"),
            new Page("Milestones", "milestones")
    };

    private String selectedPage = "overview";
    private String pageTitle = "Adventure Overview";
    private String pageBody = "Connecting to the world journal…";
    private boolean loading = true;
    private boolean highContrast;
    private boolean largeText;
    private int scrollOffset;
    private List<FormattedCharSequence> cachedLines = List.of();
    private final List<Button> dynamicButtons = new ArrayList<>();
    private final List<Button> decisionButtons = new ArrayList<>();
    private final List<AtlasMarker> atlasMarkers = new ArrayList<>();
    private final List<BondMarker> bondMarkers = new ArrayList<>();
    private int atlasOriginX;
    private int atlasOriginZ;
    private AtlasMarker selectedAtlasMarker;
    private BondMarker selectedBondMarker;
    private int cachedWidth = -1;
    private boolean compactNavigation;
    private int contentTop;
    private int decisionRows;

    public BuilderJournalScreen() {
        super(Component.literal("Ancient Builders Journal"));
    }

    @Override
    protected void init() {
        dynamicButtons.clear();
        decisionButtons.clear();
        int panelWidth = panelWidth();
        int left = (this.width - panelWidth) / 2;
        compactNavigation = panelWidth < 560;
        int top = 8;
        if (compactNavigation) {
            addButton("‹", left + 10, top + 39, 42, 18, button -> selectRelative(-1));
            addButton("›", left + panelWidth - 52, top + 39, 42, 18, button -> selectRelative(1));
            contentTop = top + 78;
        } else {
            int columns = 5;
            int gap = 4;
            int buttonWidth = (panelWidth - 20 - gap * (columns - 1)) / columns;
            for (int index = 0; index < PAGES.length; index++) {
                Page page = PAGES[index];
                int x = left + 10 + (index % columns) * (buttonWidth + gap);
                int y = top + 39 + (index / columns) * 20;
                addButton(page.label(), x, y, buttonWidth, 17, button -> selectPage(page.id()));
            }
            contentTop = top + 126;
        }

        int footerY = this.height - 27;
        if (panelWidth < 450) {
            int x = left + 8;
            addButton("Load", x, footerY, 44, 18, button -> requestCurrentPage()); x += 48;
            addButton(highContrast ? "Normal" : "High", x, footerY, 48, 18, button -> {
                highContrast = !highContrast;
                button.setMessage(Component.literal(highContrast ? "Normal" : "High"));
            }); x += 52;
            addButton(largeText ? "A−" : "A+", x, footerY, 38, 18, button -> {
                largeText = !largeText; cachedWidth = -1;
                button.setMessage(Component.literal(largeText ? "A−" : "A+"));
            });
            addButton("Close", left + panelWidth - 54, footerY, 46, 18, button -> onClose());
        } else {
            int x = left + 10;
            addButton("Reload", x, footerY, 54, 18, button -> requestCurrentPage()); x += 58;
            addButton(highContrast ? "Normal" : "High C", x, footerY, 60, 18, button -> {
                highContrast = !highContrast;
                button.setMessage(Component.literal(highContrast ? "Normal" : "High C"));
            }); x += 64;
            addButton(largeText ? "A−" : "A+", x, footerY, 40, 18, button -> {
                largeText = !largeText; cachedWidth = -1;
                button.setMessage(Component.literal(largeText ? "A−" : "A+"));
            });
            addButton("Close", left + panelWidth - 64, footerY, 54, 18, button -> onClose());
        }
        requestCurrentPage();
    }

    private void addButton(String label, int x, int y, int width, int height,
                           java.util.function.Consumer<Button> action) {
        Button button = Button.builder(Component.literal(label), action::accept)
                .bounds(x, y, width, height).build();
        dynamicButtons.add(button);
        addRenderableWidget(button);
    }

    private int panelWidth() { return Math.max(220, Math.min(660, this.width - 16)); }

    private void selectRelative(int delta) {
        int index = pageIndex(selectedPage);
        selectPage(PAGES[Math.floorMod(index + delta, PAGES.length)].id());
    }

    private int pageIndex(String page) {
        for (int i = 0; i < PAGES.length; i++) if (PAGES[i].id().equals(page)) return i;
        return 0;
    }

    private void selectPage(String page) {
        if (page == null || page.equals(selectedPage)) return;
        selectedPage = page;
        pageTitle = titleFor(page);
        pageBody = "Loading world records…";
        clearVisualMarkers();
        loading = true;
        scrollOffset = 0;
        cachedWidth = -1;
        requestCurrentPage();
    }

    private void requestCurrentPage() {
        loading = true;
        JournalNetwork.requestPage(selectedPage);
    }

    private static String titleFor(String page) {
        return switch (page) {
            case "campaign" -> "Campaign Journal";
            case "quests" -> "Quest Journal";
            case "bonds" -> "Relationship Web";
            case "atlas" -> "Known-World Atlas";
            case "discoveries" -> "Discoveries & Field Notes";
            case "civilizations" -> "Civilizations & Factions";
            case "families" -> "Households & Generations";
            case "abilities" -> "Ancient Abilities";
            case "equipment" -> "Equipment & Inventory";
            case "diplomacy" -> "Diplomacy & Standing";
            case "research" -> "Research";
            case "supply" -> "Civilization Supply Ledger";
            case "market" -> "Regional Market";
            case "history" -> "World History";
            case "legacy" -> "Your Legacy";
            case "travel" -> "Household Travel";
            case "conversations" -> "Builder Conversations";
            case "side_stories" -> "Optional Stories";
            case "milestones" -> "Journey Milestones";
            default -> "Adventure Overview";
        };
    }

    /** Called by the clientbound handler only after the server has built a whitelisted page. */
    public static void receive(String page, String title, String body) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof BuilderJournalScreen screen && screen.selectedPage.equals(page)) {
            screen.pageTitle = title == null || title.isBlank() ? titleFor(page) : title;
            screen.setPageBody(body == null ? "No records returned." : body);
            screen.loading = false;
            screen.scrollOffset = 0;
            screen.cachedWidth = -1;
        }
    }

    private void clearVisualMarkers() {
        atlasMarkers.clear();
        bondMarkers.clear();
        atlasOriginX = 0;
        atlasOriginZ = 0;
        selectedAtlasMarker = null;
        selectedBondMarker = null;
    }

    private void setPageBody(String rawBody) {
        clearVisualMarkers();
        List<String> visibleLines = new ArrayList<>();
        List<DecisionChoice> choices = new ArrayList<>();
        for (String line : rawBody.split("\n")) {
            if (line.startsWith("@@ATLAS_ORIGIN|") && line.endsWith("@@")) {
                String[] parts = line.substring(15, line.length() - 2).split("\\|", 2);
                if (parts.length == 2) {
                    try { atlasOriginX = Integer.parseInt(parts[0]); atlasOriginZ = Integer.parseInt(parts[1]); }
                    catch (NumberFormatException ignored) { atlasOriginX = 0; atlasOriginZ = 0; }
                }
            } else if (line.startsWith("@@ATLAS|") && line.endsWith("@@")) {
                String[] parts = line.substring(8, line.length() - 2).split("\\|", 4);
                if (parts.length == 4 && atlasMarkers.size() < 36) {
                    try { atlasMarkers.add(new AtlasMarker(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]),
                            parts[2], parts[3])); } catch (NumberFormatException ignored) { }
                }
            } else if (line.startsWith("@@BOND|") && line.endsWith("@@")) {
                String[] parts = line.substring(7, line.length() - 2).split("\\|", 4);
                if (parts.length == 4 && bondMarkers.size() < 12) {
                    try { bondMarkers.add(new BondMarker(clamp(Integer.parseInt(parts[0]), -100, 100),
                            clamp(Integer.parseInt(parts[1]), 0, 100), parts[2], parts[3])); }
                    catch (NumberFormatException ignored) { }
                }
            } else if (line.startsWith("@@DECISION|") && line.endsWith("@@")) {
                String[] parts = line.substring(11, line.length() - 2).split("\\|", 4);
                if (parts.length == 4 && choices.size() < 6) {
                    choices.add(new DecisionChoice(parts[0], parts[1], parts[2], parts[3]));
                }
            } else {
                visibleLines.add(line);
            }
        }
        pageBody = String.join("\n", visibleLines);
        clearDecisionButtons();
        decisionRows = 0;
        if (choices.isEmpty()) return;
        int panelWidth = panelWidth();
        int left = (this.width - panelWidth) / 2 + 10;
        int gap = 4;
        int columns = panelWidth < 450 ? 2 : Math.min(3, choices.size());
        decisionRows = (choices.size() + columns - 1) / columns;
        int buttonWidth = Math.max(70, (panelWidth - 20 - gap * (columns - 1)) / columns);
        int baseY = this.height - 51;
        for (int index = 0; index < choices.size(); index++) {
            DecisionChoice choice = choices.get(index);
            int column = index % columns;
            int row = index / columns;
            int x = left + column * (buttonWidth + gap);
            int buttonY = baseY - row * 23;
            Button button = Button.builder(Component.literal(choice.label()), pressed -> {
                loading = true;
                pageBody = "Recording your decision…";
                clearDecisionButtons();
                cachedWidth = -1;
                JournalNetwork.submitDecision(choice.kind(), choice.id(), choice.option(), selectedPage);
            }).bounds(x, buttonY, buttonWidth, 20).build();
            dynamicButtons.add(button);
            decisionButtons.add(button);
            addRenderableWidget(button);
        }
    }

    private void clearDecisionButtons() {
        for (Button button : List.copyOf(decisionButtons)) {
            removeWidget(button);
            dynamicButtons.remove(button);
        }
        decisionButtons.clear();
    }

    private record DecisionChoice(String kind, String id, String option, String label) { }
    private record AtlasMarker(int x, int z, String kind, String label) { }
    private record BondMarker(int affinity, int trust, String type, String label) { }
    private record Page(String label, String id) { }

    private List<FormattedCharSequence> linesForWidth(int width) {
        int effectiveWidth = (int) (width / (largeText ? 1.15F : 1.0F));
        if (cachedWidth == effectiveWidth) return cachedLines;
        List<FormattedCharSequence> result = new ArrayList<>();
        for (String paragraph : pageBody.split("\\n", -1)) {
            if (paragraph.isBlank()) result.add(Component.literal(" ").getVisualOrderText());
            else result.addAll(font.split(Component.literal(paragraph), Math.max(36, effectiveWidth)));
        }
        cachedLines = List.copyOf(result);
        cachedWidth = effectiveWidth;
        return cachedLines;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        int panelWidth = panelWidth();
        int panelHeight = this.height - 16;
        int left = (this.width - panelWidth) / 2;
        int top = 8;
        int panel = highContrast ? 0xFF05070A : 0xE9161B27;
        int accent = highContrast ? 0xFFFFD76A : 0xFFB99A58;
        int mainText = highContrast ? 0xFFFFFFFF : 0xFFE2E5EA;
        graphics.fill(left, top, left + panelWidth, top + panelHeight, panel);
        graphics.fill(left, top, left + panelWidth, top + 2, accent);
        graphics.drawCenteredString(font, Component.literal("ANCIENT BUILDERS"), this.width / 2,
                top + 9, highContrast ? 0xFFFFFFFF : 0xFFE9D9B5);
        graphics.drawCenteredString(font, Component.literal("JOURNAL · " + pageTitle.toUpperCase(Locale.ROOT)),
                this.width / 2, top + 25, highContrast ? 0xFFFFFFFF : 0xFFB8C3D1);
        if (compactNavigation) {
            graphics.drawCenteredString(font, Component.literal(PAGES[pageIndex(selectedPage)].label()
                    + "  ·  " + (pageIndex(selectedPage) + 1) + "/" + PAGES.length),
                    this.width / 2, top + 43, mainText);
            graphics.drawCenteredString(font, Component.literal("Use ‹ and › to change sections"),
                    this.width / 2, top + 59, highContrast ? 0xFFFFFFFF : 0xFF8F9BAC);
        }

        int contentLeft = left + 14;
        int contentWidth = panelWidth - 28;
        int footerY = this.height - 34;
        int graphHeight = selectedPage.equals("atlas") || selectedPage.equals("bonds") ? 98 : 0;
        int textTop = contentTop + graphHeight + 8;
        int contentBottom = footerY - 7 - (hasDecisionButtons() ? decisionRows * 23 + 1 : 0);
        graphics.fill(contentLeft - 4, contentTop - 5, contentLeft + contentWidth + 4,
                contentBottom + 4, highContrast ? 0xFF111820 : 0xAA0A0E15);
        if (selectedPage.equals("atlas")) renderAtlas(graphics, contentLeft + 4, contentTop, contentWidth - 8, graphHeight);
        if (selectedPage.equals("bonds")) renderBondGraph(graphics, contentLeft + 4, contentTop, contentWidth - 8, graphHeight);

        List<FormattedCharSequence> lines = linesForWidth(contentWidth - 18);
        float scale = largeText ? 1.15F : 1.0F;
        int rowHeight = largeText ? 13 : 11;
        int visibleRows = Math.max(1, (contentBottom - textTop - 6) / rowHeight);
        int maxScroll = Math.max(0, lines.size() - visibleRows);
        scrollOffset = clamp(scrollOffset, 0, maxScroll);
        graphics.enableScissor(contentLeft, textTop, contentLeft + contentWidth, contentBottom);
        int y = textTop + 2;
        for (int index = scrollOffset; index < Math.min(lines.size(), scrollOffset + visibleRows); index++) {
            graphics.pose().pushPose();
            graphics.pose().scale(scale, scale, 1.0F);
            graphics.drawString(font, lines.get(index), (contentLeft + 6) / scale, y / scale, mainText, false);
            graphics.pose().popPose();
            y += rowHeight;
        }
        graphics.disableScissor();
        if (loading) graphics.drawString(font, Component.literal("Synchronising with the server…"),
                contentLeft + 6, contentBottom - 12, accent, false);
        else if (maxScroll > 0) {
            int trackX = left + panelWidth - 11;
            int trackTop = textTop + 1;
            int trackHeight = Math.max(12, contentBottom - textTop - 2);
            graphics.fill(trackX, trackTop, trackX + 3, trackTop + trackHeight,
                    highContrast ? 0xFF657080 : 0xFF333D4B);
            int thumbHeight = Math.max(12, trackHeight * visibleRows / Math.max(visibleRows, lines.size()));
            int thumbY = trackTop + (trackHeight - thumbHeight) * scrollOffset / Math.max(1, maxScroll);
            graphics.fill(trackX, thumbY, trackX + 3, thumbY + thumbHeight, accent);
            graphics.drawString(font, Component.literal((scrollOffset + 1) + "–"
                    + Math.min(lines.size(), scrollOffset + visibleRows) + "/" + lines.size()),
                    left + 14, footerY - 16, highContrast ? 0xFFFFFFFF : 0xFF8995A5, false);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private boolean hasDecisionButtons() { return !decisionButtons.isEmpty(); }

    private void renderAtlas(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, highContrast ? 0xFF111D27 : 0xAA101923);
        for (int i = 1; i < 4; i++) {
            int gx = x + width * i / 4;
            int gz = y + height * i / 4;
            graphics.fill(gx, y + 4, gx + 1, y + height - 4, 0x334E657D);
            graphics.fill(x + 4, gz, x + width - 4, gz + 1, 0x334E657D);
        }
        int centerX = x + width / 2;
        int centerY = y + height / 2;
        graphics.fill(centerX - 1, y + 5, centerX + 1, y + height - 5, 0x667F8FA3);
        graphics.fill(x + 5, centerY - 1, x + width - 5, centerY + 1, 0x667F8FA3);
        graphics.fill(centerX - 3, centerY - 3, centerX + 4, centerY + 4, 0xFFFFFFFF);
        graphics.drawString(font, Component.literal("YOU"), centerX + 6, centerY - 4, 0xFFFFFFFF, false);
        for (AtlasMarker marker : atlasMarkers) {
            int px = centerX + clamp((marker.x() - atlasOriginX) * (width / 2 - 9) / 1_024, -width / 2 + 9, width / 2 - 9);
            int pz = centerY + clamp((marker.z() - atlasOriginZ) * (height / 2 - 9) / 1_024, -height / 2 + 9, height / 2 - 9);
            int color = marker.kind().equals("settlement") ? 0xFFFFD36B : 0xFF7FC8FF;
            graphics.fill(px - 2, pz - 2, px + 3, pz + 3, color);
            if (marker.label().length() < 18) graphics.drawString(font, Component.literal(marker.label()),
                    clamp(px + 4, x + 3, x + width - 72), clamp(pz - 4, y + 3, y + height - 10), color, false);
        }
        String mapStatus = selectedAtlasMarker == null
                ? "■ Settlements   ■ Discoveries · Click a point for details"
                : "Selected: " + selectedAtlasMarker.label() + " (" + selectedAtlasMarker.x() + ", " + selectedAtlasMarker.z() + ")";
        graphics.drawString(font, Component.literal(mapStatus),
                x + 5, y + height - 10, highContrast ? 0xFFFFFFFF : 0xFFB9C5D4, false);
    }

    private void renderBondGraph(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, highContrast ? 0xFF111D27 : 0xAA101923);
        int cx = x + width / 2;
        int cy = y + height / 2 - 1;
        int radiusX = Math.max(32, width / 2 - 36);
        int radiusY = Math.max(18, height / 2 - 17);
        int count = Math.min(10, bondMarkers.size());
        for (int i = 0; i < count; i++) {
            BondMarker bond = bondMarkers.get(i);
            double angle = -Math.PI / 2.0 + (Math.PI * 2.0 * i / Math.max(1, count));
            int nx = cx + (int) (Math.cos(angle) * radiusX);
            int ny = cy + (int) (Math.sin(angle) * radiusY);
            drawLine(graphics, cx, cy, nx, ny, bond.affinity() >= 50 ? 0xAA6DB58C : 0xAAAB826A);
            int nodeColor = bond.affinity() >= 50 ? 0xFF75C69B : 0xFFD3A06F;
            graphics.fill(nx - 3, ny - 3, nx + 4, ny + 4, nodeColor);
            String label = bond.label().length() > 11 ? bond.label().substring(0, 11) : bond.label();
            int labelX = clamp(nx - 20, x + 2, x + width - 60);
            int labelY = clamp(ny + 5, y + 2, y + height - 18);
            graphics.drawString(font, Component.literal(label), labelX, labelY, 0xFFE8ECF2, false);
            graphics.drawString(font, Component.literal("A" + bond.affinity() + " T" + bond.trust()),
                    labelX, labelY + 9, highContrast ? 0xFFFFFFFF : 0xFF9CAABD, false);
        }
        graphics.fill(cx - 5, cy - 5, cx + 6, cy + 6, 0xFFE9D9B5);
        graphics.drawCenteredString(font, Component.literal("YOU"), cx, cy - 17, 0xFFE9D9B5);
        if (count == 0) graphics.drawCenteredString(font, Component.literal("Connections appear as you meet Builders"),
                cx, cy + 12, 0xFFB9C5D4);
        else if (selectedBondMarker != null) graphics.drawCenteredString(font,
                Component.literal(selectedBondMarker.label() + " · affinity " + selectedBondMarker.affinity()
                        + " · trust " + selectedBondMarker.trust()), cx, y + height - 10,
                highContrast ? 0xFFFFFFFF : 0xFFB9C5D4);
    }

    private static void drawLine(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int i = 0; i <= steps; i++) {
            float t = steps == 0 ? 0.0F : i / (float) steps;
            int x = Math.round(x1 + (x2 - x1) * t);
            int y = Math.round(y1 + (y2 - y1) * t);
            graphics.fill(x, y, x + 1, y + 1, color);
        }
    }

    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && (selectedPage.equals("atlas") || selectedPage.equals("bonds"))) {
            int panelWidth = panelWidth();
            int left = (this.width - panelWidth) / 2;
            int contentLeft = left + 14;
            int contentWidth = panelWidth - 28;
            int mapX = contentLeft + 4;
            int mapY = contentTop;
            int mapWidth = contentWidth - 8;
            int mapHeight = 98;
            if (mouseX >= mapX && mouseX < mapX + mapWidth
                    && mouseY >= mapY && mouseY < mapY + mapHeight) {
                if (selectedPage.equals("atlas")) {
                    int cx = mapX + mapWidth / 2;
                    int cy = mapY + mapHeight / 2;
                    selectedAtlasMarker = atlasMarkers.stream().filter(marker -> {
                        int px = cx + clamp((marker.x() - atlasOriginX) * (mapWidth / 2 - 9) / 1_024,
                                -mapWidth / 2 + 9, mapWidth / 2 - 9);
                        int pz = cy + clamp((marker.z() - atlasOriginZ) * (mapHeight / 2 - 9) / 1_024,
                                -mapHeight / 2 + 9, mapHeight / 2 - 9);
                        return Math.abs(mouseX - px) <= 7 && Math.abs(mouseY - pz) <= 7;
                    }).min(java.util.Comparator.comparingDouble(marker -> {
                        int px = cx + clamp((marker.x() - atlasOriginX) * (mapWidth / 2 - 9) / 1_024,
                                -mapWidth / 2 + 9, mapWidth / 2 - 9);
                        int pz = cy + clamp((marker.z() - atlasOriginZ) * (mapHeight / 2 - 9) / 1_024,
                                -mapHeight / 2 + 9, mapHeight / 2 - 9);
                        return Math.pow(mouseX - px, 2) + Math.pow(mouseY - pz, 2);
                    })).orElse(null);
                    if (selectedAtlasMarker != null) return true;
                } else {
                    int cx = mapX + mapWidth / 2;
                    int cy = mapY + mapHeight / 2 - 1;
                    int radiusX = Math.max(32, mapWidth / 2 - 36);
                    int radiusY = Math.max(18, mapHeight / 2 - 17);
                    int count = Math.min(10, bondMarkers.size());
                    for (int i = 0; i < count; i++) {
                        double angle = -Math.PI / 2.0 + (Math.PI * 2.0 * i / Math.max(1, count));
                        int nx = cx + (int) (Math.cos(angle) * radiusX);
                        int ny = cy + (int) (Math.sin(angle) * radiusY);
                        if (Math.abs(mouseX - nx) <= 8 && Math.abs(mouseY - ny) <= 8) {
                            selectedBondMarker = bondMarkers.get(i);
                            return true;
                        }
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int panelWidth = panelWidth();
        int left = (this.width - panelWidth) / 2;
        if (mouseX >= left && mouseX <= left + panelWidth && mouseY >= contentTop
                && mouseY < this.height - 38) {
            scrollOffset = Math.max(0, scrollOffset - (int) Math.signum(delta) * 3);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (compactNavigation && keyCode == 263) { selectRelative(-1); return true; }
        if (compactNavigation && keyCode == 262) { selectRelative(1); return true; }
        if (keyCode == 266) { selectRelative(-1); return true; }
        if (keyCode == 267) { selectRelative(1); return true; }
        if (keyCode == 268) { scrollOffset = 0; return true; }
        if (keyCode == 269) { scrollOffset = Integer.MAX_VALUE / 2; return true; }
        if (keyCode == 294) { requestCurrentPage(); return true; } // F5
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override public boolean isPauseScreen() { return false; }
}
