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

    private final int bgColor = 0xF015151C;       
    private final int sidebarColor = 0xF0101015;  
    private final int cardColor = 0xF01D1D26;     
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
        ctx.fill(0, 0, this.width, this.height, 0x60000000); 

        // Панели
        drawRoundedRect(ctx, guiX, guiY, guiWidth, guiHeight, bgColor);
        drawRoundedRect(ctx, guiX, guiY, 85, guiHeight, sidebarColor);

        // Шапка
        drawRoundedRect(ctx, guiX, guiY, guiWidth, 30, 0xFF1A1A22);
        ctx.drawTextWithShadow(this.textRenderer, "IMBA", guiX + 15, guiY + 11, accentColor);
        ctx.drawTextWithShadow(this.textRenderer, "[ Тяни за эту панель ]", guiX + 150, guiY + 11, grayText);

        // Профиль и Вкладки
        drawRoundedRect(ctx, guiX + 10, guiY + 45, 65, 35, cardColor);
        ctx.drawTextWithShadow(this.textRenderer, "Woter-wq", guiX + 15, guiY + 55, textColor);
        ctx.drawTextWithShadow(this.textRenderer, "User", guiX + 15, guiY + 67, grayText);

        ctx.drawTextWithShadow(this.textRenderer, "Combat", guiX + 15, guiY + 100, accentColor);
        ctx.drawTextWithShadow(this.textRenderer, "Visuals", guiX + 15, guiY + 120, grayText);
        ctx.drawTextWithShadow(this.textRenderer, "Movement", guiX + 15, guiY + 140, grayText);
        ctx.drawTextWithShadow(this.textRenderer, "Misc", guiX + 15, guiY + 160, grayText);

        // ================= МОДУЛИ =================
        if (ModuleManager.MODULES.isEmpty()) return;
        
        Module firstMod = ModuleManager.MODULES.get(0);
        if (firstMod instanceof KillAuraModule aura) {
            int leftX = guiX + 95;
            int leftY = guiY + 45;
            
            // Карточка KillAura (сделали чуть меньше, так как убрали одну кнопку)
            drawRoundedRect(ctx, leftX, leftY, 145, 85, cardColor);
            ctx.drawTextWithShadow(this.textRenderer, "KillAura", leftX + 10, leftY + 8, textColor);
            drawToggle(ctx, aura, leftX + 115, leftY + 6);

            // Оставили только AimPoint
            ctx.drawTextWithShadow(this.textRenderer, "Aim", leftX + 10, leftY + 32, grayText);
            drawRoundedRect(ctx, leftX + 65, leftY + 27, 70, 16, 0xFF2A2A35);
            ctx.drawTextWithShadow(this.textRenderer, aura.getAimPointName(), leftX + 72, leftY + 31, accentColor);
        }

        // Правая колонка
        int rightX = guiX + 250;
        int rightY = guiY + 45;
        for (int i = 1; i < ModuleManager.MODULES.size(); i++) {
            if (i > 6) break; 
            Module m = ModuleManager.MODULES.get(i);
            drawRoundedRect(ctx, rightX, rightY, 155, 24, cardColor);
            ctx.drawTextWithShadow(this.textRenderer, m.getName(), rightX + 10, rightY + 8, textColor);
            drawToggle(ctx, m, rightX + 125, rightY + 7);
            rightY += 28;
        }
    }

    private void drawRoundedRect(DrawContext ctx, int x, int y, int width, int height, int color) {
        ctx.fill(x + 2, y, x + width - 2, y + height, color); 
        ctx.fill(x, y + 2, x + width, y + height - 2, color); 
        ctx.fill(x + 1, y + 1, x + 3, y + 3, color);
        ctx.fill(x + width - 3, y + 1, x + width - 1, y + 3, color);
        ctx.fill(x + 1, y + height - 3, x + 3, y + height - 1, color);
        ctx.fill(x + width - 3, y + height - 3, x + width - 1, y + height - 1, color);
    }

    private void drawToggle(DrawContext ctx, Module m, int tX, int tY) {
        int toggleColor = m.isEnabled() ? accentColor : 0xFF333333;
        drawRoundedRect(ctx, tX, tY, 20, 10, toggleColor);
        int circleX = m.isEnabled() ? tX + 11 : tX + 2;
        ctx.fill(circleX, tY + 1, circleX + 8, tY + 9, textColor);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) { 
            // Перетаскивание
            if (mouseX >= guiX && mouseX <= guiX + guiWidth && mouseY >= guiY && mouseY <= guiY + 30) {
                isDragging = true;
                dragOffsetX = (int) mouseX - guiX;
                dragOffsetY = (int) mouseY - guiY;
                return true;
            }

            if (ModuleManager.MODULES.isEmpty()) return false;
            Module firstMod = ModuleManager.MODULES.get(0);
            
            if (firstMod instanceof KillAuraModule aura) {
                int leftX = guiX + 95;
                int leftY = guiY + 45;

                // Клик по тумблеру KillAura
                if (mouseX >= leftX + 110 && mouseX <= leftX + 145 && mouseY >= leftY && mouseY <= leftY + 20) {
                    aura.toggle();
                    return true;
                }
                // Клик по Aim
                if (mouseX >= leftX + 65 && mouseX <= leftX + 135 && mouseY >= leftY + 27 && mouseY <= leftY + 43) {
                    aura.cycleAimPoint();
                    return true;
                }
            }

            // Клики по модулям справа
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
