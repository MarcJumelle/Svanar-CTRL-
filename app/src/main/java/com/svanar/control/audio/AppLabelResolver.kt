package com.svanar.control.audio

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * Resolves Android audio app package names into human-readable display names.
 */
object AppLabelResolver {
    fun resolve(context: Context, packageName: String): String {
        val pm = context.packageManager
        try {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            val label = pm.getApplicationLabel(appInfo).toString().trim()
            if (label.isNotEmpty() && label != packageName) {
                return label
            }
        } catch (_: PackageManager.NameNotFoundException) {
            // Fall through to readable formatting
        }
        return formatFallback(packageName)
    }

    internal fun formatFallback(packageName: String): String {
        val trimmed = packageName.trim()
        if (trimmed.isEmpty()) return ""
        val segments = trimmed.split('.').filter { it.isNotBlank() }
        val last = segments.lastOrNull() ?: trimmed
        val cleaned = if (last.equals("music", ignoreCase = true) && segments.size >= 2) {
            val prev = segments[segments.lastIndex - 1]
            if (prev in setOf("android", "apps", "app", "com", "org", "net")) {
                "Music"
            } else {
                "$prev $last"
            }
        } else {
            last
        }
        return cleaned
            .replace('_', ' ')
            .replace('-', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { it.uppercaseChar() }
            }
    }
}
