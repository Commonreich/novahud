package dev.novahud;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public static class Module {
        public boolean on = true;
        public int x, y;
        public transient int w = 60, h = 16;
        Module() {}
        Module(int x, int y) { this.x = x; this.y = y; }
    }

    public Module fps = new Module(6, 6);
    public Module coords = new Module(6, 24);
    public Module direction = new Module(6, 42);
    public Module ping = new Module(6, 60);
    public Module clock = new Module(6, 78);
    public Module armor = new Module(6, 96);
    public Module target = new Module(130, 6);
    public boolean hearts = true;
    public int theme = 0;
    public int valueColor = 0;
    public boolean lowFire = true;
    public int background = 0;
    public int shape = 0;
    public boolean outline = false;
    public float opacity = 0.7f;
    public float hudScale = 1f;
    public float menuSize = 1f;

    public Module[] modules() { return new Module[]{fps, coords, direction, ping, clock, armor, target}; }

    public static Config INSTANCE = new Config();
    private static final Gson GSON = new Gson();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("novahud.json");

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Config c = GSON.fromJson(Files.readString(FILE), Config.class);
                if (c != null) INSTANCE = c;
            }
        } catch (Exception e) {
            System.err.println("[NovaHUD] Błąd wczytywania: " + e.getMessage());
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(INSTANCE));
        } catch (Exception e) {
            System.err.println("[NovaHUD] Błąd zapisu: " + e.getMessage());
        }
    }
}
