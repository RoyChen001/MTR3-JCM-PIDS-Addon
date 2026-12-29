package com.jspids.script;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bridge exposing {@code StationData} (optional or Forgix-merged across Fabric/Forge) to
 * YJCM-PIDS-Addon Java code and Rhino scripts as global {@code StationData}.
 *
 * <p>Resolves {@code StationDataApi} across standalone ({@code com.stationdata.api.StationDataApi})
 * and Forgix-relocated ({@code fabric.com.stationdata.api.*}, {@code forge.com.stationdata.api.*})
 * class names automatically, returning immutable snapshot DTOs owned by {@code com.jspids.script}
 * so they always pass {@link ScriptClassShutter} on every loader.</p>
 */
public final class StationDataScriptBridge {

    private static final String[] API_CANDIDATES = {
            "com.stationdata.api.StationDataApi",
            "fabric.com.stationdata.api.StationDataApi",
            "forge.com.stationdata.api.StationDataApi"
    };

    private static volatile boolean probed = false;
    private static volatile Class<?> apiClass;
    private static volatile Method mVersion;
    private static volatile Method mStation;
    private static volatile Method mLine;
    private static volatile Method mLineForRoute;
    private static volatile Method mNumbering;
    private static volatile Method mNumberingForRoute;
    private static volatile Method mInterchangeStations;
    private static volatile Method mAllStations;
    private static volatile Method mAllLines;

    private StationDataScriptBridge() {
    }

    /** Re-probes classpath (primarily for headless verification checks). */
    public static void resetProbeForTesting() {
        probed = false;
        apiClass = null;
    }

    private static boolean ensureBound() {
        if (probed) {
            return apiClass != null;
        }
        synchronized (StationDataScriptBridge.class) {
            if (probed) {
                return apiClass != null;
            }
            for (String candidate : API_CANDIDATES) {
                try {
                    final Class<?> cls = Class.forName(candidate);
                    mVersion = cls.getMethod("snapshotVersion");
                    mStation = cls.getMethod("station", long.class);
                    mLine = cls.getMethod("line", String.class);
                    mLineForRoute = cls.getMethod("lineForRoute", long.class);
                    mNumbering = cls.getMethod("numbering", long.class, String.class);
                    mNumberingForRoute = cls.getMethod("numberingForRoute", long.class, long.class);
                    mInterchangeStations = cls.getMethod("interchangeStations", long.class);
                    mAllStations = cls.getMethod("allStations");
                    mAllLines = cls.getMethod("allLines");
                    apiClass = cls;
                    break;
                } catch (Throwable ignored) {
                }
            }
            probed = true;
            return apiClass != null;
        }
    }

    // ------------------------------------------------------------------
    // Public JS-facing static API (exposed as global `StationData`)
    // ------------------------------------------------------------------

    public static boolean isAvailable() {
        return ensureBound();
    }

    public static long version() {
        if (!ensureBound()) return 0L;
        try {
            return ((Number) mVersion.invoke(null)).longValue();
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    public static StationExt station(long stationId) {
        if (!ensureBound() || stationId == 0L) return null;
        try {
            return wrapStation(mStation.invoke(null, stationId));
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static LineExt line(String lineKey) {
        if (!ensureBound() || isDefaultKey(lineKey)) return null;
        try {
            return wrapLine(mLine.invoke(null, lineKey));
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static LineExt lineForRoute(long routeId) {
        if (!ensureBound() || routeId == 0L) return null;
        try {
            return wrapLine(mLineForRoute.invoke(null, routeId));
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Strictly returns null for null, blank, or "default". */
    public static NumberingExt numbering(long stationId, String lineKey) {
        if (!ensureBound() || stationId == 0L || isDefaultKey(lineKey)) return null;
        try {
            return wrapNumbering(mNumbering.invoke(null, stationId, lineKey));
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static NumberingExt numberingForRoute(long stationId, long routeId) {
        if (!ensureBound() || stationId == 0L || routeId == 0L) return null;
        try {
            return wrapNumbering(mNumberingForRoute.invoke(null, stationId, routeId));
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static StationExt[] interchangeStations(long stationId) {
        if (!ensureBound() || stationId == 0L) return new StationExt[0];
        try {
            return wrapStationList(mInterchangeStations.invoke(null, stationId));
        } catch (Throwable ignored) {
            return new StationExt[0];
        }
    }

    public static StationExt[] allStations() {
        if (!ensureBound()) return new StationExt[0];
        try {
            return wrapStationList(mAllStations.invoke(null));
        } catch (Throwable ignored) {
            return new StationExt[0];
        }
    }

    public static LineExt[] allLines() {
        if (!ensureBound()) return new LineExt[0];
        try {
            final Object listObj = mAllLines.invoke(null);
            if (!(listObj instanceof List<?> list)) return new LineExt[0];
            final List<LineExt> out = new ArrayList<>(list.size());
            for (Object item : list) {
                final LineExt wrapped = wrapLine(item);
                if (wrapped != null) out.add(wrapped);
            }
            return out.toArray(new LineExt[0]);
        } catch (Throwable ignored) {
            return new LineExt[0];
        }
    }

    static boolean isDefaultKey(String key) {
        return key == null || key.isBlank() || "default".equalsIgnoreCase(key.trim());
    }

    // ------------------------------------------------------------------
    // Immutable DTOs owned by com.jspids.script
    // ------------------------------------------------------------------

    public static final class AreaExt {
        public final int minX;
        public final int minZ;
        public final int maxX;
        public final int maxZ;

        AreaExt(int minX, int minZ, int maxX, int maxZ) {
            this.minX = minX;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxZ = maxZ;
        }

        public int minX() { return minX; }
        public int minZ() { return minZ; }
        public int maxX() { return maxX; }
        public int maxZ() { return maxZ; }
        public boolean contains(int x, int z) { return x >= minX && x <= maxX && z >= minZ && z <= maxZ; }
    }

    public static final class NumberingExt {
        public final String lineKey;
        public final String numbering;
        public final String prefix;
        public final String number;
        public final String compact;
        public final String shape;
        public final String ringColor;
        public final String bgColor;
        public final String textColor;

        NumberingExt(String lineKey, String numbering, String prefix, String number, String compact,
                     String shape, String ringColor, String bgColor, String textColor) {
            this.lineKey = safe(lineKey);
            this.numbering = safe(numbering);
            this.prefix = safe(prefix);
            this.number = safe(number);
            this.compact = safe(compact);
            this.shape = safe(shape);
            this.ringColor = safe(ringColor);
            this.bgColor = safe(bgColor);
            this.textColor = safe(textColor);
        }

        public String lineKey() { return lineKey; }
        public String numbering() { return numbering; }
        public String prefix() { return prefix; }
        public String number() { return number; }
        public String compact() { return compact; }
        public String shape() { return shape; }
        public String ringColor() { return ringColor; }
        public String bgColor() { return bgColor; }
        public String textColor() { return textColor; }

        @Override
        public String toString() { return numbering; }
    }

    public static final class LineExt {
        public final String lineKey;
        public final String symbol;
        public final String ja;
        public final String en;
        public final String zh;
        public final String ko;
        public final String ruby;
        public final String shape;
        public final String ringColor;
        public final String bgColor;
        public final String textColor;

        LineExt(String lineKey, String symbol, String ja, String en, String zh, String ko, String ruby,
                String shape, String ringColor, String bgColor, String textColor) {
            this.lineKey = safe(lineKey);
            this.symbol = safe(symbol);
            this.ja = safe(ja);
            this.en = safe(en);
            this.zh = safe(zh);
            this.ko = safe(ko);
            this.ruby = safe(ruby);
            this.shape = safe(shape);
            this.ringColor = safe(ringColor);
            this.bgColor = safe(bgColor);
            this.textColor = safe(textColor);
        }

        public String lineKey() { return lineKey; }
        public String symbol() { return symbol; }
        public String ja() { return ja; }
        public String en() { return en; }
        public String zh() { return zh; }
        public String ko() { return ko; }
        public String ruby() { return ruby; }
        public String shape() { return shape; }
        public String ringColor() { return ringColor; }
        public String bgColor() { return bgColor; }
        public String textColor() { return textColor; }
    }

    public static final class StationExt {
        public final long stationId;
        public final String ja;
        public final String en;
        public final String zh;
        public final String ko;
        public final String ruby;
        public final String mtrBilingual;
        public final String interchangeGroup;
        private final List<AreaExt> areas;
        private final Map<String, NumberingExt> numberings;

        StationExt(long stationId, String ja, String en, String zh, String ko, String ruby,
                   String mtrBilingual, String interchangeGroup,
                   List<AreaExt> areas, Map<String, NumberingExt> numberings) {
            this.stationId = stationId;
            this.ja = safe(ja);
            this.en = safe(en);
            this.zh = safe(zh);
            this.ko = safe(ko);
            this.ruby = safe(ruby);
            this.mtrBilingual = safe(mtrBilingual);
            this.interchangeGroup = safe(interchangeGroup);
            this.areas = Collections.unmodifiableList(areas);
            this.numberings = Collections.unmodifiableMap(numberings);
        }

        public long stationId() { return stationId; }
        public String ja() { return ja; }
        public String en() { return en; }
        public String zh() { return zh; }
        public String ko() { return ko; }
        public String ruby() { return ruby; }
        public String mtrBilingual() { return mtrBilingual; }
        public String interchangeGroup() { return interchangeGroup; }

        public String nameForLang(int langIndex) {
            return switch (langIndex) {
                case 1 -> !en.isEmpty() ? en : ja;
                case 2 -> !zh.isEmpty() ? zh : (!ja.isEmpty() ? ja : en);
                case 3 -> !ko.isEmpty() ? ko : (!en.isEmpty() ? en : ja);
                default -> !ja.isEmpty() ? ja : en;
            };
        }

        /** Always returns null for null, blank, or "default". */
        public NumberingExt numbering(String lineKey) {
            if (isDefaultKey(lineKey)) {
                return null;
            }
            final String trimmed = lineKey.trim();
            final NumberingExt exact = numberings.get(trimmed);
            if (exact != null) return exact;
            for (Map.Entry<String, NumberingExt> e : numberings.entrySet()) {
                if (e.getKey().equalsIgnoreCase(trimmed)) return e.getValue();
            }
            return null;
        }

        public NumberingExt[] allNumberings() {
            return numberings.values().toArray(new NumberingExt[0]);
        }

        public AreaExt[] allAreas() {
            return areas.toArray(new AreaExt[0]);
        }
    }

    // ------------------------------------------------------------------
    // Reflection wrappers
    // ------------------------------------------------------------------

    private static StationExt[] wrapStationList(Object listObj) {
        if (!(listObj instanceof List<?> list)) return new StationExt[0];
        final List<StationExt> out = new ArrayList<>(list.size());
        for (Object item : list) {
            final StationExt wrapped = wrapStation(item);
            if (wrapped != null) out.add(wrapped);
        }
        return out.toArray(new StationExt[0]);
    }

    private static StationExt wrapStation(Object raw) {
        if (raw == null) return null;
        try {
            final long id = invokeLong(raw, "stationId");
            final String ja = invokeString(raw, "ja");
            final String en = invokeString(raw, "en");
            final String zh = invokeString(raw, "zh");
            final String ko = invokeString(raw, "ko");
            final String ruby = invokeString(raw, "ruby");
            final String mtrBi = invokeString(raw, "mtrBilingual");
            final String group = invokeString(raw, "interchangeGroup");

            final List<AreaExt> areas = new ArrayList<>();
            final Object rawAreas = raw.getClass().getMethod("allAreas").invoke(raw);
            if (rawAreas != null && rawAreas.getClass().isArray()) {
                final int len = Array.getLength(rawAreas);
                for (int i = 0; i < len; i++) {
                    final Object a = Array.get(rawAreas, i);
                    if (a != null) {
                        areas.add(new AreaExt(
                                invokeInt(a, "minX"), invokeInt(a, "minZ"),
                                invokeInt(a, "maxX"), invokeInt(a, "maxZ")));
                    }
                }
            }

            final Map<String, NumberingExt> nums = new LinkedHashMap<>();
            final Object rawNums = raw.getClass().getMethod("allNumberings").invoke(raw);
            if (rawNums != null && rawNums.getClass().isArray()) {
                final int len = Array.getLength(rawNums);
                for (int i = 0; i < len; i++) {
                    final NumberingExt n = wrapNumbering(Array.get(rawNums, i));
                    if (n != null && !isDefaultKey(n.lineKey)) {
                        nums.put(n.lineKey, n);
                    }
                }
            }

            return new StationExt(id, ja, en, zh, ko, ruby, mtrBi, group, areas, nums);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static NumberingExt wrapNumbering(Object raw) {
        if (raw == null) return null;
        try {
            final String lineKey = invokeString(raw, "lineKey");
            if (isDefaultKey(lineKey)) return null;
            return new NumberingExt(
                    lineKey,
                    invokeString(raw, "numbering"),
                    invokeString(raw, "prefix"),
                    invokeString(raw, "number"),
                    invokeString(raw, "compact"),
                    invokeString(raw, "shape"),
                    invokeString(raw, "ringColor"),
                    invokeString(raw, "bgColor"),
                    invokeString(raw, "textColor")
            );
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static LineExt wrapLine(Object raw) {
        if (raw == null) return null;
        try {
            return new LineExt(
                    invokeString(raw, "lineKey"),
                    invokeString(raw, "symbol"),
                    invokeString(raw, "ja"),
                    invokeString(raw, "en"),
                    invokeString(raw, "zh"),
                    invokeString(raw, "ko"),
                    invokeString(raw, "ruby"),
                    invokeString(raw, "shape"),
                    invokeString(raw, "ringColor"),
                    invokeString(raw, "bgColor"),
                    invokeString(raw, "textColor")
            );
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String invokeString(Object obj, String method) throws Exception {
        final Object v = obj.getClass().getMethod(method).invoke(obj);
        return v == null ? "" : String.valueOf(v);
    }

    private static long invokeLong(Object obj, String method) throws Exception {
        final Object v = obj.getClass().getMethod(method).invoke(obj);
        return v instanceof Number n ? n.longValue() : 0L;
    }

    private static int invokeInt(Object obj, String method) throws Exception {
        final Object v = obj.getClass().getMethod(method).invoke(obj);
        return v instanceof Number n ? n.intValue() : 0;
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
