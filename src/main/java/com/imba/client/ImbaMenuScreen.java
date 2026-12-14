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

    private float scrollOffset = 0;
    private int maxScroll = 0;
    private final int listHeight = 220;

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

        drawRoundedRect(ctx, guiX, guiY, guiWidth, guiHeight, bgColor);
        drawRoundedRect(ctx, guiX, guiY, 105, guiHeight, sidebarColor);

        drawCleanText(ctx, "IMBA", guiX + 15, guiY + 15, accentColor, 1.2f);
        
        int avX = guiX + 30, avY = guiY + 45;
        drawRoundedRect(ctx, avX, avY, 45, 45, 0xFF2A1B3D);
        drawRoundedRect(ctx, avX + 15, avY + 10, 15, 15, grayText); 
        drawRoundedRect(ctx, avX + 10, avY + 25, 25, 15, grayText); 
        drawCleanText(ctx, "WOTER", guiX + 32, guiY + 95, textColor, 1.0f);
        drawRoundedRect(ctx, guiX + 15, guiY + 110, 75, 6, 0xFF2A1B3D);
        drawRoundedRect(ctx, guiX + 15, guiY + 110, 30, 6, accentColor);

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

        if (currentTab == 0) { 
            if (ModuleManager.MODULES.isEmpty()) return;

            int listX = guiX + 115;
            int listY = guiY + 35;
            int listWidth = 355;

            ctx.enableScissor(listX, listY, listX + listWidth, listY + listHeight);

            int renderY = listY + (int)scrollOffset;
            int totalContentHeight = 0;

            for (int i = 0; i < ModuleManager.MODULES.size(); i++) {
                Module m = ModuleManager.MODULES.get(i);
                
                drawRoundedRect(ctx, listX, renderY, listWidth - 10, 26, cardColor);
                drawCleanText(ctx, m.getName(), listX + 10, renderY + 9, textColor, 0.9f);
                drawToggle(ctx, m, listX + listWidth - 40, renderY + 8);

                totalContentHeight += 32;

                if (m instanceof KillAuraModule aura && aura.showSettings) {
                    renderY += 30;
                    totalContentHeight += 75;
                    
                    drawRoundedRect(ctx, listX, renderY - 4, listWidth - 10, 75, 0xFF130C1C);
                    
                    // Range & Rotation
                    drawCleanText(ctx, "Range: " + aura.range, listX + 10, renderY + 5, grayText, 0.7f);
                    drawCleanText(ctx, "Rot", listX + 180, renderY + 5, grayText, 0.7f);
                    drawRoundedRect(ctx, listX + 210, renderY + 2, 80, 14, cardColor);
                    drawCleanText(ctx, aura.getRotationName(), listX + 220, renderY + 5, accentColor, 0.7f);

                    // Target & Weapon
                    drawCleanText(ctx, "Target", listX + 10, renderY + 25, grayText, 0.7f);
                    drawRoundedRect(ctx, listX + 50, renderY + 22, 80, 14, cardColor);
                    drawCleanText(ctx, aura.getTargetName(), listX + 60, renderY + 25, accentColor, 0.7f);

                    drawCleanText(ctx, "Only Weapon", listX + 180, renderY + 25, aura.onlyWeapon ? accentColor : grayText, 0.7f);
                    
                    // Crits
                    drawCleanText(ctx, "Crits", listX + 10, renderY + 45, aura.onlyCrits ? accentColor : grayText, 0.7f);
                    drawCleanText(ctx, "Smart Crits", listX + 180, renderY + 45, aura.smartCrits ? accentColor : grayText, 0.7f);

                    renderY += 75;
                }
                renderY += 32;
            }

            ctx.disableScissor();
            maxScroll = Math.max(0, totalContentHeight - listHeight + 10);

            if (maxScroll > 0) {
                int scrollBarX = listX + listWidth - 6;
                int thumbHeight = (int) (((float)listHeight / totalContentHeight) * listHeight);
                int thumbY = listY + (int) (((float)-scrollOffset / totalContentHeight) * listHeight);
                drawRoundedRect(ctx, scrollBarX, listY, 4, listHeight, 0xFF1A1329);
                drawRoundedRect(ctx, scrollBarX, thumbY, 4, Math.max(10, thumbHeight), accentColor);
            }
        } else {
            drawCleanText(ctx, "No modules in this category yet.", guiX + 130, guiY + 50, grayText, 0.9f);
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
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int listX = guiX + 115;
        int listY = guiY + 35;
        int listWidth = 355;

        if (mouseX >= listX && mouseX <= listX + listWidth && mouseY >= listY && mouseY <= listY + listHeight) {
            scrollOffset += (float) (verticalAmount * 25);
            if (scrollOffset > 0) scrollOffset = 0;
            if (scrollOffset < -maxScroll) scrollOffset = -maxScroll;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) { 
            if (mouseX >= guiX && mouseX <= guiX + guiWidth && mouseY >= guiY && mouseY <= guiY + 30) {
                isDragging = true;
                dragOffsetX = (int) mouseX - guiX;
                dragOffsetY = (int) mouseY - guiY;
                return true;
            }

            int catY = guiY + 135;
            for (int i = 0; i < tabNames.length; i++) {
                int tabY = catY + (i * 22);
                if (mouseX >= guiX + 10 && mouseX <= guiX + 95 && mouseY >= tabY && mouseY <= tabY + 20) {
                    currentTab = i;
                    scrollOffset = 0;
                    return true;
                }
            }

            if (currentTab == 0 && !ModuleManager.MODULES.isEmpty()) {
                int listX = guiX + 115;
                int listY = guiY + 35;
                int renderY = listY + (int)scrollOffset;
                
                for (int i = 0; i < ModuleManager.MODULES.size(); i++) {
                    Module m = ModuleManager.MODULES.get(i);
                    
                    if (mouseX >= listX + 300 && mouseX <= listX + 345 && mouseY >= renderY && mouseY <= renderY + 26) {
                        m.toggle();
                        return true;
                    }

                    if (m instanceof KillAuraModule aura && aura.showSettings) {
                        renderY += 30;
                        // Rotation
                        if (mouseX >= listX + 210 && mouseX <= listX + 290 && mouseY >= renderY + 2 && mouseY <= renderY + 16) {
                            aura.cycleRotation(); return true;
                        }
                        // Target
                        if (mouseX >= listX + 50 && mouseX <= listX + 130 && mouseY >= renderY + 22 && mouseY <= renderY + 36) {
                            aura.cycleTarget(); return true;
                        }
                        // Only Weapon
                        if (mouseX >= listX + 180 && mouseX <= listX + 290 && mouseY >= renderY + 22 && mouseY <= renderY + 36) {
                            aura.onlyWeapon = !aura.onlyWeapon; return true;
                        }
                        // Only Crits
                        if (mouseX >= listX + 10 && mouseX <= listX + 60 && mouseY >= renderY + 42 && mouseY <= renderY + 56) {
                            aura.onlyCrits = !aura.onlyCrits; return true;
                        }
                        // Smart Crits
                        if (mouseX >= listX + 180 && mouseX <= listX + 260 && mouseY >= renderY + 42 && mouseY <= renderY + 56) {
                            aura.smartCrits = !aura.smartCrits; return true;
                        }
                        renderY += 75;
                    }
                    renderY += 32;
                }
            }
        }
        
        if (button == 1) {
            if (currentTab == 0 && !ModuleManager.MODULES.isEmpty()) {
                int listX = guiX + 115;
                int listY = guiY + 35;
                int renderY = listY + (int)scrollOffset;
                
                for (int i = 0; i < ModuleManager.MODULES.size(); i++) {
                    Module m = ModuleManager.MODULES.get(i);
                    if (m instanceof KillAuraModule aura) {
                        if (mouseX >= listX && mouseX <= listX + 345 && mouseY >= renderY && mouseY <= renderY + 26) {
                            aura.showSettings = !aura.showSettings; 
                            return true;
                        }
                        renderY += 30;
                        if (aura.showSettings) renderY += 75;
                    }
                    renderY += 32;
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
