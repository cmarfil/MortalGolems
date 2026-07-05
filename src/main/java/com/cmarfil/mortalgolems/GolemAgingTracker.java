package com.cmarfil.mortalgolems;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Almacén estático del estado de degradación de cada Iron Golem.
 *
 * Evita referencias cruzadas entre mixins (IronGolemMixin y LivingEntityAgingMixin
 * no pueden referenciarse mutuamente porque apuntan a clases distintas).
 *
 * Los datos se sincronizan con NBT via IronGolemMixin (save/load).
 *
 * @author cmarfil
 */
public final class GolemAgingTracker {

    // long[0] = lastUpdateWorldTime, long[1] = tickCounter
    private static final Map<UUID, long[]> DATA = new ConcurrentHashMap<>();

    private GolemAgingTracker() {}

    public static long getLastUpdate(UUID id) {
        long[] d = DATA.get(id);
        return d != null ? d[0] : -1L;
    }

    public static void setLastUpdate(UUID id, long time) {
        DATA.computeIfAbsent(id, k -> new long[]{-1L, 0})[0] = time;
    }

    public static int getTickCounter(UUID id) {
        long[] d = DATA.get(id);
        return d != null ? (int) d[1] : 0;
    }

    public static void setTickCounter(UUID id, int count) {
        DATA.computeIfAbsent(id, k -> new long[]{-1L, 0})[1] = count;
    }

    public static void remove(UUID id) {
        DATA.remove(id);
    }
}
