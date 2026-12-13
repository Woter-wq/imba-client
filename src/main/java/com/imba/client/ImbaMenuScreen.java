package com.imba.client;

import com.imba.client.modules.KillAuraModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ImbaMenuScreen extends Screen {
    // Переменные для позиции и размеров окна
    private int guiX, guiY;
    private final int guiWidth = 420;
    private final int guiHeight = 260;

    // Переменные для перетаскивания (Drag & Drop)
    private boolean isDragging = false;
    private int dragOffsetX, dragOffsetY;

    // Цвета в стиле WexSide
    private final int bgColor = 0xFF15151C;       
    private final int sidebarColor = 0xFF101015;  
    private final int cardColor = 0xFF1D1D26;     
    private final int accentColor = 0xFF9333EA;   
    private final int textColor = 0xFFFFFFFF;     
    private final int grayText = 0xFF77778A;      

    public ImbaMenuScreen() { 
        super(Text.literal("Imba Client")); 
    }

    @Override
    protected void init() {
        // Ставим меню ровно по центру экрана при открытии
        this.guiX = (this.width - guiWidth) / 2;
        this.guiY = (this.height - guiHeight) / 2;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);

        // 1. Отрисовка главного фона и левой панели
        ctx.fill(guiX, guiY, guiX + guiWidth, guiY + guiHeight, bgColor);
        ctx.fill(guiX, guiY, guiX + 85, guiY + guiHeight, sidebarColor);

        // 2. Логотип и профиль
        ctx.drawTextWithShadow(this.textRenderer, "IMBA", guiX + 15, guiY + 15, accentColor);
        ctx.fill(guiX + 10, guiY + 45, guiX + 75, guiY + 80, cardColor);
        ctx.drawTextWithShadow(this.textRenderer, "Woter-wq", guiX + 15, guiY + 55, textColor);
        ctx.drawTextWithShadow(this.textRenderer, "User", guiX + 15, guiY + 67, grayText);

        // 3. Вкладки слева
        ctx.drawTextWithShadow(this.textRenderer, "Combat", guiX + 15, guiY + 100, accentColor);
        ctx.fill(guiX + 5, guiY + 100, guiX + 8, guiY + 110, accentColor);
        ctx.drawTextWithShadow(this.textRenderer, "Visuals", guiX + 15, guiY + 120, grayText);
        ctx.drawTextWithShadow(this.textRenderer, "Movement", guiX + 15, guiY + 140, grayText);
        ctx.drawTextWithShadow(this.textRenderer, "Misc", guiX + 15, guiY + 160, grayText);

        // 4. Верхняя панель (Заголовок и Поиск)
        ctx.drawTextWithShadow(this.textRenderer, "Combat", guiX + 95, guiY + 15, textColor);
        ctx.fill(guiX + 250, guiY + 10, guiX + 405, guiY + 28, cardColor);
        ctx.drawTextWithShadow(this.textRenderer, "Search...", guiX + 255, guiY + 14, grayText);

        // ================= МОДУЛИ =================

        // --- ЛЕВАЯ КОЛОНКА: KillAura и настройки ---
        int leftX = guiX + 95;
        int leftY = guiY + 35;
        
        KillAuraModule aura = (KillAuraModule) ModuleManager.MODULES.get(0);
        
        // Большая карточка для KillAura
        ctx.fill(leftX, leftY, leftX + 145, leftY + 85, cardColor);
        ctx.drawTextWithShadow(this.textRenderer, "KillAura", leftX + 10, leftY + 8, textColor);
        
        // Тумблер KillAura
        drawToggle(ctx, aura, leftX + 115, leftY + 6);

        // Настройка Rotation
        ctx.drawTextWithShadow(this.textRenderer, "Rotation", leftX + 10, leftY + 30, grayText);
        ctx.fill(leftX + 65, leftY + 27, leftX + 135, leftY + 41, 0xFF2A2A35); 
        ctx.drawTextWithShadow(this.textRenderer, aura.getRotationName(), leftX + 70, leftY + 31, accentColor);

        // Настройка Range (Дистанция)
        ctx.drawTextWithShadow(this.textRenderer, "Range", leftX + 10, leftY + 55, grayText);
        ctx.drawTextWithShadow(this.textRenderer, "3.0", leftX + 120, leftY + 55, textColor);

        // --- ПРАВАЯ КОЛОНКА: Остальные функции ---
        int rightX = guiX + 250;
        int rightY = guiY + 35;

        for (int i = 1; i < ModuleManager.MODULES.size(); i++) {
            Module m = ModuleManager.MODULES.get(i);
            if (i > 6) break; 

            ctx.fill(rightX, rightY, rightX + 155, rightY + 24, cardColor);
            ctx.drawTextWithShadow(this.textRenderer, m.getName(), rightX + 10, rightY + 8, textColor);
            drawToggle(ctx, m, rightX + 125, rightY + 7);
            
            rightY += 28;
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawToggle(DrawContext ctx, Module m, int tX, int tY) {
        int toggleColor = m.isEnabled() ? accentColor : 0xFF333333;
        ctx.fill(tX, tY, tX + 20, tY + 10, toggleColor);
        int circleX = m.isEnabled() ? tX + 11 : tX + 2;
        ctx.fill(circleX, tY + 1, circleX + 8, tY + 9, textColor);
    }

    // === ЛОГИКА ПЕРЕТАСКИВАНИЯ ===
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) { // ЛКМ
            // Если зажали верхнюю панель (шапку) - начинаем тащить
            if (mouseX >= guiX && mouseX <= guiX + guiWidth && mouseY >= guiY && mouseY <= guiY + 30) {
                isDragging = true;
                dragOffsetX = (int) mouseX - guiX;
                dragOffsetY = (int) mouseY - guiY;
                return true;
            }

            // Клики по кнопкам (Rotation)
            int leftX = guiX + 95;
            int leftY = guiY + 35;
            KillAuraModule aura = (KillAuraModule) ModuleManager.MODULES.get(0);

            if (mouseX >= leftX + 65 && mouseX <= leftX + 135 && mouseY >= leftY + 27 && mouseY <= leftY + 41) {
                aura.cycleRotation();
                return true;
            }

            // Клики по тумблерам
            if (mouseX >= leftX + 115 && mouseX <= leftX + 135 && mouseY >= leftY + 6 && mouseY <= leftY + 16) {
                aura.toggle();
                return true;
            }

            int rightX = guiX + 250;
            int rightY = guiY + 35;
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
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        // Двигаем меню за мышкой
        if (isDragging) {
            guiX = (int) mouseX - dragOffsetX;
            guiY = (int) mouseY - dragOffsetY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        // Отпускаем кнопку мыши - перестаем тащить
        if (button == 0) {
            isDragging = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() { return false; }
            }
