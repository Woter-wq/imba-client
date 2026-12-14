package com.imba.client;

import com.imba.client.modules.KillAuraModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ImbaMenuScreen extends Screen {
    private int guiX, guiY;
    private final int guiWidth = 480;
    private final int guiHeight = 280;

    private boolean isDragging = false;
    private int dragOffsetX, dragOffsetY;

    private int currentTab = 0; 
    private final String[] tabNames = {"Combat", "Movement", "Visual", "Misc", "Render", "Config"};

    private final int bgColor = 0xFF0A0710;       
    private final int sidebarColor = 0xFF120C1C;  
    private final int cardColor = 0xFF1A1329;     
    private final int accentColor = 0xFF9D4EDD;   
    private final int textColor = 0xFFFFFFFF;     
    private final int grayText = 0xFF8E8E93;      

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
        ctx.fill(0, 0, this.width, this.height, 0x80000000); 

        // Основное окно и левая панель
        drawRoundedRect(ctx, guiX, guiY, guiWidth, guiHeight, bgColor);
        drawRoundedRect(ctx, guiX, guiY, 105, guiHeight, sidebarColor);

        // Логотип и версии
        drawCleanText(ctx, "IMBA", guiX + 15, guiY + 15, accentColor, 1.2f);
        drawRoundedRect(ctx, guiX + 125, guiY + 12, 40, 14, cardColor);
        drawCleanText(ctx, "0.10.2", guiX + 132, guiY + 16, grayText, 0.7f);
        drawRoundedRect(ctx, guiX + 170, guiY + 12, 40, 14, cardColor);
        drawCleanText(ctx, "0.10.2", guiX + 177, guiY + 16, grayText, 0.7f);
        drawCleanText(ctx, "0.10.2", guiX + 435, guiY + 16, grayText, 0.7f);

        // Профиль
        int avX = guiX + 30, avY = guiY + 45;
        drawRoundedRect(ctx, avX, avY, 45, 45, 0xFF2A1B3D);
        drawRoundedRect(ctx, avX + 15, avY + 10, 15, 15, grayText); 
        drawRoundedRect(ctx, avX + 10, avY + 25, 25, 15, grayText); 
        drawCleanText(ctx, "WOTER", guiX + 32, guiY + 95, textColor, 1.0f);
        drawRoundedRect(ctx, guiX + 15, guiY + 110, 75, 6, 0xFF2A1B3D);
        drawRoundedRect(ctx, guiX + 15, guiY + 110, 30, 6, accentColor);

        // Вкладки
        int catY = guiY + 135;
        for (int i = 0; i < tabNames.length; i++) {
            int tabY = catY + (i * 22); 
            if (i == currentTab) {
                drawRoundedRect(ctx, guiX + 10, tabY, 85, 20, accentColor);
                drawCleanText(ctx, tabNames[i], guiX + 30, tabY + 6, textColor, 0.85f);
                drawRoundedRect(ctx, guiX + 18, tabY + 6, 8, 8, textColor);
            } else {
                drawCleanText(ctx, tabNames[i], guiX + 30, tabY + 6, grayText, 0.85f);
                drawRoundedRect(ctx, guiX + 18, tabY + 6, 8, 8, grayText);
            }
        }

        // Модули
        int rightX = guiX + 120;
        int rightY = guiY + 35;

        if (currentTab == 0) { 
            if (ModuleManager.MODULES.isEmpty()) return;

            for (int i = 0; i < ModuleManager.MODULES.size(); i++) {
                if (i > 6) break; 
                
                Module m = ModuleManager.MODULES.get(i);
                
                // Карточка модуля
                drawRoundedRect(ctx, rightX, rightY, 345, 26, cardColor);
                drawCleanText(ctx, m.getName(), rightX + 10, rightY + 9, textColor, 0.9f);
                drawToggle(ctx, m, rightX + 310, rightY + 8);

                // Если это KillAura и открыты настройки (ПКМ)
                if (m instanceof KillAuraModule aura) {
                    rightY += 30;
                    
                    if (aura.showSettings) {
                        // Подложка для настроек
                        drawRoundedRect(ctx, rightX, rightY - 4, 345, 50, 0xFF130C1C);
                        
                        // Range (Просто текст для вида)
                        drawCleanText(ctx, "Range: 3.0", rightX + 10, rightY + 5, grayText, 0.7f);
                        drawRoundedRect(ctx, rightX + 75, rightY + 8, 100, 4, 0xFF2A1B3D);
                        drawRoundedRect(ctx, rightX + 75, rightY + 8, 50, 4, accentColor);
                        
                        // Кнопка Rotation (Smooth / Legit)
                        drawCleanText(ctx, "Rotation", rightX + 200, rightY + 5, grayText, 0.7f);
                        drawRoundedRect(ctx, rightX + 250, rightY + 2, 80, 14, cardColor);
                        drawCleanText(ctx, aura.getRotationName(), rightX + 260, rightY + 5, accentColor, 0.7f);

                        // Кнопка Aim
                        drawCleanText(ctx, "Aim", rightX + 200, rightY + 25, grayText, 0.7f);
                        drawRoundedRect(ctx, rightX + 250, rightY + 22, 80, 14, cardColor);
                        drawCleanText(ctx, aura.getAimPointName(), rightX + 260, rightY + 25, accentColor, 0.7f);

                        rightY += 50; // Сдвигаем следующий модуль вниз
                    }
                }
                rightY += 32;
            }
        } else {
            drawCleanText(ctx, "No modules in this category yet.", rightX + 10, rightY + 10, grayText, 0.9f);
        }
    }

    private void drawCleanText(DrawContext ctx, String text, int x, int y, int color, float scale) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        ctx.getMatrices().scale(scale, scale, 1.0f);
        ctx.drawText(this.textRenderer, text, 0, 0, color, false);
        ctx.getMatrices().pop();
    }

    private void drawToggle(DrawContext ctx, Module m, int tX, int tY) {
        int toggleColor = m.isEnabled() ? accentColor : 0xFF2A1B3D;
        drawRoundedRect(ctx, tX, tY, 24, 10, toggleColor);
        int circleX = m.isEnabled() ? tX + 14 : tX + 2;
        ctx.fill(circleX, tY + 1, circleX + 8, tY + 9, textColor);
    }

    private void drawRoundedRect(DrawContext ctx, int x, int y, int width, int height, int color) {
        ctx.fill(x + 2, y, x + width - 2, y + height, color); 
        ctx.fill(x, y + 2, x + width, y + height - 2, color); 
        ctx.fill(x + 1, y + 1, x + 3, y + 3, color);
        ctx.fill(x + width - 3, y + 1, x + width - 1, y + 3, color);
        ctx.fill(x + 1, y + height - 3, x + 3, y + height - 1, color);
        ctx.fill(x + width - 3, y + height - 3, x + width - 1, y + height - 1, color);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // ===== ЛЕВЫЙ КЛИК =====
        if (button == 0) { 
            // Перетаскивание окна
            if (mouseX >= guiX && mouseX <= guiX + guiWidth && mouseY >= guiY && mouseY <= guiY + 30) {
                isDragging = true;
                dragOffsetX = (int) mouseX - guiX;
                dragOffsetY = (int) mouseY - guiY;
                return true;
            }

            // Клик по вкладкам
            int catY = guiY + 135;
            for (int i = 0; i < tabNames.length; i++) {
                int tabY = catY + (i * 22);
                if (mouseX >= guiX + 10 && mouseX <= guiX + 95 && mouseY >= tabY && mouseY <= tabY + 20) {
                    currentTab = i;
                    return true;
                }
            }

            // Клики по модулям и настройкам
            if (currentTab == 0 && !ModuleManager.MODULES.isEmpty()) {
                int rightX = guiX + 120;
                int rightY = guiY + 35;
                
                for (int i = 0; i < ModuleManager.MODULES.size(); i++) {
                    if (i > 6) break;
                    Module m = ModuleManager.MODULES.get(i);
                    
                    // Тумблер ВКЛ/ВЫКЛ
                    if (mouseX >= rightX + 300 && mouseX <= rightX + 345 && mouseY >= rightY && mouseY <= rightY + 26) {
                        m.toggle();
                        return true;
                    }

                    if (m instanceof KillAuraModule aura) {
                        rightY += 30;
                        if (aura.showSettings) {
                            // Клик по кнопке Rotation
                            if (mouseX >= rightX + 250 && mouseX <= rightX + 330 && mouseY >= rightY + 2 && mouseY <= rightY + 16) {
                                aura.cycleRotation();
                                return true;
                            }
                            // Клик по кнопке Aim
                            if (mouseX >= rightX + 250 && mouseX <= rightX + 330 && mouseY >= rightY + 22 && mouseY <= rightY + 36) {
                                aura.cycleAimPoint();
                                return true;
                            }
                            rightY += 50;
                        }
                    }
                    rightY += 32;
                }
            }
        }
        
        // ===== ПРАВЫЙ КЛИК (ПКМ) - ОТКРЫТИЕ НАСТРОЕК =====
        if (button == 1) {
            if (currentTab == 0 && !ModuleManager.MODULES.isEmpty()) {
                int rightX = guiX + 120;
                int rightY = guiY + 35;
                
                for (int i = 0; i < ModuleManager.MODULES.size(); i++) {
                    if (i > 6) break;
                    Module m = ModuleManager.MODULES.get(i);
                    
                    if (m instanceof KillAuraModule aura) {
                        // Если ПКМ нажали по карточке KillAura
                        if (mouseX >= rightX && mouseX <= rightX + 345 && mouseY >= rightY && mouseY <= rightY + 26) {
                            aura.showSettings = !aura.showSettings; 
                            return true;
                        }
                        rightY += 30;
                        if (aura.showSettings) rightY += 50;
                    }
                    rightY += 32;
                }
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
