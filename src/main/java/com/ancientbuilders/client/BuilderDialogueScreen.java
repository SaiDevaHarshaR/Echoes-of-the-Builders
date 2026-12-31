package com.ancientbuilders.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** Persistent in-screen conversation panel. The server remains authoritative for Builder selection and AI. */
public final class BuilderDialogueScreen extends Screen {
    private static final int MAX_LINES = 48;
    private static BuilderDialogueScreen activeScreen;
    private final List<String> transcript = new ArrayList<>();
    private EditBox messageBox;
    private boolean awaitingReply;
    private int waitingTicks;
    private int scrollOffset;

    public BuilderDialogueScreen() {
        super(Component.literal("Ancient Builder Dialogue"));
    }

    @Override
    protected void init() {
        activeScreen = this;
        int panelWidth = Math.max(220, Math.min(520, this.width - 24));
        int left = (this.width - panelWidth) / 2;
        int top = Math.max(12, this.height / 2 - 132);
        int inputY = this.height - 52;
        messageBox = new EditBox(font, left + 12, inputY, panelWidth - 124, 20,
                Component.literal("Speak to a nearby Builder"));
        messageBox.setMaxLength(1_000);
        messageBox.setHint(Component.literal("Write your message…"));
        addRenderableWidget(messageBox);
        addRenderableWidget(Button.builder(Component.literal("Send"), button -> submit())
                .bounds(left + panelWidth - 104, inputY, 92, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), button -> onClose())
                .bounds(this.width / 2 - 42, this.height - 27, 84, 20).build());
        if (transcript.isEmpty()) {
            transcript.add("A nearby Ancient Builder can hear you within 16 blocks.");
            transcript.add("Your messages and their replies are remembered in this world.");
        }
        setInitialFocus(messageBox);
    }

    private void submit() {
        if (minecraft == null || minecraft.player == null || messageBox == null || awaitingReply) return;
        String message = messageBox.getValue().strip();
        if (message.isEmpty()) return;
        addLine("You: " + message);
        messageBox.setValue("");
        awaitingReply = true;
        waitingTicks = 0;
        addLine("Waiting for the Builder…");
        // The server validates range, Builder state, rate limits and provider access.
        minecraft.player.connection.sendCommand("ancientbuilders talk " + message);
    }

    public static void receiveReply(String builder, String reply) {
        if (activeScreen == null || net.minecraft.client.Minecraft.getInstance().screen != activeScreen) return;
        activeScreen.awaitingReply = false;
        activeScreen.waitingTicks = 0;
        activeScreen.removeWaitingLine();
        activeScreen.addLine((builder == null || builder.isBlank() ? "Builder" : builder) + ": "
                + (reply == null || reply.isBlank() ? "I cannot find the words just now." : reply));
    }

    private void removeWaitingLine() {
        if (!transcript.isEmpty() && transcript.get(transcript.size() - 1).startsWith("Waiting for the Builder")) {
            transcript.remove(transcript.size() - 1);
        }
    }

    private void addLine(String line) {
        transcript.add(line == null ? "" : line);
        while (transcript.size() > MAX_LINES) transcript.remove(0);
        scrollOffset = Integer.MAX_VALUE;
    }

    @Override
    public void tick() {
        super.tick();
        if (awaitingReply && ++waitingTicks > 800) {
            awaitingReply = false;
            waitingTicks = 0;
            removeWaitingLine();
            addLine("No reply arrived. The Builder may be unavailable or the configured provider may have timed out; you can try again.");
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == 257 || keyCode == 335) && messageBox != null && messageBox.isFocused()) {
            submit();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        int panelWidth = Math.max(220, Math.min(520, this.width - 24));
        int left = (this.width - panelWidth) / 2;
        int panelTop = Math.max(12, this.height / 2 - 132);
        int panelBottom = this.height - 32;
        graphics.fill(left, panelTop, left + panelWidth, panelBottom, 0xE9161B27);
        graphics.fill(left, panelTop, left + panelWidth, panelTop + 2, 0xFFB99A58);
        graphics.drawCenteredString(font, Component.literal("ANCIENT BUILDER DIALOGUE"),
                this.width / 2, panelTop + 10, 0xFFE6D7B4);
        graphics.drawCenteredString(font, Component.literal("Nearby resident · persistent individual memory"),
                this.width / 2, panelTop + 25, 0xFF9EA9B8);

        int textLeft = left + 14;
        int textTop = panelTop + 48;
        int textWidth = panelWidth - 28;
        int textBottom = this.height - 62;
        List<FormattedCharSequence> visual = new ArrayList<>();
        for (String entry : transcript) {
            visual.addAll(font.split(Component.literal(entry), textWidth - 8));
            visual.add(Component.literal(" ").getVisualOrderText());
        }
        int visible = Math.max(1, (textBottom - textTop) / 11);
        int maxScroll = Math.max(0, visual.size() - visible);
        if (scrollOffset == Integer.MAX_VALUE) scrollOffset = maxScroll;
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
        graphics.fill(textLeft - 5, textTop - 4, textLeft + textWidth + 5, textBottom + 3, 0xAA0A0E15);
        graphics.enableScissor(textLeft, textTop, textLeft + textWidth, textBottom);
        int y = textTop + 2;
        for (int i = scrollOffset; i < Math.min(visual.size(), scrollOffset + visible); i++) {
            graphics.drawString(font, visual.get(i), textLeft + 4, y, 0xFFE2E5EA, false);
            y += 11;
        }
        graphics.disableScissor();
        if (awaitingReply) graphics.drawString(font, Component.literal("The Builder is considering your words…"),
                left + 14, this.height - 68, 0xFFD1B575, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scrollOffset = Math.max(0, scrollOffset - (int) Math.signum(delta) * 3);
        return true;
    }

    @Override
    public void onClose() {
        if (activeScreen == this) activeScreen = null;
        super.onClose();
    }

    @Override public boolean isPauseScreen() { return false; }
}
