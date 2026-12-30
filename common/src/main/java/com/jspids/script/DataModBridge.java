package com.jspids.script;

/**
 * Zero-processing loader-aware class locator exposing {@code StationData} ({@code StationDataJsApi})
 * and {@code LineData} ({@code LineDataJsApi}) directly to Rhino resource pack scripts.
 *
 * <p>YJCM-PIDS-Addon does not read, cache, or transform any station/line data itself; resource pack
 * scripts call the read-only APIs directly.</p>
 */
public final class DataModBridge {

    private static volatile boolean resolved = false;
    private static volatile Class<?> stationDataCls;
    private static volatile Class<?> lineDataCls;

    private DataModBridge() {
    }

    public static Class<?> stationDataClass() {
        ensureResolved();
        return stationDataCls != null ? stationDataCls : UnavailableApi.class;
    }

    public static Class<?> lineDataClass() {
        ensureResolved();
        return lineDataCls != null ? lineDataCls : UnavailableApi.class;
    }

    private static void ensureResolved() {
        if (resolved) {
            return;
        }
        synchronized (DataModBridge.class) {
            if (resolved) {
                return;
            }
            stationDataCls = findClass("com.stationdata.api.StationDataJsApi");
            lineDataCls = findClass("com.stationdata.api.LineDataJsApi");
            resolved = true;
        }
    }

    private static Class<?> findClass(String baseName) {
        for (String prefix : loaderPrefixes()) {
            try {
                return Class.forName(prefix + baseName);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static String[] loaderPrefixes() {
        final String self = DataModBridge.class.getName();
        if (self.startsWith("forge.")) {
            return new String[]{"forge.", ""};
        }
        if (self.startsWith("fabric.")) {
            return new String[]{"fabric.", ""};
        }
        return new String[]{"", "forge.", "fabric."};
    }

    /** Minimal stub exposed when MTR3-Line-and-Station-Data is not installed. */
    public static final class UnavailableApi {
        private UnavailableApi() {
        }

        public static boolean isAvailable() {
            return false;
        }

        public static long version() {
            return 0L;
        }
    }
}
