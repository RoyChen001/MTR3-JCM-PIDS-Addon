package com.jspids.render;

import com.jspids.JspidsMod;
import com.jspids.block.PIDSProjectorBlock;
import com.jspids.compat.AutoSwitchData;
import com.jspids.compat.PIDS1APresetHolder;
import com.jspids.compat.PIDSGeometryProvider;
import com.jspids.compat.YjcmBridge;
import com.jspids.config.AddonConfig;
import com.jspids.data.ExtendedPIDSPreset;
import com.jspids.data.ExtendedPresetRegistry;
import com.jspids.data.PackPixelation;
import com.jspids.data.PixelShape;
import com.jspids.pids.PIDSContext;
import com.jspids.pids.PIDSGeometry;
import com.jspids.pids.PIDSGraphics;
import com.jspids.script.PIDSWrapper;
import com.jspids.script.PidsFrameStats;
import com.jspids.script.RecordedCall;
import com.jspids.script.ScriptEngine;
import com.jspids.script.ScriptInstance;
import com.jspids.script.ScriptInstances;
import com.jspids.script.ScriptRenderContext;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import mtr.MTRClient;
import mtr.block.IBlock;
import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.data.IGui;
import mtr.data.IPIDS;
import mtr.data.Platform;
import mtr.data.RailwayData;
import mtr.data.ScheduleEntry;
import mtr.mappings.BlockEntityMapper;
import mtr.mappings.UtilitiesClient;
import mtr.render.MoreRenderLayers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared rendering engine for scripted PIDS presets, JSON component layouts, whole-screen
 * pixelation, PIDS 1A, and the standalone PIDS Projector.
 */
public final class ScriptedPIDSRenderer implements IGui {

    private static final float SCRIPT_PANEL_OUTWARD = 0.02F;
    private static final ResourceLocation PIXEL_DOT_MASK =
            new ResourceLocation("jsblock", "textures/pids/pixel_dot.png");

    private static final Set<String> REPORTED_PANELS = ConcurrentHashMap.newKeySet();
    private static final Set<String> REPORTED_SHAPES = ConcurrentHashMap.newKeySet();
    private static final Set<String> PIXELATION_REPORTED = Collections.synchronizedSet(new HashSet<>());
    private static final Set<String> PIXELATION_RECOVERED = Collections.synchronizedSet(new HashSet<>());
    private static boolean pixelationFailureReported = false;

    private static final float RV_BG_WIDTH = 119F;
    private static final float RV_BG_HEIGHT = 65.8F;
    private static final float RV_BG_Y = -9.5F;
    private static final float LCD_BG_WIDTH = 111F;
    private static final float LCD_BG_HEIGHT = 60F;

    private ScriptedPIDSRenderer() {
    }

    public static void forgetReportedPanels() {
        REPORTED_PANELS.clear();
        REPORTED_SHAPES.clear();
        PIXELATION_REPORTED.clear();
        PIXELATION_RECOVERED.clear();
        pixelationFailureReported = false;
    }

    private static final class PanelProfile {
        final String scriptType;
        final float translateX;
        final float translateY;
        final float translateZ;
        final float rotateXDeg;
        final int canvasWidth;
        final int canvasHeight;
        final boolean projectorMode;
        final PIDSGeometry geometry;

        PanelProfile(String scriptType, float translateX, float translateY, float translateZ,
                     float rotateXDeg, int canvasWidth, int canvasHeight,
                     boolean projectorMode, PIDSGeometry geometry) {
            this.scriptType = scriptType;
            this.translateX = translateX;
            this.translateY = translateY;
            this.translateZ = translateZ;
            this.rotateXDeg = rotateXDeg;
            this.canvasWidth = canvasWidth;
            this.canvasHeight = canvasHeight;
            this.projectorMode = projectorMode;
            this.geometry = geometry;
        }
    }

    /**
     * Entrypoint invoked by {@code MixinRenderPIDSBase} for YJCM {@code RenderRVPIDS} and
     * {@code RenderLCDPIDS}.
     *
     * @return {@code true} if handled (scripted or JSON-layout preset); {@code false} to let
     *         official YJCM render legacy image presets untouched.
     */
    public static boolean tryRenderExtended(BlockEntityMapper entity, PIDSGeometryProvider geom,
                                            String presetId, boolean hidePlatformNumber,
                                            AutoSwitchData autoSwitch, float delta,
                                            PoseStack matrices, MultiBufferSource vertexConsumers,
                                            int light, int overlay) {
        final Level world = entity.getLevel();
        if (world == null || AddonConfig.getRenderDisabled()) {
            return false;
        }
        final long statsStart = PidsFrameStats.frameStart();

        final List<Long> platformIds = entity instanceof IPIDS.TileEntityPIDS pids
                ? new ArrayList<>(pids.getPlatformIds())
                : new ArrayList<>();
        final int maxArrivals = Math.max(1, geom.jspids$getMaxArrivals());
        final String effectivePresetId = resolveAutoSwitchPresetId(entity.getBlockPos(), platformIds, presetId, autoSwitch);
        final ExtendedPIDSPreset preset = ExtendedPresetRegistry.getPreset(effectivePresetId);

        if (preset == null || (!preset.isScripted() && !preset.hasLayout())) {
            return false;
        }

        final PanelProfile profile = profileFor(geom);
        return renderWithProfile(entity, world, preset, maxArrivals, platformIds, hidePlatformNumber,
                profile, statsStart, delta, matrices, vertexConsumers);
    }

    /**
     * Entrypoint invoked by {@code MixinMTRRenderPIDS} for YJCM {@code PIDS1A}.
     *
     * @return {@code true} if handled by a scripted or layout preset (including default {@code pids_1a}).
     */
    public static boolean tryRenderPids1A(BlockEntityMapper entity, PIDS1APresetHolder holder,
                                          float delta, PoseStack matrices,
                                          MultiBufferSource vertexConsumers, int light, int overlay) {
        final Level world = entity.getLevel();
        if (world == null || AddonConfig.getRenderDisabled()) {
            return false;
        }
        final long statsStart = PidsFrameStats.frameStart();

        final String rawId = holder.jspids$getPresetId();
        final String baseId = (rawId == null || rawId.isEmpty()) ? "pids_1a" : rawId;
        final List<Long> platformIds = entity instanceof IPIDS.TileEntityPIDS pids
                ? new ArrayList<>(pids.getPlatformIds())
                : new ArrayList<>();
        final String effectivePresetId = resolveAutoSwitchPresetId(entity.getBlockPos(), platformIds, baseId, holder.jspids$getAutoSwitch());
        ExtendedPIDSPreset preset = ExtendedPresetRegistry.getPreset(effectivePresetId);
        if (preset == null && !"pids_1a".equals(effectivePresetId)) {
            preset = ExtendedPresetRegistry.getPreset("pids_1a");
        }
        if (preset == null || (!preset.isScripted() && !preset.hasLayout())) {
            return false;
        }

        final int maxArrivals = entity instanceof IPIDS.TileEntityPIDS pids ? pids.getMaxArrivals() : 3;
        final float scale = 230F * 3 / 8.8F;
        final PIDSGeometry geometry = new PIDSGeometry(1, 9.5F, 6, scale,
                RV_BG_WIDTH, RV_BG_HEIGHT, -26F / 2F, RV_BG_Y - 1.5F,
                true, 0, "mtr:mtr", 0xFF9900);
        final PanelProfile profile = new PanelProfile("pids_1a", -0.47F, -0.155F, -0.112F, 0F, 186, 60, false, geometry);
        return renderWithProfile(entity, world, preset, maxArrivals, platformIds, false,
                profile, statsStart, delta, matrices, vertexConsumers);
    }

    /**
     * Renders the standalone {@link PIDSProjectorBlock.PIDSProjectorBlockEntity}.
     */
    public static void renderProjector(PIDSProjectorBlock.PIDSProjectorBlockEntity entity,
                                       float delta, PoseStack matrices,
                                       MultiBufferSource vertexConsumers, int light, int overlay) {
        final Level world = entity.getLevel();
        if (world == null || AddonConfig.getRenderDisabled()) {
            return;
        }
        final long statsStart = PidsFrameStats.frameStart();
        final List<Long> platformIds = new ArrayList<>(entity.getPlatformIds());
        final String baseId = entity.getPresetID().isEmpty() ? "rv_pids" : entity.getPresetID();
        final String effectiveId = resolveAutoSwitchPresetId(entity.getBlockPos(), platformIds, baseId, entity.getAutoSwitch());
        ExtendedPIDSPreset preset = ExtendedPresetRegistry.getPreset(effectiveId);
        if (preset == null) {
            preset = ExtendedPresetRegistry.getPreset("rv_pids");
        }

        final int maxArrivals = entity.getMaxArrivals();
        final float scale = 230F * maxArrivals / 11F;
        final PIDSGeometry geometry = new PIDSGeometry(6, 8.25F, 6, scale,
                RV_BG_WIDTH, RV_BG_HEIGHT, -26F / 2F, RV_BG_Y - 1.5F,
                true, 0, "mtr:mtr", 0x000000);
        final PanelProfile profile = new PanelProfile("pids_projector", -0.21F, -0.14F, -0.114F, 0F, 136, 76, true, geometry);

        if (preset != null && (preset.isScripted() || preset.hasLayout())) {
            renderWithProfile(entity, world, preset, maxArrivals, platformIds, entity.getHidePlatformNumber(),
                    profile, statsStart, delta, matrices, vertexConsumers);
            return;
        }

        // Plain image preset or empty preset on projector: still show background + brush frame.
        final BlockPos pos = entity.getBlockPos();
        final Direction facing = IBlock.getStatePropertySafe(world, pos, HorizontalDirectionalBlock.FACING);
        matrices.pushPose();
        applyScriptPanelTransform(matrices, entity, world, facing, profile);
        drawProjectorFrameIfAiming(world, facing, matrices, vertexConsumers, profile);
        if (preset != null && preset.image != null) {
            final VertexConsumer consumer = vertexConsumers.getBuffer(MoreRenderLayers.getLight(preset.image, false));
            IDrawing.drawTexture(matrices, consumer, 0F, 0F, 0F, profile.canvasWidth, profile.canvasHeight, 0F,
                    0, 0, 1, 1, facing, ARGB_WHITE, MAX_LIGHT_GLOWING);
        }
        matrices.popPose();
    }

    private static PanelProfile profileFor(PIDSGeometryProvider geom) {
        final boolean isLcd = geom.jspids$isLcd();
        final float rotation = geom.jspids$getRotation();
        final float bgW = isLcd ? LCD_BG_WIDTH : RV_BG_WIDTH;
        final float bgH = isLcd ? LCD_BG_HEIGHT : RV_BG_HEIGHT;
        final float panelLeft = isLcd ? -21F / 2F : -26F / 2F;
        final float panelOffsetY = isLcd ? (-1F - 1.5F) : (RV_BG_Y - 1.5F);
        final String defaultFont = isLcd ? "jsblock:pids_lcd" : "mtr:mtr";
        final PIDSGeometry geometry = new PIDSGeometry(
                geom.jspids$getStartX(), geom.jspids$getStartY(), geom.jspids$getStartZ(), geom.jspids$getScale(),
                bgW, bgH, panelLeft, panelOffsetY,
                geom.jspids$isRotate90(), rotation, defaultFont, geom.jspids$getDefaultTextColor());

        if (isLcd) {
            return new PanelProfile("lcd_pids", -0.19F, -0.125F, -0.110F, rotation, 133, 72, false, geometry);
        }
        if (Math.abs(rotation - 22.5F) < 0.01F) {
            return new PanelProfile("rv_pids_sil_1", -0.21F, -0.410F, -0.520F, rotation, 136, 76, false, geometry);
        }
        return new PanelProfile("rv_pids", -0.21F, -0.14F, -0.114F, rotation, 136, 76, false, geometry);
    }

    private static boolean renderWithProfile(BlockEntityMapper entity, Level world, ExtendedPIDSPreset preset,
                                             int maxArrivals, List<Long> platformIds, boolean hidePlatforms,
                                             PanelProfile profile, long statsStart, float delta,
                                             PoseStack matrices, MultiBufferSource vertexConsumers) {
        final String[] customMessages = new String[maxArrivals];
        final boolean[] hideArrivals = new boolean[maxArrivals];
        if (preset.visibility != null) {
            System.arraycopy(preset.visibility, 0, hideArrivals, 0, Math.min(preset.visibility.length, hideArrivals.length));
        }
        if (entity instanceof IPIDS.TileEntityPIDS pids) {
            for (int i = 0; i < maxArrivals; i++) {
                customMessages[i] = parseVariable(pids.getMessage(i), world);
                if (pids.getHideArrival(i)) {
                    hideArrivals[i] = true;
                }
            }
        } else {
            for (int i = 0; i < maxArrivals; i++) {
                customMessages[i] = "";
            }
        }

        if (preset.isScripted()) {
            PidsFrameStats.begin(statsStart, preset.id, entity.getBlockPos());
            try {
                renderScripted(entity, world, preset, customMessages, hideArrivals, platformIds, hidePlatforms, profile, delta, matrices, vertexConsumers);
            } catch (Exception e) {
                JspidsMod.LOGGER.warn("[YJCM-PIDS] Scripted render failed for preset '{}': {}", preset.id, e.toString());
            } finally {
                PidsFrameStats.end();
            }
            return true;
        }

        if (preset.hasLayout()) {
            try {
                renderLayout(entity, world, preset, customMessages, hideArrivals, platformIds, profile, delta, matrices, vertexConsumers);
            } catch (Exception e) {
                JspidsMod.LOGGER.warn("[YJCM-PIDS] Layout render failed for preset '{}': {}", preset.id, e.toString());
            }
            return true;
        }
        return false;
    }

    private static String resolveAutoSwitchPresetId(BlockPos pos, List<Long> platformIds,
                                                    String basePresetId, AutoSwitchData autoSwitch) {
        if (autoSwitch == null || (!autoSwitch.depAutoSwitchEnabled && !autoSwitch.autoSwitchEnabled)) {
            return basePresetId;
        }
        final List<ScheduleEntry> scheduleList = new ArrayList<>();
        long primaryPlatformId = RailwayData.getClosePlatformId(ClientData.PLATFORMS, ClientData.DATA_CACHE, pos);
        if (!platformIds.isEmpty()) {
            for (long platformId : platformIds) {
                final Set<ScheduleEntry> schedules = ClientData.SCHEDULES_FOR_PLATFORM.get(platformId);
                if (schedules != null) {
                    scheduleList.addAll(schedules);
                }
            }
            if (primaryPlatformId == 0) {
                primaryPlatformId = platformIds.get(0);
            }
        } else {
            final Set<ScheduleEntry> schedules = ClientData.SCHEDULES_FOR_PLATFORM.get(primaryPlatformId);
            if (schedules != null) {
                scheduleList.addAll(schedules);
            }
        }
        if (scheduleList.isEmpty()) {
            return basePresetId;
        }
        Collections.sort(scheduleList);
        final long diff = scheduleList.get(0).arrivalMillis - System.currentTimeMillis();

        if (autoSwitch.depAutoSwitchEnabled && diff <= 0) {
            final int timeSinceArrivalSec = (int) (-diff / 1000);
            final Platform platform = ClientData.DATA_CACHE.platformIdMap.get(primaryPlatformId);
            final int depCountdownSec = platform != null ? (platform.getDwellTime() / 2) - timeSinceArrivalSec : 0;
            final boolean inWindow = autoSwitch.depAutoSwitchUntilClose
                    ? (depCountdownSec > 0 && depCountdownSec <= autoSwitch.depAutoSwitchCountdown)
                    : ((depCountdownSec > 0 && depCountdownSec <= autoSwitch.depAutoSwitchCountdown)
                    || (depCountdownSec <= 0 && depCountdownSec > -autoSwitch.depAutoSwitchDuration));
            if (inWindow && !autoSwitch.depAutoSwitchPreset.isEmpty()) {
                return autoSwitch.depAutoSwitchPreset;
            }
        }
        if (autoSwitch.autoSwitchEnabled) {
            if ((diff > 0 && diff <= autoSwitch.autoSwitchCountdown * 1000L)
                    || (diff <= 0 && diff > -autoSwitch.autoSwitchDuration * 1000L)) {
                if (!autoSwitch.autoSwitchPreset.isEmpty()) {
                    return autoSwitch.autoSwitchPreset;
                }
            }
        }
        return basePresetId;
    }

    private static void renderLayout(BlockEntityMapper entity, Level world, ExtendedPIDSPreset preset,
                                     String[] customMessages, boolean[] hideArrivals, List<Long> platformIds,
                                     PanelProfile profile, float delta,
                                     PoseStack matrices, MultiBufferSource vertexConsumers) {
        final PIDSGeometry geometry = profile.geometry;
        final BlockPos pos = entity.getBlockPos();
        final Direction facing = IBlock.getStatePropertySafe(world, pos, HorizontalDirectionalBlock.FACING);

        final List<ScheduleEntry> scheduleList = collectSchedules(pos, platformIds).schedules;
        final PIDSContext context = new PIDSContext(world, pos, facing, customMessages, scheduleList,
                platformIds, hideArrivals, delta, (long) Math.floor(MTRClient.getGameTick()));
        final int textColor = preset.color == null ? geometry.defaultTextColor : preset.color;
        final String font = preset.font == null ? geometry.defaultFont : preset.font;

        matrices.pushPose();
        if (profile.projectorMode && entity instanceof PIDSProjectorBlock.PIDSProjectorBlockEntity) {
            applyScriptPanelTransform(matrices, entity, world, facing, profile);
        } else {
            matrices.translate(0.5, 0, 0.5);
            UtilitiesClient.rotateYDegrees(matrices, (geometry.rotate90 ? 90 : 0) - facing.toYRot());
            UtilitiesClient.rotateZDegrees(matrices, 180);
            UtilitiesClient.rotateXDegrees(matrices, geometry.rotation);
            matrices.translate((geometry.startX - 8) / 16, -geometry.startY / 16, (geometry.startZ - 8) / 16 - SMALL_OFFSET * 2);
            matrices.scale(1F / geometry.scale, 1F / geometry.scale, 1F / geometry.scale);
        }

        final MultiBufferSource.BufferSource immediate = MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
        drawPresetBackground(preset, geometry, facing, matrices, vertexConsumers);
        drawProjectorFrameIfAiming(world, facing, matrices, vertexConsumers, profile);

        final PIDSGraphics graphics = new PIDSGraphics(matrices, vertexConsumers, immediate, facing,
                MAX_LIGHT_GLOWING, textColor, font, 1F);
        preset.layout.render(context, graphics,
                geometry.panelLeft(), geometry.panelOffsetY, geometry.panelWidth, geometry.panelHeight);
        immediate.endBatch();
        matrices.popPose();
    }

    private static void renderScripted(BlockEntityMapper entity, Level world, ExtendedPIDSPreset preset,
                                       String[] customMessages, boolean[] hideArrivals, List<Long> platformIds,
                                       boolean hidePlatforms, PanelProfile profile, float delta,
                                       PoseStack matrices, MultiBufferSource vertexConsumers) {
        final BlockPos pos = entity.getBlockPos();
        final Direction facing = IBlock.getStatePropertySafe(world, pos, HorizontalDirectionalBlock.FACING);
        final PIDSGeometry geometry = profile.geometry;

        if (AddonConfig.getSkipScriptParsing()) {
            reportPanelOnce(pos, "scripting disabled in config/jspids.json: preset=" + preset.id);
            matrices.pushPose();
            applyScriptPanelTransform(matrices, entity, world, facing, profile);
            drawPresetBackground(preset, geometry, facing, matrices, vertexConsumers);
            matrices.popPose();
            return;
        }

        final BlockPos panelKey = profile.projectorMode ? pos : keyBlock(world, pos, facing);
        final ScriptEngine.Program program = ScriptEngine.programFor(preset, panelKey);
        if (program == null) {
            return;
        }

        final ScheduleBundle bundle = collectSchedules(pos, platformIds);
        final int canvasWidth = profile.canvasWidth;
        final int canvasHeight = profile.canvasHeight;
        final float scriptScale = 1F;

        reportPanelOnce(pos, "running script preset=" + preset.id + " canvas=" + canvasWidth + "x" + canvasHeight
                + " type=" + profile.scriptType + " arrivals=" + bundle.schedules.size());

        final PIDSWrapper wrapper = new PIDSWrapper(
                profile.scriptType, hideArrivals.length,
                canvasWidth, canvasHeight, pos, platformIds, customMessages, hideArrivals,
                bundle.schedules, profile.projectorMode || isKeyFacing(facing), hidePlatforms, bundle.panelPlatformId);

        matrices.pushPose();
        applyScriptPanelTransform(matrices, entity, world, facing, profile);
        drawProjectorFrameIfAiming(world, facing, matrices, vertexConsumers, profile);
        RenderSystem.enableDepthTest();

        final int pixelScale = AddonConfig.effectivePixelScale(
                preset.id, PackPixelation.packScaleFor(preset.pixelScale));
        final PixelShape pixelShape = AddonConfig.effectivePixelShape(
                preset.id, PackPixelation.packShapeFor(preset.pixelShape));
        final int[] pixelResolution = AddonConfig.hasPixelResolutionEntry(preset.id)
                ? AddonConfig.getPixelResolution(preset.id)
                : (AddonConfig.hasPixelScaleEntry(preset.id)
                ? null
                : PackPixelation.packResolutionFor(preset.pixelResolution));
        final int[] pixelTarget = PackPixelation.targetSize(canvasWidth, canvasHeight, pixelScale, pixelResolution);
        final int[] pixelDots = AddonConfig.hasPixelDotsEntry(preset.id)
                ? AddonConfig.getPixelDots(preset.id)
                : PackPixelation.packDotsFor(preset.pixelDots);

        final PIDSContext frameContext = new PIDSContext(
                world, pos, facing, customMessages, bundle.schedules, platformIds, hideArrivals, delta,
                (long) Math.floor(MTRClient.getGameTick()));

        PidsFrameStats.endSectionA();
        ScriptInstances.beginFrame(world);

        final boolean async = ScriptInstances.asyncEnabled();
        if (!async || pixelTarget != null) {
            final long createStart = PidsFrameStats.mark();
            program.start(wrapper);
            PidsFrameStats.addCreate(PidsFrameStats.mark() - createStart);
        }

        if (pixelTarget != null && drawPixelatedPanel(preset, wrapper, program, facing, matrices,
                canvasWidth, canvasHeight, pixelTarget, pixelScale, pixelShape, pixelDots, frameContext, geometry)) {
            matrices.popPose();
            return;
        }

        final MultiBufferSource.BufferSource immediate = MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
        final ScriptRenderContext ctx = new ScriptRenderContext(
                matrices, vertexConsumers, immediate, facing, MAX_LIGHT_GLOWING,
                canvasWidth, canvasHeight, scriptScale);
        ctx.setComponentSupport(frameContext, new PIDSGraphics(matrices, vertexConsumers, immediate, facing,
                MAX_LIGHT_GLOWING,
                preset.color == null ? geometry.defaultTextColor : preset.color,
                preset.font == null ? geometry.defaultFont : preset.font,
                1F));

        if (!async) {
            final long renderStart = PidsFrameStats.mark();
            if (!program.renderRecovering(ctx, wrapper)) {
                drawPresetBackground(preset, geometry, facing, matrices, vertexConsumers);
            }
            PidsFrameStats.addSectionB(renderStart);
        } else {
            final ScriptInstance instance = ScriptInstances.instanceFor(program);
            final ScriptRenderContext recording = ScriptRenderContext.recording(
                    canvasWidth, canvasHeight, scriptScale, facing, MAX_LIGHT_GLOWING, frameContext);
            final long firstFrameStart = PidsFrameStats.mark();
            if (instance.runFirstFrame(recording, wrapper, pos)) {
                PidsFrameStats.addCreate(PidsFrameStats.mark() - firstFrameStart);
                PidsFrameStats.noteAsyncFirstFrameSync();
            } else if (instance.submitRender(recording, wrapper, pos)) {
                PidsFrameStats.noteAsyncSubmit();
            }

            final long replayStart = PidsFrameStats.mark();
            final List<RecordedCall> calls = instance.lastCalls(pos);
            if (!calls.isEmpty()) {
                PidsFrameStats.noteReplayCalls(calls.size());
                ctx.replay(calls);
                if (instance.lastPassRedrew(pos)) {
                    PidsFrameStats.noteCanvasUpload();
                }
                program.traceReplayedFrame(ctx, wrapper);
            } else if (instance.lastError() != null) {
                drawPresetBackground(preset, geometry, facing, matrices, vertexConsumers);
            }
            PidsFrameStats.addSectionB(replayStart);
        }

        immediate.endBatch();
        matrices.popPose();
    }

    private static boolean drawPixelatedPanel(ExtendedPIDSPreset preset, PIDSWrapper wrapper,
                                                ScriptEngine.Program program, Direction facing,
                                                PoseStack matrices, int canvasWidth, int canvasHeight,
                                                int[] pixelTarget, int pixelScale, PixelShape pixelShape,
                                                int[] dotGrid, PIDSContext frameContext, PIDSGeometry geometry) {
        final PIDSPixelatedPanel panel;
        try {
            panel = PIDSPixelatedPanel.of(canvasWidth, canvasHeight, pixelTarget[0], pixelTarget[1]);
        } catch (Throwable t) {
            reportPixelationFailure("creating the offscreen target for " + preset.id, t);
            return false;
        }

        final int[] dots = dotGrid == null || dotGrid[0] < 1
                ? pixelTarget
                : new int[]{
                Math.min(dotGrid[0], pixelTarget[0]),
                dotGrid.length >= 2 && dotGrid[1] >= 1
                        ? Math.min(dotGrid[1], pixelTarget[1])
                        : Math.max(1, Math.round(Math.min(dotGrid[0], pixelTarget[0]) * (float) pixelTarget[1] / pixelTarget[0]))
        };
        final boolean dotsVisible = dots[0] <= canvasWidth && dots[1] <= canvasHeight;
        final PixelShape shape = dotsVisible ? pixelShape : PixelShape.SQUARE;

        final PIDSPixelatedPanel.OffscreenSource offscreenSource = new PIDSPixelatedPanel.OffscreenSource(panel);
        boolean drawn = false;
        ScriptRenderContext ctx;
        PoseStack panelStack;
        try {
            panelStack = panel.begin();
            ctx = new ScriptRenderContext(panelStack, offscreenSource, offscreenSource, facing.getOpposite(),
                    MAX_LIGHT_GLOWING, canvasWidth, canvasHeight, 1F);
            ctx.setQuadUploader(panel::upload);
            ctx.setComponentSupport(frameContext, new PIDSGraphics(panelStack, offscreenSource, offscreenSource,
                    facing.getOpposite(), MAX_LIGHT_GLOWING,
                    preset.color == null ? IGui.ARGB_WHITE : preset.color,
                    preset.font == null ? "mtr:mtr" : preset.font, 1F));
            final long offStart = PidsFrameStats.mark();
            drawn = program.renderOrFail(ctx, program.usesLenientArrivals() ? wrapper.withLenientArrivals() : wrapper);
            PidsFrameStats.addSectionB(offStart);
            offscreenSource.flush();

            if (!drawn) {
                panel.end();
                panelStack = panel.begin();
                ctx = new ScriptRenderContext(panelStack, offscreenSource, offscreenSource, facing.getOpposite(),
                        MAX_LIGHT_GLOWING, canvasWidth, canvasHeight, 1F);
                ctx.setQuadUploader(panel::upload);
                ctx.setComponentSupport(frameContext, new PIDSGraphics(panelStack, offscreenSource, offscreenSource,
                        facing.getOpposite(), MAX_LIGHT_GLOWING,
                        preset.color == null ? IGui.ARGB_WHITE : preset.color,
                        preset.font == null ? "mtr:mtr" : preset.font, 1F));
                final long retryStart = PidsFrameStats.mark();
                drawn = program.renderOrFail(ctx, wrapper.withLenientArrivals());
                PidsFrameStats.addSectionB(retryStart);
                offscreenSource.flush();
                if (drawn && PIXELATION_RECOVERED.add(preset.id)) {
                    JspidsMod.LOGGER.info("[PIDS pixelation] preset={} recovered with placeholder arrivals.", preset.id);
                }
            }

            if (drawn && PIXELATION_REPORTED.add(preset.id + "@" + pixelTarget[0] + "x" + pixelTarget[1] + "@" + shape.configName())) {
                final int[] centre = panel.readCentrePixel();
                JspidsMod.LOGGER.info("[PIDS pixelation] preset={} scale={} shape={} dots={}x{} target={}x{} drawCalls={} centre={},{},{},{}",
                        preset.id, pixelScale, shape.configName(), dots[0], dots[1],
                        panel.targetWidth(), panel.targetHeight(), ctx.drawCallCount(),
                        centre[0], centre[1], centre[2], centre[3]);
            }
        } catch (Throwable t) {
            reportPixelationFailure("drawing " + preset.id, t);
        } finally {
            try { offscreenSource.flush(); } catch (Throwable ignored) {}
            try { panel.end(); } catch (Throwable t) { reportPixelationFailure("ending panel " + preset.id, t); }
        }

        if (!drawn) {
            return false;
        }

        final MultiBufferSource.BufferSource image = MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
        final VertexConsumer consumer = image.getBuffer(MoreRenderLayers.getLight(panel.location(), true));
        IDrawing.drawTexture(matrices, consumer,
                0F, 0F, 0F, panel.canvasWidth(), panel.canvasHeight(), 0F,
                0F, 1F, 1F, 0F, facing, ARGB_WHITE, MAX_LIGHT_GLOWING);
        image.endBatch();

        if (shape == PixelShape.CIRCLE) {
            final MultiBufferSource.BufferSource dotPass = MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
            final VertexConsumer mask = dotPass.getBuffer(MoreRenderLayers.getLight(PIXEL_DOT_MASK, true));
            IDrawing.drawTexture(matrices, mask,
                    0F, 0F, 0F, panel.canvasWidth(), panel.canvasHeight(), 0F,
                    0F, dots[1], dots[0], 0F, facing, ARGB_WHITE, MAX_LIGHT_GLOWING);
            dotPass.endBatch();
        }
        return true;
    }

    private static void applyScriptPanelTransform(PoseStack matrices, BlockEntityMapper entity,
                                                  Level world, Direction facing, PanelProfile profile) {
        matrices.translate(0.5, 0.5, 0.5);
        UtilitiesClient.rotateYDegrees(matrices, (profile.geometry.rotate90 ? 90 : 0) - facing.toYRot());
        UtilitiesClient.rotateZDegrees(matrices, 180);

        if (profile.projectorMode && entity instanceof PIDSProjectorBlock.PIDSProjectorBlockEntity projector) {
            final float panelScale = (float) projector.getScale();
            UtilitiesClient.rotateYDegrees(matrices, 90);
            matrices.translate(-0.5F + (float) projector.getOffsetX(),
                    -0.5F - (float) projector.getOffsetY(),
                    0.5F + (float) projector.getOffsetZ());
            matrices.mulPose(Axis.XP.rotationDegrees((float) projector.getRotateX()));
            matrices.mulPose(Axis.YP.rotationDegrees((float) projector.getRotateY()));
            matrices.mulPose(Axis.ZP.rotationDegrees((float) projector.getRotateZ()));
            if (aimingWithBrush(world) && projector.getRotateX() == 0 && projector.getRotateY() == 0 && projector.getRotateZ() == 0) {
                drawProjectorRangeLines(matrices, panelScale);
            }
            matrices.scale(PIDSProjectorBlock.PROJECTOR_PANEL_SCALE * panelScale,
                    PIDSProjectorBlock.PROJECTOR_PANEL_SCALE * panelScale, 1F);
            matrices.scale(1F / 96F, 1F / 96F, 1F / 96F);
            return;
        }

        matrices.mulPose(Axis.XP.rotationDegrees(profile.rotateXDeg));
        matrices.translate(profile.translateX, profile.translateY, profile.translateZ);
        matrices.translate(0F, 0F, -SCRIPT_PANEL_OUTWARD);
        matrices.scale(1F / 96F, 1F / 96F, 1F / 96F);
    }

    private static void drawProjectorFrameIfAiming(Level world, Direction facing, PoseStack matrices,
                                                   MultiBufferSource vertexConsumers, PanelProfile profile) {
        if (!profile.projectorMode || !aimingWithBrush(world)) {
            return;
        }
        final VertexConsumer consumer = vertexConsumers.getBuffer(MoreRenderLayers.getLight(
                new ResourceLocation("jsblock:textures/block/light_1.png"), false));
        final float t = 1.5F;
        final float w = profile.canvasWidth;
        final float h = profile.canvasHeight;
        drawFrameStrip(matrices, consumer, facing, 0F, 0F, w, t);
        drawFrameStrip(matrices, consumer, facing, 0F, h - t, w, t);
        drawFrameStrip(matrices, consumer, facing, 0F, t, t, h - t * 2F);
        drawFrameStrip(matrices, consumer, facing, w - t, t, t, h - t * 2F);
    }

    private static void drawFrameStrip(PoseStack matrices, VertexConsumer consumer, Direction facing,
                                       float x, float y, float w, float h) {
        IDrawing.drawTexture(matrices, consumer, x, y, 0.1F, x + w, y + h, 0.1F,
                0, 0, 1, 1, facing, 0xFFFF0000, MAX_LIGHT_GLOWING);
    }

    private static boolean aimingWithBrush(Level world) {
        final Player player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        final boolean[] aiming = {false};
        IBlock.checkHoldingBrush(world, player, () -> aiming[0] = true);
        return aiming[0];
    }

    private static void drawProjectorRangeLines(PoseStack matrices, float panelScale) {
        final MultiBufferSource.BufferSource lines = MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
        final VertexConsumer consumer = lines.getBuffer(RenderType.lines());
        final Matrix4f pose = matrices.last().pose();
        final float width = 1.785F * panelScale;
        final float height = panelScale;
        rangeLine(consumer, pose, 0F, 0F, width, 0F);
        rangeLine(consumer, pose, 0F, 0F, 0F, height);
        rangeLine(consumer, pose, width, 0F, width, height);
        rangeLine(consumer, pose, 0F, height, width, height);
        lines.endBatch();
    }

    private static void rangeLine(VertexConsumer consumer, Matrix4f pose, float x1, float y1, float x2, float y2) {
        consumer.vertex(pose, x1, y1, 0F).color(1F, 0F, 0F, 1F).normal(0F, 0F, 1F).endVertex();
        consumer.vertex(pose, x2, y2, 0F).color(1F, 0F, 0F, 1F).normal(0F, 0F, 1F).endVertex();
    }

    private static void drawPresetBackground(ExtendedPIDSPreset preset, PIDSGeometry geometry, Direction facing,
                                             PoseStack matrices, MultiBufferSource vertexConsumers) {
        if (preset == null || preset.image == null) {
            return;
        }
        final VertexConsumer bg = vertexConsumers.getBuffer(MoreRenderLayers.getLight(preset.image, false));
        final float left = geometry.panelLeft();
        IDrawing.drawTexture(matrices, bg,
                left, geometry.panelOffsetY, 0F,
                left + geometry.panelWidth, geometry.panelOffsetY + geometry.panelHeight, 0F,
                0, 0, 1, 1, facing, ARGB_WHITE, MAX_LIGHT_GLOWING);
    }

    private static final class ScheduleBundle {
        final List<ScheduleEntry> schedules;
        final long panelPlatformId;

        ScheduleBundle(List<ScheduleEntry> schedules, long panelPlatformId) {
            this.schedules = schedules;
            this.panelPlatformId = panelPlatformId;
        }
    }

    private static ScheduleBundle collectSchedules(BlockPos pos, List<Long> platformIds) {
        final List<ScheduleEntry> scheduleList = new ArrayList<>();
        final long panelPlatformId;
        if (!platformIds.isEmpty()) {
            for (long platformId : platformIds) {
                scheduleList.addAll(ClientData.SCHEDULES_FOR_PLATFORM.getOrDefault(platformId, Collections.emptySet()));
            }
            panelPlatformId = 0L;
        } else {
            panelPlatformId = RailwayData.getClosePlatformId(ClientData.PLATFORMS, ClientData.DATA_CACHE, pos);
            scheduleList.addAll(ClientData.SCHEDULES_FOR_PLATFORM.getOrDefault(panelPlatformId, Collections.emptySet()));
        }
        Collections.sort(scheduleList);
        return new ScheduleBundle(scheduleList, panelPlatformId);
    }

    private static BlockPos keyBlock(Level world, BlockPos pos, Direction facing) {
        if (isKeyFacing(facing)) {
            return pos;
        }
        final BlockPos companion = pos.relative(facing);
        if (world.getBlockState(companion).getBlock() == world.getBlockState(pos).getBlock()) {
            return companion;
        }
        return pos;
    }

    private static boolean isKeyFacing(Direction facing) {
        return facing == Direction.NORTH || facing == Direction.EAST;
    }

    private static void reportPanelOnce(BlockPos pos, String message) {
        if (REPORTED_PANELS.add(pos.asLong() + "|" + message)) {
            JspidsMod.LOGGER.info("[YJCM-PIDS] {} at {}, {}, {}", message, pos.getX(), pos.getY(), pos.getZ());
        }
    }

    private static void reportPixelationFailure(String what, Throwable t) {
        if (pixelationFailureReported) {
            return;
        }
        pixelationFailureReported = true;
        JspidsMod.LOGGER.warn("[PIDS pixelation] Failed while {}; falling back to direct render. Reported once.", what, t);
    }

    public static String parseVariable(String str, Level world) {
        if (str == null) {
            return "";
        }
        long time = world.getDayTime() + 6000;
        long hours = time / 1000;
        long minutes = Math.round((time - (hours * 1000)) / 16.8);
        String timeString = String.format("%02d:%02d", hours % 24, minutes % 60);
        String weatherString = world.isRaining() ? "Raining" : world.isThundering() ? "Thundering" : "Sunny";
        String weatherChinString = world.isRaining() ? "下雨" : world.isThundering() ? "雷暴" : "晴天";
        int worldDay = (int) (world.getDayTime() / 24000L);
        int worldPlayer = world.players().size();
        String timeGreetings;
        if (time >= 6000 && time <= 12000) {
            timeGreetings = "Morning";
        } else if (time >= 12000 && time <= 18000) {
            timeGreetings = "Afternoon";
        } else {
            timeGreetings = "Night";
        }
        return str.replace("{time}", timeString)
                .replace("{day}", String.valueOf(worldDay))
                .replace("{weather}", weatherString)
                .replace("{time_period}", timeGreetings)
                .replace("{weatherChin}", weatherChinString)
                .replace("{worldPlayer}", String.valueOf(worldPlayer));
    }
}
