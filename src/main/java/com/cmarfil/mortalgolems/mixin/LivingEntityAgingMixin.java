package com.cmarfil.mortalgolems.mixin;

import com.cmarfil.mortalgolems.GolemAgingTracker;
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

import java.util.UUID;

/**
 * Mixin sobre LivingEntity para la degradación temporal de Iron Golems.
 *
 * Necesario porque IronGolem no sobrescribe tick() en MC 26.2.
 * Usa GolemAgingTracker (static map) para el estado — sin referencias
 * cruzadas a otros mixins.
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

        if (!config.enableAging) {
            return;
        }

        if (self.level().isClientSide()) {
            return;
        }

        UUID id = self.getUUID();

        // Inicializar si es un golem nuevo
        long lastUpdate = GolemAgingTracker.getLastUpdate(id);
        if (lastUpdate < 0) {
            GolemAgingTracker.setLastUpdate(id, self.level().getGameTime());
            return;
        }

        // Check cada N ticks (configurable)
        int counter = GolemAgingTracker.getTickCounter(id) + 1;
        if (counter < config.checkIntervalTicks) {
            GolemAgingTracker.setTickCounter(id, counter);
            return;
        }
        GolemAgingTracker.setTickCounter(id, 0);

        // Calcular días transcurridos
        long currentTime = self.level().getGameTime();
        long deltaTicks = currentTime - lastUpdate;
        int missedDays = (int) (deltaTicks / TICKS_PER_DAY);

        if (missedDays >= 1) {
            int effectiveDays = Math.min(missedDays, config.maxCatchupDays);
            float damage = effectiveDays * config.damagePerDay;
            self.hurt(self.damageSources().generic(), damage);

            // Partículas de hierro rompiéndose
            if (self.level() instanceof ServerLevel serverLevel) {
                BlockParticleOption particleData = new BlockParticleOption(
                        ParticleTypes.BLOCK, Blocks.IRON_BLOCK.defaultBlockState());

                for (int i = 0; i < effectiveDays * 5; i++) {
                    double ox = (self.getRandom().nextDouble() - 0.5) * self.getBbWidth();
                    double oy = self.getRandom().nextDouble() * self.getBbHeight();
                    double oz = (self.getRandom().nextDouble() - 0.5) * self.getBbWidth();

                    serverLevel.sendParticles(particleData,
                            self.getX() + ox, self.getY() + oy, self.getZ() + oz,
                            3, 0.1, 0.1, 0.1, 0.05);
                }
            }

            GolemAgingTracker.setLastUpdate(id, lastUpdate + (long) effectiveDays * TICKS_PER_DAY);
        }
    }
}
