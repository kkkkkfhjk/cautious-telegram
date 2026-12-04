package com.cursedspirit.client;

import com.cursedspirit.network.ModNetwork;
import com.cursedspirit.network.PanelDataPacket;
import com.cursedspirit.network.ReleaseRequestPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** 咒灵面板 GUI：列出全部生物 + 血量条 + 放出按钮 */
public class PanelScreen extends Screen {

    private final List<PanelDataPacket.Entry> entries;
    private static final int ROW_H = 30;

    public PanelScreen(List<PanelDataPacket.Entry> entries) {
        super(Component.translatable("screen.cursedspirit.panel"));
        this.entries = entries;
    }

    @Override
    protected void init() {
        int startY = 55;
        for (int i = 0; i < entries.size(); i++) {
            final int index = i;
            this.addRenderableWidget(Button.builder(Component.literal("放出"), b ->
                    ModNetwork.INSTANCE.sendToServer(new ReleaseRequestPacket(index)))
                    .bounds(this.width / 2 + 100, startY + i * ROW_H, 50, 20)
                    .build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 18, 0xFFFFFF);

        int startY = 55;
        if (entries.isEmpty()) {
            g.drawCenteredString(this.font, Component.literal("面板是空的 · 右键回收生物"),
                    this.width / 2, startY, 0x888888);
        }
        for (int i = 0; i < entries.size(); i++) {
            PanelDataPacket.Entry e = entries.get(i);
            int y = startY + i * ROW_H;

            g.drawString(this.font, e.name, this.width / 2 - 160, y + 5, 0xFFFFFF);

            // 血量条（背景 + 填充 + 数值）
            int barX = this.width / 2 - 60;
            g.fill(barX, y + 4, barX + 100, y + 15, 0xFF333333);
            float ratio = Math.max(0.0F, Math.min(1.0F, e.health / Math.max(1.0F, e.maxHealth)));
            int color = ratio > 0.5F ? 0xFF33CC55 : (ratio > 0.25F ? 0xFFDDAA22 : 0xFFDD3333);
            g.fill(barX, y + 4, barX + (int) (100 * ratio), y + 15, color);
            g.drawString(this.font, String.format("%.0f/%.0f", e.health, e.maxHealth),
                    barX + 3, y + 5, 0xFFFFFF);

            g.drawString(this.font, String.format("攻 %.1f  甲 %.1f", e.attack, e.armor),
                    this.width / 2 + 45, y + 5, 0xAAAAAA);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
