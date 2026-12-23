package dev.novahud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class NovaHud implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.novahud.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.novahud"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.wasPressed()) client.setScreen(new MenuScreen());
        });
        HudRenderCallback.EVENT.register((ctx, counter) -> Hud.render(ctx, false));
        WorldRenderEvents.AFTER_ENTITIES.register(Hearts::render);
    }
}
