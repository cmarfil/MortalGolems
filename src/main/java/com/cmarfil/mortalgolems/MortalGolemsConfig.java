package com.cmarfil.mortalgolems;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Mortal Golems configuration.
 *
 * Persisted as JSON in config/mortal_golems.json.
 * If the file does not exist, it is created with default values.
 * To change values: edit the JSON and restart the server/client,
 * or use /mortalgolems reload.
 *
 * @author cmarfil
 */
public class MortalGolemsConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("mortal_golems");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "mortal_golems.json";

    // ── Singleton ──────────────────────────────────────────────────────
    private static MortalGolemsConfig INSTANCE;

    // ── Configurable values ───────────────────────────────────────────
    /** Damage applied per in-game day elapsed */
    public float damagePerDay = 4.0F;

    /** Maximum accumulated days when reloading a chunk (prevents instant death) */
    public int maxCatchupDays = 5;

    /** Check interval in ticks (20 = 1 real second) */
    public int checkIntervalTicks = 20;

    /** If true, removes iron_golem from fall_damage_immune (requires restart) */
    public boolean enableFallDamage = true;

    /** If true, golems lose air underwater and drown */
    public boolean enableDrowning = true;

    /** If true, the aging degradation system is active */
    public boolean enableAging = true;

    // ── Load / Save ───────────────────────────────────────────────────

    public static MortalGolemsConfig get() {
        if (INSTANCE == null) {
            INSTANCE = load();
        }
        return INSTANCE;
    }

    private static MortalGolemsConfig load() {
        Path configDir = FabricLoader.getInstance().getConfigDir();
        Path configFile = configDir.resolve(FILE_NAME);

        if (Files.exists(configFile)) {
            try {
                String json = Files.readString(configFile);
                MortalGolemsConfig config = GSON.fromJson(json, MortalGolemsConfig.class);
                LOGGER.info("[Mortal Golems] Config loaded from {}", configFile);
                return config;
            } catch (Exception e) {
                LOGGER.error("[Mortal Golems] Error reading config, using defaults", e);
            }
        }

        // Create default config
        MortalGolemsConfig config = new MortalGolemsConfig();
        config.save();
        return config;
    }

    public void save() {
        Path configDir = FabricLoader.getInstance().getConfigDir();
        Path configFile = configDir.resolve(FILE_NAME);

        try {
            Files.writeString(configFile, GSON.toJson(this));
            LOGGER.info("[Mortal Golems] Config saved to {}", configFile);
        } catch (IOException e) {
            LOGGER.error("[Mortal Golems] Error saving config", e);
        }
    }

    /**
     * Forces config reload from disk.
     */
    public static void reload() {
        INSTANCE = null;
    }

    /**
     * Estimates lifespan in in-game days.
     * Iron Golem has 100 HP base.
     */
    public float estimatedLifespanDays() {
        return damagePerDay > 0 ? 100.0F / damagePerDay : Float.POSITIVE_INFINITY;
    }
}
