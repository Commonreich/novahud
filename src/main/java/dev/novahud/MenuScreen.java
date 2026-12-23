package dev.novahud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.List;
import java.util.function.BooleanSupplier;

public class MenuScreen extends Screen {
    private record Card(String name, BooleanSupplier state, Runnable toggle) {}

    private static final int W = 260, H = 174;
    private final List<Card> cards;

    public MenuScreen() {
        super(Text.literal("NovaHUD"));
        Config c = Config.INSTANCE;
        cards = List.of(
                card("FPS", c.fps), card("Współrzędne", c.coords),
                card("Kierunek", c.direction), card("Ping", c.ping),
                card("Zegar", c.clock), card("Zbroja", c.armor),
                new Card("Serduszka", () -> c.hearts, () -> c.hearts = !c.hearts));
    }

    private static Card card(String name, Config.Module m) {
        return new Card(name, () -> m.on, () -> m.on = !m.on);
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private int cardX(int i) { return left() + 8 + (i % 2) * 124; }
    private int cardY(int i) { return top() + 32 + (i / 2) * 27; }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x90000000);
        int l = left(), t = top();
        ctx.fill(l, t, l + W, t + H, 0xF012121C);
        ctx.fillGradient(l, t, l + W, t + 25, 0xFF7C3AED, 0xFF4C1D95);
        ctx.drawCenteredTextWithShadow(textRenderer, "✦ NovaHUD ✦", width / 2, t + 9, 0xFFFFFFFF);

        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            int x = cardX(i), y = cardY(i);
            boolean on = card.state().getAsBoolean();
            ctx.fill(x, y, x + 120, y + 23, inside(mouseX, mouseY, x, y, 120, 23) ? 0xFF2A2A3D : 0xFF1C1C2A);
            ctx.drawTextWithShadow(textRenderer, card.name(), x + 8, y + 8, 0xFFE5E7EB);
            ctx.fill(x + 90, y + 7, x + 112, y + 17, on ? 0xFF22C55E : 0xFF4B5563);
            int knob = on ? x + 102 : x + 92;
            ctx.fill(knob, y + 8, knob + 8, y + 16, 0xFFFFFFFF);
        }

        int by = t + H - 26;
        ctx.fill(l + 8, by, l + W - 8, by + 19,
                inside(mouseX, mouseY, l + 8, by, W - 16, 19) ? Hud.ACCENT : 0xFF5B21B6);
        ctx.drawCenteredTextWithShadow(textRenderer, "Edytuj układ HUD", width / 2, by + 6, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        for (int i = 0; i < cards.size(); i++) {
            if (inside(mx, my, cardX(i), cardY(i), 120, 23)) {
                cards.get(i).toggle().run();
                Config.save();
                return true;
            }
        }
        if (inside(mx, my, left() + 8, top() + H - 26, W - 16, 19)) {
            client.setScreen(new EditScreen());
            return true;
        }
        return false;
    }

    @Override
    public boolean shouldPause() { return false; }
}
