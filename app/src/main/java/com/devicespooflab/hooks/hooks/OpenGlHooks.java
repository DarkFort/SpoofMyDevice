package com.devicespooflab.hooks.hooks;

import com.devicespooflab.hooks.utils.ConfigManager;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Hooks OpenGL ES glGetString() to spoof GPU vendor and renderer.
 */
public class OpenGlHooks {

    private static final int GL_VENDOR = 0x1F00;
    private static final int GL_RENDERER = 0x1F01;

    private static final String[] GL_CLASSES = {
            "android.opengl.GLES10",
            "android.opengl.GLES20",
            "android.opengl.GLES30"
    };

    public static void hook(XC_LoadPackage.LoadPackageParam lpparam) {
        for (String className : GL_CLASSES) {
            Class<?> glClass = XposedHelpers.findClassIfExists(className, lpparam.classLoader);
            if (glClass == null) {
                continue;
            }
            try {
                XposedHelpers.findAndHookMethod(glClass, "glGetString", int.class, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        int name = (Integer) param.args[0];
                        if (name == GL_VENDOR) {
                            String vendor = ConfigManager.getGlVendor();
                            if (vendor != null) {
                                param.setResult(vendor);
                            }
                        } else if (name == GL_RENDERER) {
                            String renderer = ConfigManager.getGlRenderer();
                            if (renderer != null) {
                                param.setResult(renderer);
                            }
                        }
                    }
                });
            } catch (NoSuchMethodError ignored) {
            }
        }
    }
}
