package dev.novahud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import java.util.List;
import java.util.function.BooleanSupplier;

public class MenuScreen extends Screen {
    private record Card(String name, Item icon, BooleanSupplier state, Runnable toggle) {}

    private static final int W = 300, H = 212;
    private final List<Card> cards;
    private final float[] anim;

    public MenuScreen() {
        super(Text.literal("NovaHUD"));
        Config c = Config.INSTANCE;
        cards = List.of(
                card("FPS", Items.REDSTONE, c.fps), card("Koordy", Items.FILLED_MAP, c.coords),
                card("Kierunek", Items.COMPASS, c.direction), card("Ping", Items.ENDER_PEARL, c.ping),
                card("Zegar", Items.CLOCK, c.clock), card("Zbroja", Items.DIAMOND_CHESTPLATE, c.armor),
                new Card("Serduszka", Items.GOLDEN_APPLE, () -> c.hearts, () -> c.hearts = !c.hearts));
        anim = new float[cards.size()];
        for (int i = 0; i < anim.length; i++) anim[i] = cards.get(i).state().getAsBoolean() ? 1 : 0;
    }

    private static Card card(String name, Item icon, Config.Module m) {
        return new Card(name, icon, () -> m.on, () -> m.on = !m.on);
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private int cardX(int i) { return left() + 10 + (i % 2) * 143; }
    private int cardY(int i) { return top() + 38 + (i / 2) * 32; }
    private int themeX(int i) { return left() + 190 + i * 20; }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, width, height, 0x90000000, 0xD0000000);
        int l = left(), t = top(), accent = Hud.accent();
        Hud.round(ctx, l - 1, t - 1, W + 2, H + 2, (accent & 0x00FFFFFF) | 0x80000000);
        Hud.round(ctx, l, t, W, H, 0xFF0F0F17);
        ctx.drawTextWithShadow(textRenderer, "NOVA", l + 12, t + 12, accent);
        ctx.drawTextWithShadow(textRenderer, "HUD", l + 14 + textRenderer.getWidth("NOVA"), t + 12, 0xFFFFFFFF);
        ctx.drawText(textRenderer, "ESC = zamknij", l + W - 12 - textRenderer.getWidth("ESC = zamknij"),
                t + 12, 0xFF6B7280, false);
        ctx.fill(l + 10, t + 29, l + W - 10, t + 30, accent);

        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            int x = cardX(i), y = cardY(i);
            boolean on = card.state().getAsBoolean();
            anim[i] = MathHelper.lerp(MathHelper.clamp(delta * 0.6f, 0, 1), anim[i], on ? 1f : 0f);
            boolean hover = inside(mouseX, mouseY, x, y, 137, 28);
            Hud.round(ctx, x, y, 137, 28, hover ? 0xFF25253A : 0xFF191926);
            if (on) ctx.fill(x, y + 6, x + 2, y + 22, accent);
            ctx.drawItem(new ItemStack(card.icon()), x + 8, y + 6);
            ctx.drawTextWithShadow(textRenderer, card.name(), x + 30, y + 10, on ? 0xFFFFFFFF : 0xFF9CA3AF);
            Hud.round(ctx, x + 105, y + 9, 24, 11, on ? accent : 0xFF3F3F52);
            int knob = x + 106 + Math.round(anim[i] * 13);
            Hud.round(ctx, knob, y + 10, 9, 9, 0xFFFFFFFF);
        }

        ctx.drawTextWithShadow(textRenderer, "Kolor motywu", l + 12, t + 170, 0xFFD1D5DB);
        for (int i = 0; i < Hud.THEMES.length; i++) {
            if (Hud.THEMES[i] == accent) Hud.round(ctx, themeX(i) - 2, t + 165, 18, 18, 0xFFFFFFFF);
            Hud.round(ctx, themeX(i), t + 167, 14, 14, Hud.THEMES[i]);
        }

        int by = t + H - 24;
        boolean hover = inside(mouseX, mouseY, l + 10, by, W - 20, 18);
        Hud.round(ctx, l + 10, by, W - 20, 18, hover ? accent : 0xFF25253A);
        ctx.drawCenteredTextWithShadow(textRenderer, "Edytuj układ HUD", width / 2, by + 5, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        for (int i = 0; i < cards.size(); i++) {
            if (inside(mx, my, cardX(i), cardY(i), 137, 28)) {
                cards.get(i).toggle().run();
                Config.save();
                return true;
            }
        }
        for (int i = 0; i < Hud.THEMES.length; i++) {
            if (inside(mx, my, themeX(i), top() + 167, 14, 14)) {
                Config.INSTANCE.theme = i;
                Config.save();
                return true;
            }
        }
        if (inside(mx, my, left() + 10, top() + H - 24, W - 20, 18)) {
            client.setScreen(new EditScreen());
            return true;
        }
        return false;
    }

    @Override
    public boolean shouldPause() { return false; }
}
