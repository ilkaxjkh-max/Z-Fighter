package com.statsmod.client;

import com.statsmod.data.PlayerStats;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;

/**
 * Always-on HUD overlay in the top-left corner showing the player's current/max energy,
 * so energy is visible during normal play without opening the Stats screen.
 */
public class EnergyHud {

    private static final int BG_COLOR = 0x90101020;
    private static final int BORDER_COLOR = 0xFF3CC7FF;
    private static final int TEXT_COLOR = 0xFF55AAFF;

    private static final int PAD = 4;
    private static final int MARGIN = 6;

    public static void register() {
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;

            PlayerStats s = ClientStatsCache.get();
            String text = "\u26A1 Energy: " + s.energyCurrent + "/" + s.energyMax;

            int textWidth = mc.textRenderer.getWidth(text);
            int boxW = textWidth + PAD * 2;
            int boxH = mc.textRenderer.fontHeight + PAD * 2;
            int x = MARGIN;
            int y = MARGIN;

            ctx.fill(x, y, x + boxW, y + boxH, BG_COLOR);
            ctx.fill(x, y, x + boxW, y + 1, BORDER_COLOR);
            ctx.fill(x, y + boxH - 1, x + boxW, y + boxH, BORDER_COLOR);
            ctx.fill(x, y, x + 1, y + boxH, BORDER_COLOR);
            ctx.fill(x + boxW - 1, y, x + boxW, y + boxH, BORDER_COLOR);

            ctx.drawTextWithShadow(mc.textRenderer, text, x + PAD, y + PAD, TEXT_COLOR);
        });
    }
}
