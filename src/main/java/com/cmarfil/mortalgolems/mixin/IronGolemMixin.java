package com.cmarfil.mortalgolems.mixin;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin que modifica el comportamiento de los Iron Golems para hacerlos mortales.
 *
 * Cambios implementados:
 * 1. Daño por caída: se gestiona via data tag override (no mixin), quitando
 *    al iron_golem de la tag "fall_damage_immune".
 * 2. Ahogamiento: el IronGolem vanilla sobrescribe decreaseAirSupply() para
 *    devolver el aire sin decrementar. Este mixin restaura el decremento
 *    estándar (air - 1) para que el golem pierda aire y se ahogue.
 * 3. Degradación temporal: 4 HP/día in-game con catch-up logic.
 *    - Esperanza de vida: 25 días in-game (~8.3 horas reales)
 *    - Curación: lingotes de hierro (comportamiento vanilla)
 *    - Catch-up: máximo 5 días acumulados al recargar chunk
 *
 * @author cmarfil
 */
@Mixin(IronGolem.class)
public abstract class IronGolemMixin {

    // ── Constantes de degradación ──────────────────────────────────────
    /** Ticks por día in-game de Minecraft */
    @Unique
    private static final long TICKS_PER_DAY = 24000L;

    /** Daño genérico por cada día transcurrido (100 HP / 25 días = 4 HP/día) */
    @Unique
    private static final float DAMAGE_PER_DAY = 4.0F;

    /** Máximo de días acumulados para evitar muerte instantánea tras largo offline */
    @Unique
    private static final int MAX_CATCHUP_DAYS = 5;

    /** Intervalo de comprobación en ticks (20 ticks = 1 segundo real) */
    @Unique
    private static final int CHECK_INTERVAL = 20;

    /** Clave NBT para persistir el tiempo de última actualización */
    @Unique
    private static final String NBT_KEY = "MortalGolems_LastUpdateTime";

    // ── Estado persistente ─────────────────────────────────────────────
    /** Tiempo absoluto del mundo en el último tick de degradación procesado */
    @Unique
    private long mortalGolems$lastUpdateWorldTime = -1L;

    /** Contador de ticks para la comprobación periódica */
    @Unique
    private int mortalGolems$tickCounter = 0;

    // ════════════════════════════════════════════════════════════════════
    // AHOGAMIENTO
    // ════════════════════════════════════════════════════════════════════

    /**
     * El IronGolem vanilla sobrescribe decreaseAirSupply(int air) para devolver
     * 'air' sin cambios, haciendo que nunca pierda aire bajo el agua.
     * Este mixin cancela esa inmunidad y aplica el decremento estándar (air - 1).
     */
    @Inject(method = "decreaseAirSupply", at = @At("HEAD"), cancellable = true)
    private void mortalGolems$enableDrowning(int air, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(air - 1);
    }

    // ════════════════════════════════════════════════════════════════════
    // PERSISTENCIA NBT (ValueOutput / ValueInput en MC 26.2)
    // ════════════════════════════════════════════════════════════════════

    /**
     * Persiste el tiempo de última actualización al guardar el golem.
     */
    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void mortalGolems$writeData(ValueOutput output, CallbackInfo ci) {
        output.putLong(NBT_KEY, this.mortalGolems$lastUpdateWorldTime);
    }

    /**
     * Recupera el tiempo de última actualización al cargar el golem.
     */
    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void mortalGolems$readData(ValueInput input, CallbackInfo ci) {
        this.mortalGolems$lastUpdateWorldTime = input.getLongOr(NBT_KEY, -1L);
    }

    // ════════════════════════════════════════════════════════════════════
    // DEGRADACIÓN POR VEJEZ (CATCH-UP LOGIC)
    // ════════════════════════════════════════════════════════════════════

    /**
     * Sistema de degradación temporal con catch-up logic.
     *
     * Se ejecuta cada 20 ticks (1 segundo real). Calcula cuántos días in-game
     * han pasado desde la última actualización y aplica el daño acumulado,
     * con un tope de 5 días para evitar muerte instantánea tras largos periodos
     * con el chunk descargado.
     */
    @Inject(method = "tick", at = @At("TAIL"))
    private void mortalGolems$agingTick(CallbackInfo ci) {
        IronGolem self = (IronGolem) (Object) this;

        // Solo procesar en el servidor
        if (self.level().isClientSide()) {
            return;
        }

        // Inicializar lastUpdateWorldTime si es un golem nuevo o migrado
        if (this.mortalGolems$lastUpdateWorldTime < 0) {
            this.mortalGolems$lastUpdateWorldTime = self.level().getGameTime();
            return;
        }

        // Comprobación cada CHECK_INTERVAL ticks (1 segundo)
        this.mortalGolems$tickCounter++;
        if (this.mortalGolems$tickCounter < CHECK_INTERVAL) {
            return;
        }
        this.mortalGolems$tickCounter = 0;

        // Calcular tiempo transcurrido
        long currentTime = self.level().getGameTime();
        long deltaTicks = currentTime - this.mortalGolems$lastUpdateWorldTime;

        // Calcular días completos transcurridos
        int missedDays = (int) (deltaTicks / TICKS_PER_DAY);

        if (missedDays >= 1) {
            // Limitar a MAX_CATCHUP_DAYS para evitar muerte instantánea
            int effectiveDays = Math.min(missedDays, MAX_CATCHUP_DAYS);

            // Aplicar daño por degradación
            float damage = effectiveDays * DAMAGE_PER_DAY;
            self.hurt(self.damageSources().generic(), damage);

            // Efecto visual: partículas de bloque de hierro rompiéndose
            if (self.level() instanceof ServerLevel serverLevel) {
                BlockParticleOption particleData = new BlockParticleOption(
                        ParticleTypes.BLOCK, Blocks.IRON_BLOCK.defaultBlockState());

                for (int i = 0; i < effectiveDays * 5; i++) {
                    double offsetX = (self.getRandom().nextDouble() - 0.5) * self.getBbWidth();
                    double offsetY = self.getRandom().nextDouble() * self.getBbHeight();
                    double offsetZ = (self.getRandom().nextDouble() - 0.5) * self.getBbWidth();

                    serverLevel.sendParticles(
                            particleData,
                            self.getX() + offsetX,
                            self.getY() + offsetY,
                            self.getZ() + offsetZ,
                            3,    // count
                            0.1,  // deltaX
                            0.1,  // deltaY
                            0.1,  // deltaZ
                            0.05  // speed
                    );
                }
            }

            // Actualizar tiempo: sumar solo los días procesados (conserva resto)
            this.mortalGolems$lastUpdateWorldTime += (long) effectiveDays * TICKS_PER_DAY;
        }
    }
}
