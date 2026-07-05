package com.cmarfil.mortalgolems;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mortal Golems — Main mod entry point.
 *
 * Modifies vanilla Iron Golem behavior so they are no longer immortal.
 * Golems become vulnerable to the environment (fall damage, drowning) and degrade
 * over time, forcing players to maintain them with iron ingots.
 *
 * Mechanics:
 * - Fall damage (like a standard mob)
 * - Drowning underwater
 * - Aging degradation: configurable, defaults to 4 HP/day (25 day lifespan)
 * - Catch-up logic: if a chunk unloads, accumulated damage is applied on reload
 *
 * Configuration: config/mortal_golems.json
 * Command: /mortalgolems [scan|reload]
 *
 * @author cmarfil
 */
public class MortalGolems implements ModInitializer {
	public static final String MOD_ID = "mortal_golems";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// Load configuration
		MortalGolemsConfig config = MortalGolemsConfig.get();
		LOGGER.info("[Mortal Golems] Mod loaded. Iron Golems are now mortal.");
		LOGGER.info("[Mortal Golems] Config: damage/day={}, catch-up={}d, lifespan~{}d",
			config.damagePerDay, config.maxCatchupDays,
			String.format("%.0f", config.estimatedLifespanDays()));

		// Register /mortalgolems command
		CommandRegistrationCallback.EVENT.register(MortalGolemsCommand::register);
		LOGGER.info("[Mortal Golems] Command /mortalgolems registered.");
	}
}
