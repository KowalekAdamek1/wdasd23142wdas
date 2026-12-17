package pl.autofurtka;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Config {
    public static class Rule {
        public String detect = "minecraft:blue_ice";
        public String place = "minecraft:oak_fence_gate";
        public boolean open = true;
    }

    public boolean enabled = false;
    public boolean onlyCrosshair = false;
    public int range = 4;
    public int delay = 4;
    public List<Rule> rules = new ArrayList<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("autofurtka.json");
    }

    public static Config load() {
        Config config = null;
        try {
            if (Files.exists(file())) config = GSON.fromJson(Files.readString(file()), Config.class);
        } catch (Exception e) {
            System.err.println("[AutoFurtka] Nie można wczytać ustawień: " + e);
        }
        if (config == null) config = new Config();
        if (config.rules == null) config.rules = new ArrayList<>();
        if (config.rules.isEmpty()) config.rules.add(new Rule());
        return config;
    }

    public void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (Exception e) {
            System.err.println("[AutoFurtka] Nie można zapisać ustawień: " + e);
        }
    }
}
