package com.cmarfil.mortalgolems.mixin;

import com.cmarfil.mortalgolems.MortalGolemsConfig;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin sobre LivingEntity para la lógica de degradación por vejez.
 *
 * Necesario porque IronGolem no sobrescribe tick() en MC 26.2,
 * así que no podemos inyectar tick() directamente en IronGolem.
 * Usamos instanceof para filtrar solo Iron Golems.
 *
 * @author cmarfil
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityAgingMixin {

    private static final long TICKS_PER_DAY = 24000L;

    @Inject(method = "tick", at = @At("TAIL"))
    private void mortalGolems$agingTick(CallbackInfo ci) {
        // Solo procesar Iron Golems
        if (!((Object) this instanceof IronGolem self)) {
            return;
        }

        MortalGolemsConfig config = MortalGolemsConfig.get();

        // Si la degradación está desactivada, no hacer nada
        if (!config.enableAging) {
            return;
        }

        // Solo procesar en el servidor
        if (self.level().isClientSide()) {
            return;
        }

        // Acceder al estado del IronGolemMixin
        IronGolemMixin golemData = (IronGolemMixin) (Object) self;

        // Inicializar lastUpdateWorldTime si es un golem nuevo o migrado
        if (golemData.mortalGolems$getLastUpdateWorldTime() < 0) {
            golemData.mortalGolems$setLastUpdateWorldTime(self.level().getGameTime());
            return;
        }

        // Comprobación cada N ticks (configurable)
        int counter = golemData.mortalGolems$getTickCounter() + 1;
        if (counter < config.checkIntervalTicks) {
            golemData.mortalGolems$setTickCounter(counter);
            return;
        }
        golemData.mortalGolems$setTickCounter(0);

        // Calcular tiempo transcurrido
        long currentTime = self.level().getGameTime();
        long deltaTicks = currentTime - golemData.mortalGolems$getLastUpdateWorldTime();

        // Calcular días completos transcurridos
        int missedDays = (int) (deltaTicks / TICKS_PER_DAY);

        if (missedDays >= 1) {
            // Limitar catch-up (configurable)
            int effectiveDays = Math.min(missedDays, config.maxCatchupDays);

            // Aplicar daño por degradación (configurable)
            float damage = effectiveDays * config.damagePerDay;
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
                            3, 0.1, 0.1, 0.1, 0.05
                    );
                }
            }

            // Actualizar tiempo: sumar solo los días procesados (conserva resto)
            golemData.mortalGolems$setLastUpdateWorldTime(
                golemData.mortalGolems$getLastUpdateWorldTime() + (long) effectiveDays * TICKS_PER_DAY
            );
        }
    }
}
