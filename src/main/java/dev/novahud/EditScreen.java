package dev.novahud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

public class EditScreen extends Screen {
    private Config.Module dragged;
    private int dx, dy;

    public EditScreen() { super(Text.literal("Edycja HUD")); }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x70000000);
        ctx.drawCenteredTextWithShadow(textRenderer, "Przeciągnij elementy myszką. ESC = zapisz",
                width / 2, height / 2, 0xFFFFFFFF);
        for (Config.Module m : Config.INSTANCE.modules()) {
            if (m.on) Hud.round(ctx, m.x - 1, m.y - 1, m.w + 2, m.h + 2, Hud.accent());
        }
        Hud.render(ctx, true);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Config.Module m : Config.INSTANCE.modules()) {
            if (m.on && mx >= m.x && mx < m.x + m.w && my >= m.y && my < m.y + m.h) {
                dragged = m;
                dx = (int) mx - m.x;
                dy = (int) my - m.y;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double deltaX, double deltaY) {
        if (dragged == null) return false;
        dragged.x = MathHelper.clamp((int) mx - dx, 0, Math.max(0, width - dragged.w));
        dragged.y = MathHelper.clamp((int) my - dy, 0, Math.max(0, height - dragged.h));
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragged = null;
        return true;
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(new MenuScreen());
    }

    @Override
    public boolean shouldPause() { return false; }
}
