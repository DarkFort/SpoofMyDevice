package com.devicespooflab.hooks.hooks;

import com.devicespooflab.hooks.utils.ConfigManager;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Hooks BluetoothAdapter methods to spoof Bluetooth MAC address and device name.
 */
public class BluetoothHooks {

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> bluetoothAdapter = XposedHelpers.findClassIfExists(
                "android.bluetooth.BluetoothAdapter",
                lpparam.classLoader
        );
        if (bluetoothAdapter == null) {
            return;
        }

        try {
            XposedHelpers.findAndHookMethod(bluetoothAdapter, "getAddress", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    String btMac = ConfigManager.getBluetoothMac();
                    if (btMac != null) {
                        param.setResult(btMac);
                    }
                }
            });
        } catch (NoSuchMethodError ignored) {
        }

        try {
            XposedHelpers.findAndHookMethod(bluetoothAdapter, "getName", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    String btName = ConfigManager.getBluetoothName();
                    if (btName != null) {
                        param.setResult(btName);
                    }
                }
            });
        } catch (NoSuchMethodError ignored) {
        }
    }
}
