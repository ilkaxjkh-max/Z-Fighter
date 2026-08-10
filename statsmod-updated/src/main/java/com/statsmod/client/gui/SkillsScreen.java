package com.statsmod.client.gui;

import com.statsmod.client.ClientStatsCache;
import com.statsmod.data.GameData;
import com.statsmod.data.PlayerStats;
import com.statsmod.data.Skill;
import com.statsmod.network.NetPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.text.Text;

import java.util.List;

public class SkillsScreen extends Screen {

    private static final int BG_TOP = 0xF2160026;
    private static final int BG_BOTTOM = 0xF20A1830;
    private static final int BORDER_OUTER = 0xFF7A2CFF;
    private static final int BORDER_INNER = 0xFF3CC7FF;
    private static final int TEXT_MAIN = 0xFFF2E9FF;
    private static final int EQUIP_COLOR = 0xFF55FF55; // green - marks the equipped-skills section

    private static final int SLOT_SIZE = 36;
    private static final int SLOT_PAD = 6;
    private static final int COLS = 6;

    private int panelX, panelY, panelW = 300, panelH = 220;
    private int scrollOffset = 0;

    public SkillsScreen() {
        super(Text.literal("Skills"));
    }

    @Override
    protected void init() {
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
        buildSlotButtons();
    }

    /** Re-lays every slot out as a real clickable control - called on init and whenever the grid scrolls. */
    private void buildSlotButtons() {
        PlayerStats s = ClientStatsCache.get();
        List<String> owned = s.ownedSkills;

        int gridX = panelX + 12, gridY = panelY + 24;
        int rows = 3;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < COLS; col++) {
                int index = scrollOffset + row * COLS + col;
                int x = gridX + col * (SLOT_SIZE + SLOT_PAD);
                int y = gridY + row * (SLOT_SIZE + SLOT_PAD);

                Skill skill = index < owned.size() ? GameData.skillById(owned.get(index)) : null;
                NeonButton btn = NeonButton.of(x, y, SLOT_SIZE, SLOT_SIZE,
                        Text.literal(skill != null ? initials(skill.name) : ""),
                        b -> {
                            if (skill != null && this.client != null) {
                                this.client.setScreen(new SkillDescriptionScreen(skill, this));
                            }
                        });
                if (skill != null) {
                    btn.setAccent(skill.rarity.color | 0xFF000000);
                    btn.setIcon(skill.icon());
                    btn.setTooltip(Tooltip.of(Text.literal(
                            skill.name + " (" + skill.rarity.displayName + ") - click for details")));
                } else {
                    btn.active = false;
                }
                this.addDrawableChild(btn);
            }
        }

        int eqY = panelY + panelH - 60;
        for (int i = 0; i < 5; i++) {
            final int slot = i;
            int x = panelX + 12 + i * (SLOT_SIZE + SLOT_PAD);
            String equippedId = s.equippedSkills[i];
            Skill skill = equippedId != null ? GameData.skillById(equippedId) : null;

            NeonButton btn = NeonButton.of(x, eqY, SLOT_SIZE, SLOT_SIZE,
                    Text.literal(skill != null ? initials(skill.name) : ""),
                    b -> {
                        if (skill != null) {
                            ClientPlayNetworking.send(new NetPayloads.UseSkillPayload(slot));
                        }
                    });
            btn.setSlotNumber(slot + 1);
            if (skill != null) {
                btn.setAccent(skill.rarity.color | 0xFF000000);
                btn.setIcon(skill.icon());
                btn.setTooltip(Tooltip.of(Text.literal(
                        "Slot " + (slot + 1) + ": " + skill.name + " (" + skill.rarity.displayName + ") - click to use, "
                                + "or bind a key in Controls > RPG Stats & Skills for slot " + (slot + 1))));
            } else {
                btn.active = false;
                btn.setTooltip(Tooltip.of(Text.literal(
                        "Slot " + (slot + 1) + ": empty - equip a skill from the grid above")));
            }
            this.addDrawableChild(btn);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xB0000000);
        ctx.fillGradient(panelX, panelY, panelX + panelW, panelY + panelH, BG_TOP, BG_BOTTOM);
        drawBorder(ctx, panelX, panelY, panelW, panelH);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "\u2726 SKILLS \u2726", panelX + panelW / 2, panelY + 8, BORDER_INNER);

        int eqY = panelY + panelH - 60;
        ctx.drawTextWithShadow(this.textRenderer, "Equipped:", panelX + 12, eqY - 10, EQUIP_COLOR);
        ctx.drawTextWithShadow(this.textRenderer,
                "Slot numbers can be bound to keys in Controls. Click a grid slot to view/equip.",
                panelX + 12, eqY + SLOT_SIZE + 6, 0xFFB199FF);

        // Buttons (incl. their hover tooltips) are drawn by the base Screen render, using the children we built.
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int maxIndex = Math.max(0, ClientStatsCache.get().ownedSkills.size() - (COLS * 3));
        int next = Math.max(0, Math.min(maxIndex, scrollOffset - (int) (verticalAmount * COLS)));
        if (next != scrollOffset) {
            scrollOffset = next;
            this.clearChildren();
            buildSlotButtons();
        }
        return true;
    }

    private String initials(String name) {
        String[] parts = name.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) if (!p.isEmpty()) sb.append(p.charAt(0));
        return sb.toString();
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
