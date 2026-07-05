package com.cmarfil.mortalgolems;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mortal Golems — Mod principal.
 *
 * Modifica el comportamiento de los Iron Golems vanilla para que no sean inmortales.
 * Los golems serán vulnerables al entorno (caída, ahogamiento) y se degradarán
 * con el tiempo, obligando a los jugadores a hacerles mantenimiento con lingotes de hierro.
 *
 * Mecánicas:
 * - Daño por caída (como un mob estándar)
 * - Ahogamiento bajo el agua
 * - Degradación por vejez: configurable, por defecto 4 HP/día (25 días de vida)
 * - Catch-up logic: si un chunk se descarga, el daño acumulado se aplica al recargar
 *
 * Configuración: config/mortal_golems.json
 * Comando: /mortalgolems [scan|reload]
 *
 * @author cmarfil
 */
public class MortalGolems implements ModInitializer {
	public static final String MOD_ID = "mortal_golems";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// Cargar configuración
		MortalGolemsConfig config = MortalGolemsConfig.get();
		LOGGER.info("[Mortal Golems] Mod cargado. Los Iron Golems ahora son mortales.");
		LOGGER.info("[Mortal Golems] Config: daño/día={}, catch-up={}d, vida~{}d",
			config.damagePerDay, config.maxCatchupDays,
			String.format("%.0f", config.estimatedLifespanDays()));

		// Registrar comando /mortalgolems
		CommandRegistrationCallback.EVENT.register(MortalGolemsCommand::register);
		LOGGER.info("[Mortal Golems] Comando /mortalgolems registrado.");
	}
}
