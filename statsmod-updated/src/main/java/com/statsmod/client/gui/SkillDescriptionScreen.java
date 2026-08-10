package com.statsmod.client.gui;

import com.statsmod.data.Skill;
import com.statsmod.network.NetPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class SkillDescriptionScreen extends Screen {

    private static final int BG_TOP = 0xF2160026;
    private static final int BG_BOTTOM = 0xF20A1830;
    private static final int BORDER_OUTER = 0xFF7A2CFF;
    private static final int BORDER_INNER = 0xFF3CC7FF;
    private static final int TEXT_MAIN = 0xFFF2E9FF;

    private final Skill skill;
    private final Screen parent;
    private boolean showingEquipMenu = false;

    public SkillDescriptionScreen(Skill skill, Screen parent) {
        super(Text.literal(skill.name));
        this.skill = skill;
        this.parent = parent;
    }

    @Override
    protected void init() {
        int panelW = 260, panelH = 160;
        int x = (this.width - panelW) / 2;
        int y = (this.height - panelH) / 2;

        NeonButton equipBtn = NeonButton.of(x + 20, y + panelH - 26, 80, 20, Text.literal("Equip"), b -> {
            showingEquipMenu = !showingEquipMenu;
            rebuildEquipButtons(x, y, panelW);
        });
        equipBtn.setTextColor(0xFF55FF55); // green, so "Equip" reads clearly against the purple/blue panel
        this.addDrawableChild(equipBtn);

        this.addDrawableChild(NeonButton.of(x + panelW - 100, y + panelH - 26, 80, 20, Text.literal("Close"), b -> {
            if (this.client != null) this.client.setScreen(parent);
        }));
    }

    private void rebuildEquipButtons(int x, int y, int panelW) {
        if (!showingEquipMenu) return;
        int panelH = 160;
        for (int i = 0; i < 5; i++) {
            final int slot = i;
            int bx = x + 20 + i * 44;
            int by = y + panelH - 52; // one row above the Equip/Close buttons
            this.addDrawableChild(NeonButton.of(bx, by, 40, 20, Text.literal("Slot " + (slot + 1)), b -> {
                ClientPlayNetworking.send(new NetPayloads.EquipSkillPayload(slot, skill.id));
                if (this.client != null) this.client.setScreen(parent);
            }));
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xB0000000);
        int panelW = 260, panelH = 160;
        int x = (this.width - panelW) / 2;
        int y = (this.height - panelH) / 2;

        ctx.fillGradient(x, y, x + panelW, y + panelH, BG_TOP, BG_BOTTOM);
        drawBorder(ctx, x, y, panelW, panelH);

        // Skill icon, top-right corner of the panel.
        int iconSize = 32;
        int iconX = x + panelW - iconSize - 10;
        int iconY = y + 8;
        drawIconBorder(ctx, iconX, iconY, iconSize, iconSize, skill.rarity.color | 0xFF000000);
        ctx.drawTexture(skill.icon(), iconX, iconY, 0, 0, iconSize, iconSize, iconSize, iconSize);

        ctx.drawTextWithShadow(this.textRenderer, skill.name, x + 12, y + 8, skill.rarity.color | 0xFF000000);
        ctx.drawTextWithShadow(this.textRenderer, "Rarity: " + skill.rarity.displayName, x + 12, y + 22, skill.rarity.color | 0xFF000000);
        ctx.drawTextWithShadow(this.textRenderer, "Energy Cost: " + skill.energyCost, x + 12, y + 34, TEXT_MAIN);
        ctx.drawTextWithShadow(this.textRenderer, "Cooldown: " + skill.cooldownSeconds + "s", x + 12, y + 46, TEXT_MAIN);

        int wrapWidth = panelW - 24;
        ctx.drawWrappedTextWithShadow(this.textRenderer, Text.literal("Description: " + skill.description), x + 12, y + 60, wrapWidth, TEXT_MAIN);
        ctx.drawWrappedTextWithShadow(this.textRenderer, Text.literal("How to get: " + skill.howToGet), x + 12, y + 90, wrapWidth, 0xFFB199FF);

        super.render(ctx, mouseX, mouseY, delta);
    }

    /** Thin rarity-colored frame drawn just outside the icon, so its rarity reads at a glance. */
    private void drawIconBorder(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x - 1, y - 1, x + w + 1, y, color);
        ctx.fill(x - 1, y + h, x + w + 1, y + h + 1, color);
        ctx.fill(x - 1, y - 1, x, y + h + 1, color);
        ctx.fill(x + w, y - 1, x + w + 1, y + h + 1, color);
    }

    private void drawBorder(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x - 1, y - 1, x + w + 1, y, BORDER_OUTER);
        ctx.fill(x - 1, y + h, x + w + 1, y + h + 1, BORDER_OUTER);
        ctx.fill(x - 1, y - 1, x, y + h + 1, BORDER_OUTER);
        ctx.fill(x + w, y - 1, x + w + 1, y + h + 1, BORDER_OUTER);
        ctx.fill(x, y, x + w, y + 1, BORDER_INNER);
        ctx.fill(x, y + h - 1, x + w, y + h, BORDER_INNER);
        ctx.fill(x, y, x + 1, y + h, BORDER_INNER);
        ctx.fill(x + w - 1, y, x + w, y + h, BORDER_INNER);
    }

    @Override
    public boolean shouldPause() { return false; }
}
