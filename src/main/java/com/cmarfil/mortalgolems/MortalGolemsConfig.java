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
 * Configuración del mod Mortal Golems.
 *
 * Se persiste como JSON en config/mortal_golems.json.
 * Si el archivo no existe, se crea con valores por defecto.
 * Para cambiar valores: editar el JSON y reiniciar el servidor/cliente.
 *
 * @author cmarfil
 */
public class MortalGolemsConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("mortal_golems");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "mortal_golems.json";

    // ── Singleton ──────────────────────────────────────────────────────
    private static MortalGolemsConfig INSTANCE;

    // ── Valores configurables ──────────────────────────────────────────
    /** Daño aplicado por cada día in-game transcurrido */
    public float damagePerDay = 4.0F;

    /** Máximo de días acumulados al recargar un chunk (evita muerte instantánea) */
    public int maxCatchupDays = 5;

    /** Intervalo de comprobación en ticks (20 = 1 segundo real) */
    public int checkIntervalTicks = 20;

    /** Si es true, se eliminan al iron_golem de fall_damage_immune (requiere restart) */
    public boolean enableFallDamage = true;

    /** Si es true, los golems pierden aire bajo el agua y se ahogan */
    public boolean enableDrowning = true;

    /** Si es true, se aplica el sistema de degradación por vejez */
    public boolean enableAging = true;

    // ── Carga / Guardado ───────────────────────────────────────────────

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
                LOGGER.info("[Mortal Golems] Config cargada desde {}", configFile);
                return config;
            } catch (Exception e) {
                LOGGER.error("[Mortal Golems] Error leyendo config, usando valores por defecto", e);
            }
        }

        // Crear config por defecto
        MortalGolemsConfig config = new MortalGolemsConfig();
        config.save();
        return config;
    }

    public void save() {
        Path configDir = FabricLoader.getInstance().getConfigDir();
        Path configFile = configDir.resolve(FILE_NAME);

        try {
            Files.writeString(configFile, GSON.toJson(this));
            LOGGER.info("[Mortal Golems] Config guardada en {}", configFile);
        } catch (IOException e) {
            LOGGER.error("[Mortal Golems] Error guardando config", e);
        }
    }

    /**
     * Fuerza la recarga de la configuración desde disco.
     */
    public static void reload() {
        INSTANCE = null; // Forzar recarga en el próximo get()
    }

    /**
     * Calcula la esperanza de vida estimada en días in-game.
     * Iron Golem tiene 100 HP base.
     */
    public float estimatedLifespanDays() {
        return damagePerDay > 0 ? 100.0F / damagePerDay : Float.POSITIVE_INFINITY;
    }
}
