package com.glitch.agentconnect

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

data class LaunchableApp(
    val packageName: String,
    val label: String
)

/**
 * Lists only activities exposed in Android's launcher. It does not enumerate
 * private components or invoke arbitrary exported activities.
 */
object AppLaunchCatalog {
    private fun launcherIntent() = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

    fun list(context: Context, limit: Int = 80): List<LaunchableApp> {
        val packageManager = context.packageManager
        return runCatching {
            packageManager.queryIntentActivities(launcherIntent(), PackageManager.MATCH_DEFAULT_ONLY)
                .mapNotNull { resolveInfo ->
                    val appInfo = resolveInfo.activityInfo?.applicationInfo ?: return@mapNotNull null
                    val packageName = appInfo.packageName?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                    val label = runCatching {
                        resolveInfo.loadLabel(packageManager).toString()
                    }.getOrDefault(packageName).ifBlank { packageName }
                    LaunchableApp(packageName, label)
                }
                .distinctBy(LaunchableApp::packageName)
                .sortedBy { it.label.lowercase() }
                .take(limit.coerceIn(1, 200))
        }.getOrDefault(emptyList())
    }

    fun find(context: Context, packageName: String): LaunchableApp? {
        val normalized = packageName.trim()
        if (normalized.isBlank() || normalized.length > 255) return null
        return list(context, limit = 200).firstOrNull { it.packageName == normalized }
    }

    fun createLaunchIntent(
        context: Context,
        packageName: String,
        openAdjacent: Boolean
    ): Intent? {
        if (find(context, packageName) == null) return null
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return null
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (openAdjacent) {
            // Android may honor this only when multi-window/adjacent launch is
            // supported by the device, launcher and target application.
            intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
        }
        return intent
    }
}
