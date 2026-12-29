package com.jspids.script;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;

/**
 * Headless check verifying the {@code StationData} script global in {@link ScriptEngine}
 * both when {@code StationData} is absent (graceful fallback) and when {@code StationData}
 * is present on the classpath (full read-only API + "default" never returns Numbering).
 */
public final class StationDataApiCheck {

    public static void main(String[] args) throws Exception {
        StationDataScriptBridge.resetProbeForTesting();
        final boolean expectLive = args.length > 0 && "--live".equals(args[0]);

        if (expectLive) {
            seedLiveStationData();
        }

        final Context cx = Context.enter();
        try {
            final Scriptable scope = ScriptEngine.newScope(cx);
            final boolean available = Context.toBoolean(cx.evaluateString(scope, "StationData.isAvailable()", "sd.js", 1, null));
            if (expectLive && !available) {
                throw new AssertionError("Expected StationData.isAvailable() == true in --live mode");
            }
            if (!expectLive) {
                // Must never throw when absent (or even if present, safe default queries)
                final Object defNum = cx.evaluateString(scope, "StationData.numbering(1001, 'default')", "sd.js", 1, null);
                if (defNum != null) {
                    throw new AssertionError("Expected StationData.numbering(1001, 'default') == null, got: " + defNum);
                }
                System.out.println("StationDataApiCheck OK (available=" + available + ")");
                return;
            }

            final String summary = Context.toString(cx.evaluateString(scope,
                    "var st = StationData.station(1001);"
                            + "var defN = st.numbering('default');"
                            + "var jyN = st.numbering('JY');"
                            + "var fByRoute = StationData.numberingForRoute(1001, 9001);"
                            + "var ln = StationData.lineForRoute(9001);"
                            + "[st.ja, st.en, st.zh, st.ko, st.ruby, st.interchangeGroup, "
                            + "String(defN), jyN.numbering, jyN.compact, fByRoute.numbering, ln.symbol, st.allAreas().length].join('|');",
                    "sd_live.js", 1, null));

            final String expected = "渋谷|Shibuya|涩谷|시부야|しぶや|shibuya_hub|null|JY-20|JY20|F-16|F|2";
            if (!expected.equals(summary)) {
                throw new AssertionError("StationData live JS mismatch!\n  expected: " + expected + "\n  actual:   " + summary);
            }
            System.out.println("StationDataApiCheck LIVE OK -> " + summary);
        } finally {
            Context.exit();
        }
    }

    private static void seedLiveStationData() throws Exception {
        final String bundleJson = """
                {
                  "version": 42,
                  "stations": {
                    "1001": {
                      "_mtrName": "渋谷|Shibuya",
                      "dimension": "minecraft:overworld",
                      "names": { "ja": "渋谷", "en": "Shibuya", "zh": "涩谷", "ko": "시부야", "ruby": "しぶや" },
                      "interchangeGroup": "shibuya_hub",
                      "areas": [
                        { "x1": -120, "z1": 40, "x2": -40, "z2": 180 },
                        { "x1": -40,  "z1": 90, "x2": 110, "z2": 140 }
                      ],
                      "numberings": {
                        "default": { "numbering": "BAD-00" },
                        "JY": { "numbering": "JY-20", "shape": "square", "ringColor": "#9ACD32", "bgColor": "#FFFFFF" },
                        "F":  { "numbering": "F-16",  "shape": "circle", "ringColor": "#9C5E31", "bgColor": "#FFFFFF" }
                      }
                    }
                  },
                  "lines": {
                    "F": {
                      "symbol": "F",
                      "names": { "ja": "副都心線", "en": "Fukutoshin Line" },
                      "routeIds": [9001, 9002]
                    }
                  }
                }
                """;
        final Class<?> snapCls = Class.forName("com.stationdata.data.StationDataSnapshot");
        final Object snap = snapCls.getMethod("fromBundleJson", String.class).invoke(null, bundleJson);
        final Class<?> rtCls = Class.forName("com.stationdata.core.StationDataRuntime");
        rtCls.getMethod("updateClientSnapshot", snapCls).invoke(null, snap);
    }
}
