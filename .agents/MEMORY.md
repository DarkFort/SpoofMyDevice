# MEMORY — SpoofMyDevice (Per-App Profiles + Full Spoof)

## Проект и стек
- **Репозиторий:** `C:\Users\admin\.gemini\antigravity\scratch\SpoofMyDevice` (форк `BuSung-dev/SpoofMyDevice`, v2.0.1)
- **Стек:** Android (Kotlin + Jetpack Compose Material 3 для UI, Java для LSPosed/Xposed хуков), Gradle 9.5.0, AGP 9.3.0, Kotlin 2.3.21, `compileSdk = 37`, `minSdk = 26`, `targetSdk = 37`.
- **Локальный SDK:** `%LOCALAPPDATA%\Android\Sdk` (устанавливается через `cmdline-tools`).

## Что уже есть в SpoofMyDevice 2.0.1
- **Профили и привязки к приложениям:** `AppProfileStore.java` (`app_profiles.json`), `ConfigProvider.java`, `ConfigBridgeReceiver.java`, `ProfileEditorScreen.kt`, `AppProfileAssignmentScreen.kt`, `DeviceSettingsScreen.kt`.
- **Хуки:** `BuildHooks`, `BuildSerialHooks`, `SystemPropertiesHooks`, `VendorSystemPropertiesHooks`, `JavaSystemPropertyHooks`, `GetPropHooks`, `SettingsHooks` (Android ID, GSF ID), `TelephonyHooks` (IMEI/MEID/IMSI/ICCID/Phone/SIM/Operator), `AdvertisingIdHooks` (GAID), `AppSetIdHooks`, `MediaDrmHooks`, `WebViewHooks`, `DisplayHooks`, `LocaleHooks`, `HardwareHooks` (пока хардкод 8 ядер / 12GB RAM), `EmulatorDetectionHooks`, `PackageManagerHooks`.

## Что добавлено (из PrivacyKit / по запросу пользователя)
- **Wi-Fi и сеть:** [WifiHooks.java](file:///C:/Users/admin/.gemini/antigravity/scratch/SpoofMyDevice/app/src/main/java/com/devicespooflab/hooks/hooks/WifiHooks.java) (MAC-адрес `WifiInfo.getMacAddress()`, SSID, BSSID, `NetworkInterface.getHardwareAddress()`).
- **Bluetooth:** [BluetoothHooks.java](file:///C:/Users/admin/.gemini/antigravity/scratch/SpoofMyDevice/app/src/main/java/com/devicespooflab/hooks/hooks/BluetoothHooks.java) (`BluetoothAdapter.getAddress()`, `BluetoothAdapter.getName()`) + `SettingsHooks` (`bluetooth_address`, `bluetooth_name`, `device_name`).
- **GPU / OpenGL:** [OpenGlHooks.java](file:///C:/Users/admin/.gemini/antigravity/scratch/SpoofMyDevice/app/src/main/java/com/devicespooflab/hooks/hooks/OpenGlHooks.java) (`GLES10`/`GLES20`/`GLES30.glGetString` для `GL_VENDOR`, `GL_RENDERER`).
- **Настраиваемое железо в профиле:** CPU cores и RAM (GB) в `HardwareHooks.java` через `ConfigManager`.
- **Root-изоляция данных профилей:** [RootProfileDataManager.kt](file:///C:/Users/admin/.gemini/antigravity/scratch/SpoofMyDevice/app/src/main/java/com/devicespooflab/hooks/data/RootProfileDataManager.kt) (атомарное переключение `/data/user/0/<pkg>` в контейнеры `files/containers/<pkg>/<profileId>` с сохранением UID/GID и SELinux `restorecon` + запуск из [AppProfileAssignmentScreen.kt](file:///C:/Users/admin/.gemini/antigravity/scratch/SpoofMyDevice/app/src/main/java/com/devicespooflab/hooks/ui/AppProfileAssignmentScreen.kt)).
- **UI и локализация:** поля в `ProfileEditorState`/`DeviceSettingsScreen.kt`, генератор в `RandomGenerator.java`, русский перевод (`values-ru/strings.xml`).
- **Сборка:** `.\gradlew.bat testDebugUnitTest assembleDebug` — успешно, APK в `app\build\outputs\apk\debug\app-debug.apk`.

## Команды проверки и сборки
- Сборка debug APK: `.\gradlew.bat assembleDebug` -> `app\build\outputs\apk\debug\app-debug.apk`
- Юнит-тесты: `.\gradlew.bat testDebugUnitTest`
