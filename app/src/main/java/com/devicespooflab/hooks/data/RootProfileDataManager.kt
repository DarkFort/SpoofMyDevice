package com.devicespooflab.hooks.data

import android.content.Context
import android.content.Intent
import java.io.File

/**
 * Manages root-based per-app data isolation by swapping /data/user/0/<package>
 * between isolated profile containers inside app-private storage.
 */
object RootProfileDataManager {

    private const val PREFS_NAME = "root_profile_containers"
    private const val KEY_ACTIVE_PREFIX = "active_container_"
    private const val DEFAULT_CONTAINER_ID = "__default__"
    private val SAFE_ID_REGEX = Regex("^[a-zA-Z0-9._-]+$")

    data class SwitchResult(
        val success: Boolean,
        val errorMessage: String? = null,
    )

    fun isRootAvailable(): Boolean {
        val result = runSu("id")
        return result.exitCode == 0 && result.output.contains("uid=0")
    }

    fun getActiveContainerId(context: Context, packageName: String): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ACTIVE_PREFIX + packageName, null)
    }

    fun hasSavedContainer(context: Context, packageName: String, profileId: String): Boolean {
        if (!isSafeToken(packageName) || !isSafeToken(profileId)) {
            return false
        }
        val containerDir = containerDir(context, packageName, profileId)
        val result = runSu("[ -d '${containerDir.absolutePath}' ] && echo 1 || echo 0")
        return result.exitCode == 0 && result.output.trim() == "1"
    }

    fun switchAndLaunch(
        context: Context,
        packageName: String,
        targetProfileId: String?,
    ): SwitchResult {
        if (!isSafeToken(packageName)) {
            return SwitchResult(false, "Invalid package name")
        }
        val targetId = targetProfileId ?: DEFAULT_CONTAINER_ID
        if (!isSafeToken(targetId)) {
            return SwitchResult(false, "Invalid profile id")
        }

        if (!isRootAvailable()) {
            return SwitchResult(false, "Root (su) access is required for isolated profile switching")
        }

        val currentId = getActiveContainerId(context, packageName) ?: DEFAULT_CONTAINER_ID
        if (currentId != targetId) {
            val liveDir = "/data/user/0/$packageName"
            val containersRoot = File(context.filesDir, "containers/$packageName").absolutePath
            val backupDir = "$containersRoot/$currentId"
            val targetDir = "$containersRoot/$targetId"

            val uidGid = resolveUidGid(context, packageName, liveDir)
                ?: return SwitchResult(false, "Cannot resolve UID/GID for $packageName")

            val script = buildString {
                append("set -e\n")
                append("am force-stop '$packageName'\n")
                append("mkdir -p '$containersRoot'\n")
                append("if [ -d '$liveDir' ]; then\n")
                append("  rm -rf '$backupDir'\n")
                append("  mv '$liveDir' '$backupDir'\n")
                append("fi\n")
                append("if [ -d '$targetDir' ]; then\n")
                append("  mv '$targetDir' '$liveDir'\n")
                append("else\n")
                append("  mkdir -p '$liveDir'\n")
                append("  chmod 700 '$liveDir'\n")
                append("fi\n")
                append("chown -R '$uidGid' '$liveDir'\n")
                append("restorecon -RF '$liveDir' 2>/dev/null || true\n")
            }

            val swapResult = runSu(script)
            if (swapResult.exitCode != 0) {
                return SwitchResult(false, "Failed to switch container: ${swapResult.output}")
            }

            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE_PREFIX + packageName, targetId)
                .apply()
        } else {
            runSu("am force-stop '$packageName'")
        }

        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent == null) {
            return SwitchResult(false, "No launcher activity found for $packageName")
        }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        return SwitchResult(true)
    }

    fun deleteContainer(context: Context, packageName: String, profileId: String) {
        if (!isSafeToken(packageName) || !isSafeToken(profileId)) {
            return
        }
        val dir = containerDir(context, packageName, profileId).absolutePath
        runSu("rm -rf '$dir'")
    }

    private fun resolveUidGid(context: Context, packageName: String, liveDir: String): String? {
        val statResult = runSu("stat -c '%u:%g' '$liveDir' 2>/dev/null")
        val statValue = statResult.output.trim()
        if (statResult.exitCode == 0 && statValue.matches(Regex("^\\d+:\\d+$"))) {
            return statValue
        }
        return try {
            val uid = context.packageManager.getApplicationInfo(packageName, 0).uid
            if (uid > 0) "$uid:$uid" else null
        } catch (_: Exception) {
            null
        }
    }

    private fun containerDir(context: Context, packageName: String, profileId: String): File {
        return File(context.filesDir, "containers/$packageName/$profileId")
    }

    private fun isSafeToken(value: String): Boolean {
        return value.isNotBlank() && SAFE_ID_REGEX.matches(value) && !value.contains("..")
    }

    private data class SuResult(val exitCode: Int, val output: String)

    private fun runSu(command: String): SuResult {
        return try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val exitCode = process.waitFor()
            SuResult(exitCode, output.trim())
        } catch (exception: Exception) {
            SuResult(-1, exception.message ?: "su execution failed")
        }
    }
}
