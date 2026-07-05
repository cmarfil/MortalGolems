package com.cmarfil.mortalgolems.mixin;

import com.cmarfil.mortalgolems.GolemAgingTracker;
import com.cmarfil.mortalgolems.MortalGolemsConfig;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin on IronGolem for:
 * - Drowning (decreaseAirSupply)
 * - NBT persistence of aging state (save/load)
 *
 * @author cmarfil
 */
@Mixin(IronGolem.class)
public abstract class IronGolemMixin {

    @Unique
    private static final String NBT_KEY = "MortalGolems_LastUpdateTime";

    // ════════════════════════════════════════════════════════════════════
    // DROWNING
    // ════════════════════════════════════════════════════════════════════

    @Inject(method = "decreaseAirSupply", at = @At("HEAD"), cancellable = true)
    private void mortalGolems$enableDrowning(int air, CallbackInfoReturnable<Integer> cir) {
        if (MortalGolemsConfig.get().enableDrowning) {
            cir.setReturnValue(air - 1);
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // NBT PERSISTENCE
    // ════════════════════════════════════════════════════════════════════

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void mortalGolems$writeData(ValueOutput output, CallbackInfo ci) {
        IronGolem self = (IronGolem) (Object) this;
        long lastUpdate = GolemAgingTracker.getLastUpdate(self.getUUID());
        output.putLong(NBT_KEY, lastUpdate);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void mortalGolems$readData(ValueInput input, CallbackInfo ci) {
        IronGolem self = (IronGolem) (Object) this;
        long lastUpdate = input.getLongOr(NBT_KEY, -1L);
        GolemAgingTracker.setLastUpdate(self.getUUID(), lastUpdate);
    }
}
