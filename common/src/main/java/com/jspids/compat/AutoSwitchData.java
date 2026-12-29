package com.jspids.compat;

/**
 * Plain value holder for the nine YJCM PIDS auto-switch fields, keeping common code free of
 * loader-prefixed {@code com.jsblock.*} types.
 */
public final class AutoSwitchData {
    public static final AutoSwitchData EMPTY = new AutoSwitchData(false, "", 0, 0, false, "", 0, 0, false);

    public final boolean autoSwitchEnabled;
    public final String autoSwitchPreset;
    public final int autoSwitchCountdown;
    public final int autoSwitchDuration;
    public final boolean depAutoSwitchEnabled;
    public final String depAutoSwitchPreset;
    public final int depAutoSwitchCountdown;
    public final int depAutoSwitchDuration;
    public final boolean depAutoSwitchUntilClose;

    public AutoSwitchData(boolean autoSwitchEnabled, String autoSwitchPreset,
                          int autoSwitchCountdown, int autoSwitchDuration,
                          boolean depAutoSwitchEnabled, String depAutoSwitchPreset,
                          int depAutoSwitchCountdown, int depAutoSwitchDuration,
                          boolean depAutoSwitchUntilClose) {
        this.autoSwitchEnabled = autoSwitchEnabled;
        this.autoSwitchPreset = autoSwitchPreset == null ? "" : autoSwitchPreset;
        this.autoSwitchCountdown = autoSwitchCountdown;
        this.autoSwitchDuration = autoSwitchDuration;
        this.depAutoSwitchEnabled = depAutoSwitchEnabled;
        this.depAutoSwitchPreset = depAutoSwitchPreset == null ? "" : depAutoSwitchPreset;
        this.depAutoSwitchCountdown = depAutoSwitchCountdown;
        this.depAutoSwitchDuration = depAutoSwitchDuration;
        this.depAutoSwitchUntilClose = depAutoSwitchUntilClose;
    }
}
