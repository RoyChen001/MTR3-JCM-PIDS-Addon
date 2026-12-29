package com.jspids.screen;

import com.jspids.config.AddonConfig;
import com.jspids.script.ScriptEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Addon client settings screen managing {@code config/jspids.json}.
 */
public class AddonConfigScreen extends Screen {
    private final Screen parent;

    private boolean scriptErrorNotifications;
    private boolean scriptDebugMode;
    private boolean skipScriptParsing;
    private boolean scriptRestrictionsDisabled;
    private boolean scriptShowLogSource;
    private boolean legacyConfigUi;

    public AddonConfigScreen(Screen parent) {
        super(Component.translatable("gui.jspids.config.title"));
        this.parent = parent;
        loadFromConfig();
    }

    private void loadFromConfig() {
        scriptErrorNotifications = AddonConfig.isScriptErrorNotificationEnabled();
        scriptDebugMode = AddonConfig.getScriptDebugMode();
        skipScriptParsing = AddonConfig.getSkipScriptParsing();
        scriptRestrictionsDisabled = AddonConfig.getScriptRestrictionsDisabled();
        scriptShowLogSource = AddonConfig.getScriptShowLogSource();
        legacyConfigUi = AddonConfig.getLegacyConfigUi();
    }

    @Override
    protected void init() {
        final int btnW = Math.min(260, width - 40);
        final int x = (width - btnW) / 2;
        int y = 42;
        final int step = 24;

        addRenderableWidget(Button.builder(toggleLabel("gui.jspids.config.error_notifications", scriptErrorNotifications), b -> {
            scriptErrorNotifications = !scriptErrorNotifications;
            b.setMessage(toggleLabel("gui.jspids.config.error_notifications", scriptErrorNotifications));
        }).bounds(x, y, btnW, 20).build());
        y += step;

        addRenderableWidget(Button.builder(toggleLabel("gui.jspids.config.debug_overlay", scriptDebugMode), b -> {
            scriptDebugMode = !scriptDebugMode;
            b.setMessage(toggleLabel("gui.jspids.config.debug_overlay", scriptDebugMode));
        }).bounds(x, y, btnW, 20).build());
        y += step;

        addRenderableWidget(Button.builder(toggleLabel("gui.jspids.config.disable_scripting", skipScriptParsing), b -> {
            skipScriptParsing = !skipScriptParsing;
            b.setMessage(toggleLabel("gui.jspids.config.disable_scripting", skipScriptParsing));
        }).bounds(x, y, btnW, 20).build());
        y += step;

        addRenderableWidget(Button.builder(toggleLabel("gui.jspids.config.disable_restrictions", scriptRestrictionsDisabled), b -> {
            if (!scriptRestrictionsDisabled) {
                Minecraft.getInstance().setScreen(new ScriptRestrictionWarningScreen(
                        () -> {
                            scriptRestrictionsDisabled = true;
                            Minecraft.getInstance().setScreen(this);
                        },
                        () -> Minecraft.getInstance().setScreen(this)
                ));
            } else {
                scriptRestrictionsDisabled = false;
                b.setMessage(toggleLabel("gui.jspids.config.disable_restrictions", false));
            }
        }).bounds(x, y, btnW, 20).build());
        y += step;

        addRenderableWidget(Button.builder(toggleLabel("gui.jspids.config.show_log_source", scriptShowLogSource), b -> {
            scriptShowLogSource = !scriptShowLogSource;
            b.setMessage(toggleLabel("gui.jspids.config.show_log_source", scriptShowLogSource));
        }).bounds(x, y, btnW, 20).build());
        y += step;

        addRenderableWidget(Button.builder(toggleLabel("gui.jspids.config.legacy_ui", legacyConfigUi), b -> {
            legacyConfigUi = !legacyConfigUi;
            b.setMessage(toggleLabel("gui.jspids.config.legacy_ui", legacyConfigUi));
        }).bounds(x, y, btnW, 20).build());

        final int bottomY = height - 28;
        final int halfW = (btnW - 8) / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.jspids.config.reset"), b -> {
            AddonConfig.loadDefaults();
            loadFromConfig();
            rebuildWidgets();
        }).bounds(x, bottomY, halfW, 20).build());

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> {
            saveAndClose();
        }).bounds(x + halfW + 8, bottomY, halfW, 20).build());
    }

    private Component toggleLabel(String key, boolean enabled) {
        return Component.translatable(key).append(": ").append(enabled ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    private void saveAndClose() {
        AddonConfig.setScriptErrorNotification(scriptErrorNotifications);
        AddonConfig.setScriptDebugMode(scriptDebugMode);
        AddonConfig.setSkipScriptParsing(skipScriptParsing);
        AddonConfig.setScriptRestrictionsDisabled(scriptRestrictionsDisabled);
        AddonConfig.setScriptShowLogSource(scriptShowLogSource);
        AddonConfig.setLegacyConfigUi(legacyConfigUi);
        ScriptEngine.shutter().setEnabled(!scriptRestrictionsDisabled);
        AddonConfig.writeConfig();
        onClose();
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 16, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, delta);
    }
}
