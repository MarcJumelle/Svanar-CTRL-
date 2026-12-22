package com.svanar.control.data

/**
 * Pure Kotlin helper selecting an automatic EQ preset based on currently playing apps.
 */
object AutoPresetMatcher {
    fun resolvePresetId(
        playingApps: List<String>,
        rules: Map<String, String>,
        availablePresetIds: Set<String>
    ): Pair<String, String>? {
        for (appName in playingApps) {
            val matchedEntry = rules.entries.firstOrNull { (ruleApp, _) ->
                ruleApp.equals(appName, ignoreCase = true)
            } ?: continue
            val presetId = matchedEntry.value
            if (presetId in availablePresetIds) {
                return appName to presetId
            }
        }
        return null
    }
}
