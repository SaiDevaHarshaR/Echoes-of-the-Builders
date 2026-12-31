package com.ancientbuilders.client;

import com.ancientbuilders.AncientBuilders;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class BuilderClientTickEvents {
    private BuilderClientTickEvents() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (BuilderDialogueKeybinds.OPEN_DIALOGUE.consumeClick()) {
            if (minecraft.player != null && minecraft.level != null && minecraft.screen == null) {
                minecraft.setScreen(new BuilderDialogueScreen());
            }
        }
        while (BuilderDialogueKeybinds.OPEN_JOURNAL.consumeClick()) {
            if (minecraft.player != null && minecraft.level != null && minecraft.screen == null) {
                minecraft.setScreen(new BuilderJournalScreen());
            }
        }
    }
}
