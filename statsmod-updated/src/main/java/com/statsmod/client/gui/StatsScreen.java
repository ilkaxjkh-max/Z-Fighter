package com.statsmod.client.gui;

import com.statsmod.client.ClientStatsCache;
import com.statsmod.data.*;
import com.statsmod.network.NetPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class StatsScreen extends Screen {

    // Blue-purple neon adventure palette
    private static final int BG_TOP = 0xF2160026;         // deep violet-black
    private static final int BG_BOTTOM = 0xF20A1830;       // deep blue-black
    private static final int BORDER_OUTER = 0xFF7A2CFF;    // violet glow
    private static final int BORDER_INNER = 0xFF3CC7FF;    // cyan-blue glow
    private static final int BAR_BG = 0xFF15142A;
    private static final int HP_COLOR = 0xFF39FF14;
    private static final int ENERGY_COLOR = 0xFF3CC7FF;
    private static final int EXP_COLOR = 0xFFFFE23C;
    private static final int TEXT_MAIN = 0xFFF2E9FF;
    private static final int TEXT_SUB = 0xFFB79CFF;

    // Per-stat colors, so each stat reads at a glance.
    private static final int STR_COLOR = 0xFFFF5555; // red
    private static final int VIT_COLOR = 0xFF55FF55; // green
    private static final int AGI_COLOR = 0xFFFFFF55; // yellow
    private static final int INT_COLOR = 0xFFBB66FF; // purple
    private static final int ENE_COLOR = 0xFF55AAFF; // blue
    private static final int EQUIP_COLOR = 0xFF55FF55; // green - the "Trait/Perk/Race" equip labels

    // The "+" buttons sit right up against the stat text, leaving the rest of the row free
    // for the trait/perk/race panel on the right.
    private static final int BTN_OFFSET_X = 92;
    private static final int BTN_SIZE = 16;

    private int panelX, panelY, panelW = 330, panelH = 220;

    public StatsScreen() {
        super(Text.literal("RPG Stats"));
    }

    @Override
    protected void init() {
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;

        int btnY = panelY + 110;
        addStatButton("STR", panelX + 20, btnY);
        addStatButton("VIT", panelX + 20, btnY + 20);
        addStatButton("AGI", panelX + 20, btnY + 40);
        addStatButton("INT", panelX + 20, btnY + 60);
        addStatButton("ENE", panelX + 20, btnY + 80);
    }

    private void addStatButton(String stat, int x, int y) {
        this.addDrawableChild(NeonButton.of(x + BTN_OFFSET_X, y, BTN_SIZE, BTN_SIZE, Text.literal("+"), b ->
                ClientPlayNetworking.send(new NetPayloads.SpendPointPayload(stat))));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Plain dark dim instead of vanilla's blurred background - keeps the panel crisp, not blurry.
        ctx.fill(0, 0, this.width, this.height, 0xB0000000);

        PlayerStats s = ClientStatsCache.get();

        // Panel + double neon border (violet outer, cyan inner)
        ctx.fillGradient(panelX, panelY, panelX + panelW, panelY + panelH, BG_TOP, BG_BOTTOM);
        drawNeonBorder(ctx, panelX, panelY, panelW, panelH);

        ctx.drawCenteredTextWithShadow(this.textRenderer, "\u2726 RPG STATS \u2726", panelX + panelW / 2, panelY + 8, BORDER_INNER);

        String playerName = this.client != null && this.client.player != null ? this.client.player.getName().getString() : "Adventurer";
        ctx.drawTextWithShadow(this.textRenderer, "Name: " + playerName, panelX + 12, panelY + 22, TEXT_MAIN);
        ctx.drawTextWithShadow(this.textRenderer, "Level: " + s.level, panelX + 12, panelY + 32, TEXT_MAIN);
        ctx.drawTextWithShadow(this.textRenderer, "Pts: " + s.freePoints, panelX + 250, panelY + 32, EXP_COLOR);

        int curHp = this.client != null && this.client.player != null ? (int) Math.ceil(this.client.player.getHealth()) : 20;
        int maxHp = this.client != null && this.client.player != null ? (int) this.client.player.getMaxHealth() : 20;
        drawBar(ctx, panelX + 12, panelY + 44, panelW - 24, "Health", curHp, maxHp, HP_COLOR);
        drawBar(ctx, panelX + 12, panelY + 58, panelW - 24, "Energy", s.energyCurrent, s.energyMax, ENERGY_COLOR);
        drawBar(ctx, panelX + 12, panelY + 72, panelW - 24, "Exp", s.exp, s.expNeeded, EXP_COLOR);

        int btnY = panelY + 110;
        drawStatRow(ctx, panelX + 20, btnY, "STR", s.str, s.bonusFor(StatType.STR), STR_COLOR);
        drawStatRow(ctx, panelX + 20, btnY + 20, "VIT", s.vit, s.bonusFor(StatType.VIT), VIT_COLOR);
        drawStatRow(ctx, panelX + 20, btnY + 40, "AGI", s.agi, s.bonusFor(StatType.AGI), AGI_COLOR);
        drawStatRow(ctx, panelX + 20, btnY + 60, "INT", s.intel, s.bonusFor(StatType.INT), INT_COLOR);
        drawStatRow(ctx, panelX + 20, btnY + 80, "ENE", s.ene, s.bonusFor(StatType.ENE), ENE_COLOR);

        int rightX = panelX + BTN_OFFSET_X + BTN_SIZE + 30;
        drawRarityLine(ctx, rightX, btnY, "Trait", findTrait(s.traitId));
        drawRarityLine(ctx, rightX, btnY + 12, "Perk", findPerk(s.perkId));
        drawRarityLine(ctx, rightX, btnY + 24, "Race", findRace(s.raceId));
        ctx.drawTextWithShadow(this.textRenderer, "Title: Coming soon", rightX, btnY + 36, TEXT_SUB);

        String monstersText = "Monsters Defeated: " + s.monstersDefeated;
        int monstersWidth = this.textRenderer.getWidth(monstersText);
        ctx.drawTextWithShadow(this.textRenderer, monstersText, panelX + panelW - 12 - monstersWidth, panelY + panelH - 16, TEXT_SUB);

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawBar(DrawContext ctx, int x, int y, int w, String label, int cur, int max, int color) {
        int h = 10;
        ctx.fill(x, y, x + w, y + h, BAR_BG);
        int filled = max <= 0 ? 0 : (int) (w * Math.min(1f, (float) cur / max));
        ctx.fill(x, y, x + filled, y + h, color);
        drawNeonBorder(ctx, x, y, w, h);
        ctx.drawTextWithShadow(this.textRenderer, label + ": " + cur + "/" + max, x + 4, y + 1, TEXT_MAIN);
    }

    /** Draws e.g. "STR: 12 (+2)" - the base points you've spent, plus any trait/perk/race bonus, in the stat's color. */
    private void drawStatRow(DrawContext ctx, int x, int y, String label, int base, int bonus, int color) {
        String text = bonus > 0 ? label + ": " + (base + bonus) + " (+" + bonus + ")" : label + ": " + base;
        ctx.drawTextWithShadow(this.textRenderer, text, x, y + 4, color);
    }

    private void drawRarityLine(DrawContext ctx, int x, int y, String prefix, Object item) {
        String label;
        int color;
        if (item instanceof Trait t) { label = t.label(); color = t.rarity.color; }
        else if (item instanceof Perk p) { label = p.label(); color = p.rarity.color; }
        else if (item instanceof Race r) { label = r.label(); color = r.rarity.color; }
        else { label = "None"; color = TEXT_SUB; }
        // The "Trait:"/"Perk:"/"Race:" prefix is green (it's an equipped item); the value keeps its rarity color.
        String prefixText = prefix + ": ";
        ctx.drawTextWithShadow(this.textRenderer, prefixText, x, y, EQUIP_COLOR);
        int prefixWidth = this.textRenderer.getWidth(prefixText);
        ctx.drawTextWithShadow(this.textRenderer, label, x + prefixWidth, y, color | 0xFF000000);
    }

    private void drawNeonBorder(DrawContext ctx, int x, int y, int w, int h) {
        // outer violet glow
        ctx.fill(x - 1, y - 1, x + w + 1, y, BORDER_OUTER);
        ctx.fill(x - 1, y + h, x + w + 1, y + h + 1, BORDER_OUTER);
        ctx.fill(x - 1, y - 1, x, y + h + 1, BORDER_OUTER);
        ctx.fill(x + w, y - 1, x + w + 1, y + h + 1, BORDER_OUTER);
        // inner cyan line
        ctx.fill(x, y, x + w, y + 1, BORDER_INNER);
        ctx.fill(x, y + h - 1, x + w, y + h, BORDER_INNER);
        ctx.fill(x, y, x + 1, y + h, BORDER_INNER);
        ctx.fill(x + w - 1, y, x + w, y + h, BORDER_INNER);
    }

    private Trait findTrait(String id) { return GameData.traitById(id); }
    private Perk findPerk(String id) { return GameData.perkById(id); }
    private Race findRace(String id) { return GameData.raceById(id); }

    @Override
    public boolean shouldPause() { return false; }
}
