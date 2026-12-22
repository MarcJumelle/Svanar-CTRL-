package com.svanar.control.bluetooth

data class BatteryAlertDecision(
    val shouldNotify: Boolean,
    val shouldCancel: Boolean,
    val nextAlreadyAlerted: Boolean
)

/**
 * Pure Kotlin hysteresis evaluator for low-battery notifications.
 * Prevents alert spam when firmware battery readings fluctuate near the threshold.
 */
object BatteryAlertEvaluator {
    val SUPPORTED_THRESHOLDS: List<Int> = listOf(15, 20, 30)
    const val DEFAULT_THRESHOLD = 20
    const val HYSTERESIS_PERCENT = 5

    fun sanitizeThreshold(value: Int): Int {
        return SUPPORTED_THRESHOLDS.minByOrNull { kotlin.math.abs(it - value) } ?: DEFAULT_THRESHOLD
    }

    fun evaluate(
        enabled: Boolean,
        isSvanarConnected: Boolean,
        batteryPercent: Int?,
        thresholdPercent: Int,
        alreadyAlerted: Boolean
    ): BatteryAlertDecision {
        if (!enabled) {
            return BatteryAlertDecision(
                shouldNotify = false,
                shouldCancel = alreadyAlerted,
                nextAlreadyAlerted = false
            )
        }
        if (!isSvanarConnected || batteryPercent == null) {
            return BatteryAlertDecision(
                shouldNotify = false,
                shouldCancel = false,
                nextAlreadyAlerted = alreadyAlerted
            )
        }

        val threshold = sanitizeThreshold(thresholdPercent)
        return when {
            batteryPercent <= threshold && !alreadyAlerted -> BatteryAlertDecision(
                shouldNotify = true,
                shouldCancel = false,
                nextAlreadyAlerted = true
            )

            batteryPercent >= threshold + HYSTERESIS_PERCENT && alreadyAlerted -> BatteryAlertDecision(
                shouldNotify = false,
                shouldCancel = true,
                nextAlreadyAlerted = false
            )

            else -> BatteryAlertDecision(
                shouldNotify = false,
                shouldCancel = false,
                nextAlreadyAlerted = alreadyAlerted
            )
        }
    }
}
