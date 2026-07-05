package com.cmarfil.mortalgolems;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Static store for each Iron Golem's aging degradation state.
 *
 * Avoids cross-references between mixins (IronGolemMixin and LivingEntityAgingMixin
 * cannot reference each other because they target different classes).
 *
 * Data is synced with NBT via IronGolemMixin (save/load).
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
