package com.devicespooflab.hooks.hooks;

import com.devicespooflab.hooks.utils.ConfigManager;

import java.net.NetworkInterface;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Hooks Wi-Fi and NetworkInterface identifiers (MAC address, SSID, BSSID).
 */
public class WifiHooks {

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        hookWifiInfo(lpparam);
        hookNetworkInterface();
    }

    private static void hookWifiInfo(XC_LoadPackage.LoadPackageParam lpparam) {
        Class<?> wifiInfoClass = XposedHelpers.findClassIfExists(
                "android.net.wifi.WifiInfo",
                lpparam.classLoader
        );
        if (wifiInfoClass == null) {
            return;
        }

        try {
            XposedHelpers.findAndHookMethod(wifiInfoClass, "getMacAddress", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    String mac = ConfigManager.getWifiMac();
                    if (mac != null) {
                        param.setResult(mac);
                    }
                }
            });
        } catch (NoSuchMethodError ignored) {
        }

        try {
            XposedHelpers.findAndHookMethod(wifiInfoClass, "getSSID", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    String ssid = ConfigManager.getWifiSsid();
                    if (ssid != null) {
                        if (!ssid.startsWith("\"") && !"<unknown ssid>".equalsIgnoreCase(ssid)) {
                            param.setResult("\"" + ssid + "\"");
                        } else {
                            param.setResult(ssid);
                        }
                    }
                }
            });
        } catch (NoSuchMethodError ignored) {
        }

        try {
            XposedHelpers.findAndHookMethod(wifiInfoClass, "getBSSID", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    String bssid = ConfigManager.getWifiBssid();
                    if (bssid != null) {
                        param.setResult(bssid);
                    }
                }
            });
        } catch (NoSuchMethodError ignored) {
        }
    }

    private static void hookNetworkInterface() {
        try {
            XposedHelpers.findAndHookMethod(NetworkInterface.class, "getHardwareAddress", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    String mac = ConfigManager.getWifiMac();
                    if (mac == null) {
                        return;
                    }
                    NetworkInterface iface = (NetworkInterface) param.thisObject;
                    String name = iface != null ? iface.getName() : null;
                    if (name != null && (name.startsWith("wlan") || name.startsWith("eth"))) {
                        byte[] parsed = parseMacBytes(mac);
                        if (parsed != null) {
                            param.setResult(parsed);
                        }
                    }
                }
            });
        } catch (NoSuchMethodError ignored) {
        }
    }

    private static byte[] parseMacBytes(String mac) {
        String clean = mac.replace(":", "").replace("-", "").trim();
        if (clean.length() != 12) {
            return null;
        }
        try {
            byte[] bytes = new byte[6];
            for (int i = 0; i < 6; i++) {
                bytes[i] = (byte) Integer.parseInt(clean.substring(i * 2, i * 2 + 2), 16);
            }
            return bytes;
        } catch (Exception ignored) {
            return null;
        }
    }
}
