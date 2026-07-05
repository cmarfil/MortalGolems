package com.cmarfil.mortalgolems.mixin;

import com.cmarfil.mortalgolems.MortalGolemsConfig;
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
 * Mixin sobre IronGolem para los métodos que SÍ sobrescribe:
 * - decreaseAirSupply (ahogamiento)
 * - addAdditionalSaveData / readAdditionalSaveData (persistencia NBT)
 *
 * El tick de degradación está en LivingEntityAgingMixin porque
 * IronGolem no sobrescribe tick() en MC 26.2.
 *
 * @author cmarfil
 */
@Mixin(IronGolem.class)
public abstract class IronGolemMixin {

    @Unique
    private static final String NBT_KEY = "MortalGolems_LastUpdateTime";

    @Unique
    private long mortalGolems$lastUpdateWorldTime = -1L;

    @Unique
    private int mortalGolems$tickCounter = 0;

    // ════════════════════════════════════════════════════════════════════
    // AHOGAMIENTO
    // ════════════════════════════════════════════════════════════════════

    /**
     * IronGolem vanilla devuelve 'air' sin decrementar → nunca se ahoga.
     * Este mixin restaura el decremento estándar (air - 1).
     */
    @Inject(method = "decreaseAirSupply", at = @At("HEAD"), cancellable = true)
    private void mortalGolems$enableDrowning(int air, CallbackInfoReturnable<Integer> cir) {
        if (MortalGolemsConfig.get().enableDrowning) {
            cir.setReturnValue(air - 1);
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // PERSISTENCIA NBT
    // ════════════════════════════════════════════════════════════════════

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void mortalGolems$writeData(ValueOutput output, CallbackInfo ci) {
        output.putLong(NBT_KEY, this.mortalGolems$lastUpdateWorldTime);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void mortalGolems$readData(ValueInput input, CallbackInfo ci) {
        this.mortalGolems$lastUpdateWorldTime = input.getLongOr(NBT_KEY, -1L);
    }

    // ════════════════════════════════════════════════════════════════════
    // ACCESSORS para el mixin de LivingEntity
    // ════════════════════════════════════════════════════════════════════

    @Unique
    public long mortalGolems$getLastUpdateWorldTime() {
        return this.mortalGolems$lastUpdateWorldTime;
    }

    @Unique
    public void mortalGolems$setLastUpdateWorldTime(long time) {
        this.mortalGolems$lastUpdateWorldTime = time;
    }

    @Unique
    public int mortalGolems$getTickCounter() {
        return this.mortalGolems$tickCounter;
    }

    @Unique
    public void mortalGolems$setTickCounter(int count) {
        this.mortalGolems$tickCounter = count;
    }
}
