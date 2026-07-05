package com.cmarfil.mortalgolems;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Command /mortalgolems — diagnostics and mod verification.
 *
 * Subcommands:
 *   /mortalgolems          → Shows general mod status and active config
 *   /mortalgolems scan     → Scans nearby golems (50 block radius) and shows their status
 *   /mortalgolems reload   → Reloads config from JSON file
 *
 * @author cmarfil
 */
public class MortalGolemsCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher,
                                CommandBuildContext context,
                                Commands.CommandSelection selection) {

        dispatcher.register(
            Commands.literal("mortalgolems")
                .executes(MortalGolemsCommand::showStatus)
                .then(Commands.literal("scan")
                    .executes(MortalGolemsCommand::scanGolems))
                .then(Commands.literal("reload")
                    .executes(MortalGolemsCommand::reloadConfig))
        );
    }

    /**
     * /mortalgolems — Shows mod status and active configuration.
     */
    private static int showStatus(CommandContext<CommandSourceStack> ctx) {
        MortalGolemsConfig config = MortalGolemsConfig.get();
        CommandSourceStack source = ctx.getSource();

        source.sendSuccess(() -> Component.literal("§6§l══ Mortal Golems v1.0.0 ══"), false);
        source.sendSuccess(() -> Component.literal("§7Mod loaded and active ✔"), false);
        source.sendSuccess(() -> Component.literal(""), false);
        source.sendSuccess(() -> Component.literal("§eActive configuration:"), false);
        source.sendSuccess(() -> Component.literal(
            String.format("  §7Damage per day: §f%.1f HP", config.damagePerDay)), false);
        source.sendSuccess(() -> Component.literal(
            String.format("  §7Max catch-up: §f%d days", config.maxCatchupDays)), false);
        source.sendSuccess(() -> Component.literal(
            String.format("  §7Life expectancy: §f%.0f in-game days", config.estimatedLifespanDays())), false);
        source.sendSuccess(() -> Component.literal(
            String.format("  §7Fall damage: %s", config.enableFallDamage ? "§a✔ Enabled" : "§c✘ Disabled")), false);
        source.sendSuccess(() -> Component.literal(
            String.format("  §7Drowning: %s", config.enableDrowning ? "§a✔ Enabled" : "§c✘ Disabled")), false);
        source.sendSuccess(() -> Component.literal(
            String.format("  §7Aging: %s", config.enableAging ? "§a✔ Enabled" : "§c✘ Disabled")), false);
        source.sendSuccess(() -> Component.literal("§7Use §f/mortalgolems scan §7to see nearby golems."), false);

        return 1;
    }

    /**
     * /mortalgolems scan — Scans Iron Golems within a 50 block radius.
     */
    private static int scanGolems(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        Vec3 pos = source.getPosition();
        double radius = 50.0;

        AABB area = new AABB(
            pos.x - radius, pos.y - radius, pos.z - radius,
            pos.x + radius, pos.y + radius, pos.z + radius
        );

        List<IronGolem> golems = level.getEntitiesOfClass(IronGolem.class, area);

        if (golems.isEmpty()) {
            source.sendSuccess(() -> Component.literal(
                "§6[Mortal Golems] §7No Iron Golems found within 50 blocks."), false);
            return 0;
        }

        MortalGolemsConfig config = MortalGolemsConfig.get();
        source.sendSuccess(() -> Component.literal(
            String.format("§6[Mortal Golems] §7Found §f%d §7Iron Golem(s) nearby:", golems.size())), false);

        for (int i = 0; i < golems.size(); i++) {
            IronGolem golem = golems.get(i);
            float health = golem.getHealth();
            float maxHealth = golem.getMaxHealth();
            float daysLeft = config.damagePerDay > 0 ? health / config.damagePerDay : Float.POSITIVE_INFINITY;
            String crackState = getCrackState(health, maxHealth);

            int idx = i + 1;
            source.sendSuccess(() -> Component.literal(
                String.format("  §7#%d §f%.0f§7/§f%.0f HP §8| §7~%.1f days left §8| %s §8| §7Pos: %.0f, %.0f, %.0f",
                    idx, health, maxHealth, daysLeft, crackState,
                    golem.getX(), golem.getY(), golem.getZ())), false);
        }

        return golems.size();
    }

    /**
     * /mortalgolems reload — Reloads configuration from JSON.
     */
    private static int reloadConfig(CommandContext<CommandSourceStack> ctx) {
        MortalGolemsConfig.reload();
        MortalGolemsConfig config = MortalGolemsConfig.get();
        ctx.getSource().sendSuccess(() -> Component.literal(
            String.format("§6[Mortal Golems] §aConfig reloaded. §7Damage/day: %.1f, Catch-up: %d days",
                config.damagePerDay, config.maxCatchupDays)), false);
        return 1;
    }

    /**
     * Returns the golem's crack state as colored text.
     */
    private static String getCrackState(float health, float maxHealth) {
        float ratio = health / maxHealth;
        if (ratio > 0.75f) return "§aNo cracks";
        if (ratio > 0.50f) return "§eMinor cracks";
        if (ratio > 0.25f) return "§6Moderate cracks";
        return "§cHeavily damaged";
    }
}
