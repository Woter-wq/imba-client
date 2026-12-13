package com.imba.client;

import com.imba.client.modules.KillAuraModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ImbaMenuScreen extends Screen {
    private int guiX, guiY;
    private final int guiWidth = 420;
    private final int guiHeight = 260;

    private boolean isDragging = false;
    private int dragOffsetX, dragOffsetY;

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
        this.guiX = (this.width - guiWidth) / 2;
        this.guiY = (this.height - guiHeight) / 2;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // ВМЕСТО РАЗМЫТИЯ (renderBackground) РИСУЕМ ПРОСТО ТЕМНЫЙ ФОН
        ctx.fill(0, 0, this.width, this.height, 0x80000000); 

        // Отрисовка меню
        ctx.fill(guiX, guiY, guiX + guiWidth, guiY + guiHeight, bgColor);
        ctx.fill(guiX, guiY, guiX + 85, guiY + guiHeight, sidebarColor);

        // Шапка для перетаскивания (добавил надпись)
        ctx.fill(guiX, guiY, guiX + guiWidth, guiY + 30, 0xFF1A1A22);
        ctx.drawTextWithShadow(this.textRenderer, "IMBA", guiX + 15, guiY + 10, accentColor);
        ctx.drawTextWithShadow(this.textRenderer, "[ Тяни за эту панель ]", guiX + 150, guiY + 10, grayText);

        // Профиль
        ctx.fill(guiX + 10, guiY + 45, guiX + 75, guiY + 80, cardColor);
        ctx.drawTextWithShadow(this.textRenderer, "Woter-wq", guiX + 15, guiY + 55, textColor);
        ctx.drawTextWithShadow(this.textRenderer, "User", guiX + 15, guiY + 67, grayText);

        // Вкладки
        ctx.drawTextWithShadow(this.textRenderer, "Combat", guiX + 15, guiY + 100, accentColor);
        ctx.drawTextWithShadow(this.textRenderer, "Visuals", guiX + 15, guiY + 120, grayText);
        ctx.drawTextWithShadow(this.textRenderer, "Movement", guiX + 15, guiY + 140, grayText);
        ctx.drawTextWithShadow(this.textRenderer, "Misc", guiX + 15, guiY + 160, grayText);

        // Модули
        int leftX = guiX + 95;
        int leftY = guiY + 45;
        KillAuraModule aura = (KillAuraModule) ModuleManager.MODULES.get(0);
        
        ctx.fill(leftX, leftY, leftX + 145, leftY + 85, cardColor);
        ctx.drawTextWithShadow(this.textRenderer, "KillAura", leftX + 10, leftY + 8, textColor);
        drawToggle(ctx, aura, leftX + 115, leftY + 6);

        ctx.drawTextWithShadow(this.textRenderer, "Rotation", leftX + 10, leftY + 30, grayText);
        ctx.fill(leftX + 65, leftY + 27, leftX + 135, leftY + 41, 0xFF2A2A35); 
        ctx.drawTextWithShadow(this.textRenderer, aura.getRotationName(), leftX + 70, leftY + 31, accentColor);

        int rightX = guiX + 250;
        int rightY = guiY + 45;
        for (int i = 1; i < ModuleManager.MODULES.size(); i++) {
            if (i > 6) break; 
            Module m = ModuleManager.MODULES.get(i);
            ctx.fill(rightX, rightY, rightX + 155, rightY + 24, cardColor);
            ctx.drawTextWithShadow(this.textRenderer, m.getName(), rightX + 10, rightY + 8, textColor);
            drawToggle(ctx, m, rightX + 125, rightY + 7);
            rightY += 28;
        }
    }

    private void drawToggle(DrawContext ctx, Module m, int tX, int tY) {
        int toggleColor = m.isEnabled() ? accentColor : 0xFF333333;
        ctx.fill(tX, tY, tX + 20, tY + 10, toggleColor);
        int circleX = m.isEnabled() ? tX + 11 : tX + 2;
        ctx.fill(circleX, tY + 1, circleX + 8, tY + 9, textColor);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) { 
            // Начинаем тащить, если кликнули по верхней панели (Шапке)
            if (mouseX >= guiX && mouseX <= guiX + guiWidth && mouseY >= guiY && mouseY <= guiY + 30) {
                isDragging = true;
                dragOffsetX = (int) mouseX - guiX;
                dragOffsetY = (int) mouseY - guiY;
                return true;
            }

            // Клики по кнопкам (немного увеличил зону клика)
            int leftX = guiX + 95;
            int leftY = guiY + 45;
            KillAuraModule aura = (KillAuraModule) ModuleManager.MODULES.get(0);

            if (mouseX >= leftX + 60 && mouseX <= leftX + 145 && mouseY >= leftY + 25 && mouseY <= leftY + 45) {
                aura.cycleRotation();
                return true;
            }

            if (mouseX >= leftX + 110 && mouseX <= leftX + 145 && mouseY >= leftY && mouseY <= leftY + 20) {
                aura.toggle();
                return true;
            }

            int rightX = guiX + 250;
            int rightY = guiY + 45;
            for (int i = 1; i < ModuleManager.MODULES.size(); i++) {
                if (i > 6) break;
                Module m = ModuleManager.MODULES.get(i);
                if (mouseX >= rightX + 110 && mouseX <= rightX + 155 && mouseY >= rightY && mouseY <= rightY + 24) {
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
        if (isDragging) {
            guiX = (int) mouseX - dragOffsetX;
            guiY = (int) mouseY - dragOffsetY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) isDragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() { return false; }
            }
