package com.devicespooflab.hooks.hooks;

import android.content.ContentResolver;

import com.devicespooflab.hooks.utils.ConfigManager;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Hooks Settings.Secure.getString() to spoof Android ID and GSF ID.
 *
 * IMPORTANT: Uses narrow hooks on Settings.Secure.getString() rather than
 * broad ContentResolver.query() hooks which would break many apps.
 */
public class SettingsHooks {

    private static final String ANDROID_ID = "android_id";
    private static final String GSF_ID = "gsf_id";
    private static final String BLUETOOTH_ADDRESS = "bluetooth_address";
    private static final String BLUETOOTH_NAME = "bluetooth_name";
    private static final String DEVICE_NAME = "device_name";
    private static final String DEVELOPMENT_SETTINGS_ENABLED = "development_settings_enabled";
    private static final String ADB_ENABLED = "adb_enabled";
    private static final String ADB_WIFI_ENABLED = "adb_wifi_enabled";

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> settingsSecure = XposedHelpers.findClassIfExists(
                "android.provider.Settings$Secure",
                lpparam.classLoader
        );
        if (settingsSecure != null) {
            hookSettingsClass(settingsSecure);
        }

        Class<?> settingsGlobal = XposedHelpers.findClassIfExists(
                "android.provider.Settings$Global",
                lpparam.classLoader
        );
        if (settingsGlobal != null) {
            hookSettingsClass(settingsGlobal);
        }
    }

    private static void hookSettingsClass(Class<?> settingsClass) {
        XC_MethodHook stringHook = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                String spoofed = resolveStringSetting((String) param.args[1]);
                if (spoofed != null) {
                    param.setResult(spoofed);
                }
            }
        };

        try {
            XposedHelpers.findAndHookMethod(settingsClass, "getString",
                    ContentResolver.class, String.class, stringHook);
        } catch (NoSuchMethodError ignored) {
        }

        try {
            XposedHelpers.findAndHookMethod(settingsClass, "getString",
                    ContentResolver.class, String.class, String.class, stringHook);
        } catch (NoSuchMethodError ignored) {
        }

        XC_MethodHook intHook = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (isHiddenDevFlag((String) param.args[1])) {
                    param.setResult(0);
                }
            }
        };

        try {
            XposedHelpers.findAndHookMethod(settingsClass, "getInt",
                    ContentResolver.class, String.class, intHook);
        } catch (NoSuchMethodError ignored) {
        }

        try {
            XposedHelpers.findAndHookMethod(settingsClass, "getInt",
                    ContentResolver.class, String.class, int.class, intHook);
        } catch (NoSuchMethodError ignored) {
        }
    }

    private static String resolveStringSetting(String name) {
        if (name == null) {
            return null;
        }
        if (ANDROID_ID.equals(name)) {
            return ConfigManager.getAndroidId();
        }
        if (name.contains("gsf") || GSF_ID.equals(name)) {
            return ConfigManager.getGSFId();
        }
        if (BLUETOOTH_ADDRESS.equals(name)) {
            return ConfigManager.getBluetoothMac();
        }
        if (BLUETOOTH_NAME.equals(name) || DEVICE_NAME.equals(name)) {
            return ConfigManager.getBluetoothName();
        }
        if (isHiddenDevFlag(name)) {
            return "0";
        }
        return null;
    }

    private static boolean isHiddenDevFlag(String name) {
        return DEVELOPMENT_SETTINGS_ENABLED.equals(name)
                || ADB_ENABLED.equals(name)
                || ADB_WIFI_ENABLED.equals(name);
    }
}
