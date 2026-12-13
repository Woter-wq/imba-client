package com.imba.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class ImbaMenuScreen extends Screen {
    public ImbaMenuScreen() { super(Text.literal("Imba Client")); }

    @Override
    protected void init() {
        int cx = this.width / 2, y = 40;
        for (Module m : ModuleManager.MODULES) {
            ButtonWidget btn = ButtonWidget.builder(label(m), b -> {
                m.toggle();
                b.setMessage(label(m));
            }).dimensions(cx - 100, y, 200, 20).build();
            this.addDrawableChild(btn);
            y += 24;
        }
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), b -> close())
                .dimensions(cx - 100, this.height - 40, 200, 20).build());
    }

    private Text label(Module m) {
        return Text.literal(m.getName() + ": " + (m.isEnabled() ? "ON" : "OFF"));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float d) {
        this.renderBackground(ctx, mx, my, d);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 15, 0xFFFFFF);
        super.render(ctx, mx, my, d);
    }

    @Override
    public boolean shouldPause() { return false; }
}
