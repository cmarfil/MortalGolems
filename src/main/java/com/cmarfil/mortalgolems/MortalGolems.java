package com.cmarfil.mortalgolems;

import net.fabricmc.api.ModInitializer;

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
 * - Degradación por vejez: 4 HP/día, esperanza de vida de 25 días in-game
 * - Catch-up logic: si un chunk se descarga, el daño acumulado se aplica al recargar (máx. 5 días)
 *
 * @author cmarfil
 */
public class MortalGolems implements ModInitializer {
	public static final String MOD_ID = "mortal_golems";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("[Mortal Golems] Mod cargado. Los Iron Golems ahora son mortales.");
	}
}
