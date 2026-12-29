package com.jspids.script;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jspids.data.ExtendedPIDSPreset;
import mtr.data.ScheduleEntry;
import net.minecraft.core.BlockPos;
import org.mozilla.javascript.BaseFunction;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Headless compatibility check against every real PIDS resource pack zip in {@code 00 PIDS扩展包/}.
 *
 * <p>Opens each zip, parses {@code assets/jsblock/joban_custom_resources.json} via
 * {@link ExtendedPIDSPreset#fromJson}, mounts the zip + addon resources onto
 * {@link ScriptEngine#headlessResourceSource} and a custom {@code include()}, and executes every
 * scripted preset's {@code create}/{@code render}/{@code dispose} lifecycle with
 * {@link ScriptClassShutter} ENABLED across arrival counts {@code 0, 1, 2, 4}.</p>
 */
public final class ExternalPacksCheck {

    private static final int[] ARRIVAL_COUNTS = {0, 1, 2, 4};

    public static void main(String[] args) throws Exception {
        final Path packsDir = args.length > 0 ? Paths.get(args[0]) : Paths.get("..", "00 PIDS扩展包");
        final Path addonRes = args.length > 1 ? Paths.get(args[1]) : Paths.get("common", "src", "main", "resources");

        if (!Files.isDirectory(packsDir)) {
            throw new IllegalStateException("External packs directory not found: " + packsDir.toAbsolutePath());
        }

        final List<Path> zips = new ArrayList<>();
        try (var stream = Files.list(packsDir)) {
            stream.filter(p -> p.toString().toLowerCase().endsWith(".zip")).sorted().forEach(zips::add);
        }
        if (zips.isEmpty()) {
            throw new IllegalStateException("No zip packs found in " + packsDir.toAbsolutePath());
        }

        final Path tempRoot = Files.createTempDirectory("jspids-ext-check-");
        FilesUtil.useRootForTesting(tempRoot);
        ScriptEngine.shutter().setEnabled(true);

        int totalPresets = 0;
        int totalRuns = 0;
        final List<String> failures = new ArrayList<>();

        try {
            for (Path zipPath : zips) {
                System.out.println("-- Pack: " + zipPath.getFileName() + " --");
                try (ZipFile zip = new ZipFile(zipPath.toFile(), StandardCharsets.UTF_8)) {
                    final Map<String, ZipEntry> entries = new LinkedHashMap<>();
                    zip.stream().forEach(e -> {
                        if (!e.isDirectory()) {
                            entries.put(e.getName().replace('\\', '/'), e);
                        }
                    });

                    ScriptEngine.headlessResourceSource = rl -> openMerged(zip, entries, addonRes, rl);

                    final ZipEntry jsonEntry = findCaseInsensitive(entries, "assets/jsblock/joban_custom_resources.json");
                    if (jsonEntry == null) {
                        failures.add(zipPath.getFileName() + ": missing assets/jsblock/joban_custom_resources.json");
                        continue;
                    }

                    final JsonObject root;
                    try (InputStream in = zip.getInputStream(jsonEntry)) {
                        root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    }
                    final JsonArray arr = root.getAsJsonArray("pids_images");
                    if (arr == null) {
                        failures.add(zipPath.getFileName() + ": pids_images is not an array");
                        continue;
                    }

                    for (JsonElement elem : arr) {
                        if (!elem.isJsonObject()) continue;
                        final ExtendedPIDSPreset preset = ExtendedPIDSPreset.fromJson(elem);
                        if (!preset.isScripted()) {
                            continue;
                        }
                        totalPresets++;
                        System.out.println("  Preset: " + preset.id + " (" + preset.displayName() + ")");

                        final StringBuilder combined = new StringBuilder();
                        for (String inline : preset.scriptTexts) {
                            combined.append(inline).append('\n');
                        }
                        boolean missingScript = false;
                        for (String fileRef : preset.scriptFiles) {
                            final String text = readScriptRef(zip, entries, addonRes, fileRef);
                            if (text == null) {
                                failures.add(zipPath.getFileName() + "/" + preset.id + ": missing script " + fileRef);
                                missingScript = true;
                                continue;
                            }
                            combined.append(text).append('\n');
                        }
                        if (missingScript) {
                            continue;
                        }

                        for (int arrivals : ARRIVAL_COUNTS) {
                            totalRuns++;
                            final Context cx = Context.enter();
                            try {
                                final Scriptable scope = ScriptEngine.newScope(cx);
                                installZipInclude(cx, scope, zip, entries, addonRes);
                                if (preset.scriptInput != null) {
                                    cx.evaluateString(scope, "var SCRIPT_INPUT = " + preset.scriptInput.toString() + ";",
                                            preset.id + ".scriptInput", 1, null);
                                }
                                cx.evaluateString(scope, combined.toString(), preset.id + ".js", 1, null);

                                final ScriptableObject state = new ScriptableObject() {
                                    @Override
                                    public String getClassName() {
                                        return "PIDSState";
                                    }
                                };
                                state.setPrototype(ScriptableObject.getObjectPrototype(scope));
                                state.setParentScope(scope);

                                final PIDSWrapper pids = stubPids(arrivals);
                                final ScriptRenderContext createCtx = ScriptRenderContext.dryRun(pids.width, pids.height, 1F);
                                callOptional(cx, scope, "create", createCtx, state, pids);

                                List<String> calls = Collections.emptyList();
                                for (int iter = 0; iter < 2; iter++) {
                                    final ScriptRenderContext renderCtx = ScriptRenderContext.dryRun(pids.width, pids.height, 1F);
                                    callRequired(cx, scope, "render", renderCtx, state, pids);
                                    calls = renderCtx.recordedCalls();
                                }

                                callOptional(cx, scope, "dispose", createCtx, state, pids);

                                if (calls.isEmpty()) {
                                    failures.add(zipPath.getFileName() + "/" + preset.id + " (arrivals=" + arrivals + "): render() produced 0 draw calls");
                                    System.out.println("    FAIL arrivals=" + arrivals + ": 0 draw calls");
                                } else {
                                    System.out.println("    OK arrivals=" + arrivals + " calls=" + calls.size());
                                }
                            } catch (Throwable t) {
                                final String msg = t.getClass().getSimpleName() + ": " + t.getMessage();
                                failures.add(zipPath.getFileName() + "/" + preset.id + " (arrivals=" + arrivals + "): " + msg);
                                System.out.println("    FAIL arrivals=" + arrivals + ": " + msg);
                            } finally {
                                Context.exit();
                            }
                        }
                    }
                }
            }
        } finally {
            ScriptEngine.headlessResourceSource = null;
            FilesUtil.resetForTesting();
        }

        System.out.println("ExternalPacksCheck summary: packs=" + zips.size()
                + " scriptedPresets=" + totalPresets + " runs=" + totalRuns
                + " failures=" + failures.size());
        if (!failures.isEmpty()) {
            for (String f : failures) {
                System.err.println("  FAIL: " + f);
            }
            System.exit(1);
        }
    }

    private static void installZipInclude(Context cx, Scriptable scope, ZipFile zip,
                                          Map<String, ZipEntry> entries, Path addonRes) {
        ScriptableObject.putProperty(scope, "include", new BaseFunction() {
            @Override
            public Object call(Context callCx, Scriptable callScope, Scriptable thisObj, Object[] fnArgs) {
                if (fnArgs.length == 0 || fnArgs[0] == null) {
                    return Context.getUndefinedValue();
                }
                final String ref = Context.toString(fnArgs[0]);
                final String text = readScriptRef(zip, entries, addonRes, ref);
                if (text == null) {
                    throw new IllegalArgumentException("include() could not find script: " + ref);
                }
                return callCx.evaluateString(callScope, text, ref, 1, null);
            }
        });
    }

    private static void callOptional(Context cx, Scriptable scope, String name,
                                     ScriptRenderContext ctx, Scriptable state, PIDSWrapper pids) {
        final Object fn = scope.get(name, scope);
        if (fn instanceof Function f) {
            f.call(cx, scope, scope, new Object[]{ctx, state, pids});
        }
    }

    private static void callRequired(Context cx, Scriptable scope, String name,
                                     ScriptRenderContext ctx, Scriptable state, PIDSWrapper pids) {
        final Object fn = scope.get(name, scope);
        if (!(fn instanceof Function f)) {
            throw new IllegalStateException("Missing required function: " + name + "()");
        }
        f.call(cx, scope, scope, new Object[]{ctx, state, pids});
    }

    private static PIDSWrapper stubPids(int arrivalCount) {
        final List<ScheduleEntry> schedules = new ArrayList<>();
        final long now = System.currentTimeMillis();
        for (int i = 0; i < arrivalCount; i++) {
            final int cars = (i % 2 == 0) ? 8 : 10;
            schedules.add(new ScheduleEntry(now + (i + 1) * 60_000L, cars, i + 1L, 0));
        }
        return new PIDSWrapper(
                "rv_pids", 4, 136, 76,
                new BlockPos(0, 64, 0),
                Collections.emptyList(),
                new String[]{"", "", "", ""},
                new boolean[]{false, false, false, false},
                schedules,
                true, false, 0L
        );
    }

    private static InputStream openMerged(ZipFile zip, Map<String, ZipEntry> entries, Path addonRes, net.minecraft.resources.ResourceLocation rl) {
        final String assetPath = "assets/" + rl.getNamespace() + "/" + rl.getPath();
        final ZipEntry entry = findCaseInsensitive(entries, assetPath);
        if (entry != null) {
            try (InputStream in = zip.getInputStream(entry)) {
                return new ByteArrayInputStream(in.readAllBytes());
            } catch (Exception ignored) {
            }
        }
        final Path local = addonRes.resolve(assetPath);
        if (Files.isRegularFile(local)) {
            try {
                return new ByteArrayInputStream(Files.readAllBytes(local));
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static String readScriptRef(ZipFile zip, Map<String, ZipEntry> entries, Path addonRes, String ref) {
        if (ref == null || ref.isEmpty()) return null;
        final String ns;
        final String path;
        final int colon = ref.indexOf(':');
        if (colon >= 0) {
            ns = ref.substring(0, colon);
            path = ref.substring(colon + 1);
        } else {
            ns = "minecraft";
            path = ref;
        }
        final String assetPath = "assets/" + ns + "/" + path;
        final ZipEntry entry = findCaseInsensitive(entries, assetPath);
        if (entry != null) {
            try (InputStream in = zip.getInputStream(entry)) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (Exception ignored) {
            }
        }
        final Path local = addonRes.resolve(assetPath);
        if (Files.isRegularFile(local)) {
            try {
                return Files.readString(local, StandardCharsets.UTF_8);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static ZipEntry findCaseInsensitive(Map<String, ZipEntry> entries, String path) {
        final ZipEntry exact = entries.get(path);
        if (exact != null) return exact;
        for (Map.Entry<String, ZipEntry> e : entries.entrySet()) {
            if (e.getKey().equalsIgnoreCase(path)) {
                return e.getValue();
            }
        }
        return null;
    }
}
