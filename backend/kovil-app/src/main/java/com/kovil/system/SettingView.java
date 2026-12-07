package com.kovil.system;

import com.kovil.system.registry.ResolvedSetting;
import com.kovil.system.registry.SettingSpec;

/** Spec plus effective value for the control center. {@code version} is 0 before any history. */
public record SettingView(
    SettingSpec spec, ResolvedSetting resolved, int version, boolean editable) {}
