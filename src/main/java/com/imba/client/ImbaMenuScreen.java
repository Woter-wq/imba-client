package com.imba.client;

import com.imba.client.modules.KillAuraModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ImbaMenuScreen extends Screen {
    private int x, y;
    private final int width = 420;
    private final int height = 260;

    // Цвета в стиле WexSide
    private final int bgColor = 0xFF15151C;       // Главный фон
    private final int sidebarColor = 0xFF101015;  // Левая панель
    private final int cardColor = 0xFF1D1D26;     // Фон карточек
    private final int accentColor = 0xFF9333EA;   // Фиолетовый (Imba)
    private final int textColor = 0xFFFFFFFF;     // Белый
    private final int grayText = 0xFF77778A;      // Серый

    public ImbaMenuScreen() { 
        super(Text.literal("Imba Client")); 
    }

    @Override
    protected void init() {
        // Центрируем окно по экрану
        this.x = (this.width / 2) - 210;
        this.y = (this.height / 2) - 130;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);

        // 1. Отрисовка главного фона и левой панели
        ctx.fill(x, y, x + width, y + height, bgColor);
        ctx.fill(x, y, x + 85, y + height, sidebarColor);

        // 2. Логотип и профиль (как на скрине)
        ctx.drawTextWithShadow(this.textRenderer, "IMBA", x + 15, y + 15, accentColor);
        ctx.fill(x + 10, y + 45, x + 75, y + 80, cardColor);
        ctx.drawTextWithShadow(this.textRenderer, "Woter-wq", x + 15, y + 55, textColor);
        ctx.drawTextWithShadow(this.textRenderer, "User", x + 15, y + 67, grayText);

        // 3. Вкладки слева
        ctx.drawTextWithShadow(this.textRenderer, "Combat", x + 15, y + 100, accentColor);
        ctx.fill(x + 5, y + 100, x + 8, y + 110, accentColor);
        ctx.drawTextWithShadow(this.textRenderer, "Visuals", x + 15, y + 120, grayText);
        ctx.drawTextWithShadow(this.textRenderer, "Movement", x + 15, y + 140, grayText);
        ctx.drawTextWithShadow(this.textRenderer, "Misc", x + 15, y + 160, grayText);

        // 4. Верхняя панель (Заголовок и Поиск)
        ctx.drawTextWithShadow(this.textRenderer, "Combat", x + 95, y + 15, textColor);
        ctx.fill(x + 250, y + 10, x + 405, y + 28, cardColor);
        ctx.drawTextWithShadow(this.textRenderer, "Search...", x + 255, y + 14, grayText);

        // ================= МОДУЛИ =================

        // --- ЛЕВАЯ КОЛОНКА: KillAura и настройки ---
        int leftX = x + 95;
        int leftY = y + 35;
        
        KillAuraModule aura = (KillAuraModule) ModuleManager.MODULES.get(0);
        
        // Большая карточка для KillAura
        ctx.fill(leftX, leftY, leftX + 145, leftY + 85, cardColor);
        ctx.drawTextWithShadow(this.textRenderer, "KillAura", leftX + 10, leftY + 8, textColor);
        
        // Тумблер KillAura
        drawToggle(ctx, aura, leftX + 115, leftY + 6);

        // Настройка Rotation (Ротация)
        ctx.drawTextWithShadow(this.textRenderer, "Rotation", leftX + 10, leftY + 30, grayText);
        ctx.fill(leftX + 65, leftY + 27, leftX + 135, leftY + 41, 0xFF2A2A35); // Кнопка
        ctx.drawTextWithShadow(this.textRenderer, aura.getRotationName(), leftX + 70, leftY + 31, accentColor);

        // Настройка Range (Дистанция)
        ctx.drawTextWithShadow(this.textRenderer, "Range", leftX + 10, leftY + 55, grayText);
        ctx.drawTextWithShadow(this.textRenderer, "3.0", leftX + 120, leftY + 55, textColor);

        // --- ПРАВАЯ КОЛОНКА: Остальные функции ---
        int rightX = x + 250;
        int rightY = y + 35;

        for (int i = 1; i < ModuleManager.MODULES.size(); i++) {
            Module m = ModuleManager.MODULES.get(i);
            if (i > 6) break; // Показываем первые 6 функций для аккуратности

            ctx.fill(rightX, rightY, rightX + 155, rightY + 24, cardColor);
            ctx.drawTextWithShadow(this.textRenderer, m.getName(), rightX + 10, rightY + 8, textColor);
            drawToggle(ctx, m, rightX + 125, rightY + 7);
            
            rightY += 28;
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    // Отрисовка тумблера (вкл/выкл)
    private void drawToggle(DrawContext ctx, Module m, int tX, int tY) {
        int toggleColor = m.isEnabled() ? accentColor : 0xFF333333;
        ctx.fill(tX, tY, tX + 20, tY + 10, toggleColor);
        int circleX = m.isEnabled() ? tX + 11 : tX + 2;
        ctx.fill(circleX, tY + 1, circleX + 8, tY + 9, textColor);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) { // ЛКМ
            int leftX = x + 95;
            int leftY = y + 35;
            KillAuraModule aura = (KillAuraModule) ModuleManager.MODULES.get(0);

            // 1. Клик по кнопке Rotation (смена режима)
            if (mouseX >= leftX + 65 && mouseX <= leftX + 135 && mouseY >= leftY + 27 && mouseY <= leftY + 41) {
                aura.cycleRotation();
                return true;
            }

            // 2. Клик по тумблеру KillAura
            if (mouseX >= leftX + 115 && mouseX <= leftX + 135 && mouseY >= leftY + 6 && mouseY <= leftY + 16) {
                aura.toggle();
                return true;
            }

            // 3. Клики по тумблерам правой колонки
            int rightX = x + 250;
            int rightY = y + 35;
            for (int i = 1; i < ModuleManager.MODULES.size(); i++) {
                if (i > 6) break;
                Module m = ModuleManager.MODULES.get(i);
                
                if (mouseX >= rightX + 125 && mouseX <= rightX + 145 && mouseY >= rightY + 7 && mouseY <= rightY + 17) {
                    m.toggle();
                    return true;
                }
                rightY += 28;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() { return false; }
}
