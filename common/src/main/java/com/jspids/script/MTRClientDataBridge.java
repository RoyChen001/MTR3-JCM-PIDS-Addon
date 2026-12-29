package com.jspids.script;

import mtr.client.ClientCache;
import mtr.client.ClientData;
import mtr.data.Depot;
import mtr.data.Platform;
import mtr.data.Route;
import mtr.data.ScheduleEntry;
import mtr.data.Siding;
import mtr.data.Station;
import mtr.data.TrainClient;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

/**
 * Compatibility bridge bound as global {@code MTRClientData}.
 *
 * <p>Exposes MTR 3 static fields ({@code STATIONS}, {@code PLATFORMS}, {@code ROUTES}, etc.) AND
 * an MTR 4-shaped {@link #getInstance()} view so packs written for either generation run cleanly
 * — including in headless verification where {@code ClientData} cannot be initialized.</p>
 */
public final class MTRClientDataBridge {

    public static final Set<Station> STATIONS = safeSet(() -> ClientData.STATIONS);
    public static final Set<Platform> PLATFORMS = safeSet(() -> ClientData.PLATFORMS);
    public static final Set<Route> ROUTES = safeSet(() -> ClientData.ROUTES);
    public static final Set<Depot> DEPOTS = safeSet(() -> ClientData.DEPOTS);
    public static final Set<Siding> SIDINGS = safeSet(() -> ClientData.SIDINGS);
    public static final ClientCache DATA_CACHE = safeObj(() -> ClientData.DATA_CACHE);
    public static final Map<Long, Set<ScheduleEntry>> SCHEDULES_FOR_PLATFORM = safeMap(() -> ClientData.SCHEDULES_FOR_PLATFORM);
    public static final Set<TrainClient> TRAINS = safeSet(() -> ClientData.TRAINS);

    private static final Instance INSTANCE = new Instance();

    private MTRClientDataBridge() {
    }

    public static Instance getInstance() {
        return INSTANCE;
    }

    public static final class Instance {
        public final Collection<Station> stations = STATIONS;
        public final Collection<Platform> platforms = PLATFORMS;
        public final Collection<Route> routes = ROUTES;
        public final Collection<Route> simplifiedRoutes = ROUTES;
        public final Collection<TrainClient> vehicles = TRAINS;
        public final Map<Long, Station> stationIdMap = safeMap(() -> DATA_CACHE == null ? null : DATA_CACHE.stationIdMap);
        public final Map<Long, Platform> platformIdMap = safeMap(() -> DATA_CACHE == null ? null : DATA_CACHE.platformIdMap);
        public final Map<Long, Route> simplifiedRouteIdMap = safeMap(() -> DATA_CACHE == null ? null : DATA_CACHE.routeIdMap);
    }

    @FunctionalInterface
    private interface SupplierSafe<T> {
        T get() throws Throwable;
    }

    private static <T> T safeObj(SupplierSafe<T> supplier) {
        try {
            return supplier.get();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static <T> Set<T> safeSet(SupplierSafe<Set<T>> supplier) {
        try {
            final Set<T> value = supplier.get();
            return value == null ? Collections.emptySet() : value;
        } catch (Throwable ignored) {
            return Collections.emptySet();
        }
    }

    private static <K, V> Map<K, V> safeMap(SupplierSafe<Map<K, V>> supplier) {
        try {
            final Map<K, V> value = supplier.get();
            return value == null ? Collections.emptyMap() : value;
        } catch (Throwable ignored) {
            return Collections.emptyMap();
        }
    }
}
