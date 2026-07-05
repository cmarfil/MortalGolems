package com.cmarfil.mortalgolems;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Comando /mortalgolems — diagnóstico y verificación del mod.
 *
 * Subcomandos:
 *   /mortalgolems          → Muestra estado general del mod y config activa
 *   /mortalgolems scan     → Escanea golems cercanos (radio 50 bloques) y muestra su estado
 *   /mortalgolems reload   → Recarga la config desde el archivo JSON
 *
 * @author cmarfil
 */
public class MortalGolemsCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher,
                                CommandBuildContext context,
                                Commands.CommandSelection selection) {

        dispatcher.register(
            Commands.literal("mortalgolems")
                .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                .executes(MortalGolemsCommand::showStatus)
                .then(Commands.literal("scan")
                    .executes(MortalGolemsCommand::scanGolems))
                .then(Commands.literal("reload")
                    .executes(MortalGolemsCommand::reloadConfig))
        );
    }

    /**
     * /mortalgolems — Muestra estado del mod y configuración activa.
     */
    private static int showStatus(CommandContext<CommandSourceStack> ctx) {
        MortalGolemsConfig config = MortalGolemsConfig.get();
        CommandSourceStack source = ctx.getSource();

        source.sendSuccess(() -> Component.literal("§6§l══ Mortal Golems v1.0.0 ══"), false);
        source.sendSuccess(() -> Component.literal("§7Mod cargado y activo ✔"), false);
        source.sendSuccess(() -> Component.literal(""), false);
        source.sendSuccess(() -> Component.literal("§eConfiguración activa:"), false);
        source.sendSuccess(() -> Component.literal(
            String.format("  §7Daño por día: §f%.1f HP", config.damagePerDay)), false);
        source.sendSuccess(() -> Component.literal(
            String.format("  §7Catch-up máximo: §f%d días", config.maxCatchupDays)), false);
        source.sendSuccess(() -> Component.literal(
            String.format("  §7Esperanza de vida: §f%.0f días in-game", config.estimatedLifespanDays())), false);
        source.sendSuccess(() -> Component.literal(
            String.format("  §7Daño por caída: %s", config.enableFallDamage ? "§a✔ Activado" : "§c✘ Desactivado")), false);
        source.sendSuccess(() -> Component.literal(
            String.format("  §7Ahogamiento: %s", config.enableDrowning ? "§a✔ Activado" : "§c✘ Desactivado")), false);
        source.sendSuccess(() -> Component.literal(
            String.format("  §7Degradación: %s", config.enableAging ? "§a✔ Activado" : "§c✘ Desactivado")), false);
        source.sendSuccess(() -> Component.literal("§7Usa §f/mortalgolems scan §7para ver golems cercanos."), false);

        return 1;
    }

    /**
     * /mortalgolems scan — Escanea Iron Golems en un radio de 50 bloques.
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
                "§6[Mortal Golems] §7No se encontraron Iron Golems en un radio de 50 bloques."), false);
            return 0;
        }

        MortalGolemsConfig config = MortalGolemsConfig.get();
        source.sendSuccess(() -> Component.literal(
            String.format("§6[Mortal Golems] §7Encontrados §f%d §7Iron Golem(s) cercanos:", golems.size())), false);

        for (int i = 0; i < golems.size(); i++) {
            IronGolem golem = golems.get(i);
            float health = golem.getHealth();
            float maxHealth = golem.getMaxHealth();
            float daysLeft = config.damagePerDay > 0 ? health / config.damagePerDay : Float.POSITIVE_INFINITY;
            String crackState = getCrackState(health, maxHealth);

            int idx = i + 1;
            source.sendSuccess(() -> Component.literal(
                String.format("  §7#%d §f%.0f§7/§f%.0f HP §8| §7~%.1f días restantes §8| %s §8| §7Pos: %.0f, %.0f, %.0f",
                    idx, health, maxHealth, daysLeft, crackState,
                    golem.getX(), golem.getY(), golem.getZ())), false);
        }

        return golems.size();
    }

    /**
     * /mortalgolems reload — Recarga la configuración desde el JSON.
     */
    private static int reloadConfig(CommandContext<CommandSourceStack> ctx) {
        // Forzar recarga
        MortalGolemsConfig.reload();
        MortalGolemsConfig config = MortalGolemsConfig.get();
        ctx.getSource().sendSuccess(() -> Component.literal(
            String.format("§6[Mortal Golems] §aConfig recargada. §7Daño/día: %.1f, Catch-up: %d días",
                config.damagePerDay, config.maxCatchupDays)), false);
        return 1;
    }

    /**
     * Devuelve el estado de grietas del golem como texto con color.
     */
    private static String getCrackState(float health, float maxHealth) {
        float ratio = health / maxHealth;
        if (ratio > 0.75f) return "§aSin grietas";
        if (ratio > 0.50f) return "§eGrietas leves";
        if (ratio > 0.25f) return "§6Grietas moderadas";
        return "§cMuy dañado";
    }
}
