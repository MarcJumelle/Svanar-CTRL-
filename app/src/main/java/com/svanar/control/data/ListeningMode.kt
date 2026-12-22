package com.svanar.control.data

/**
 * Official listening modes of HIFIMAN Svanar Wireless (1st generation) and battery consumption curves.
 * Note: 1st-gen hardware exposes no BLE control protocol; mode changes are triggered on the left earbud (3s hold).
 */
enum class ListeningMode(
    val id: String,
    val label: String,
    val maxHours: Float,
    val summary: String,
    val hardwareHint: String
) {
    HIFI(
        id = "hifi",
        label = "Hi-Fi",
        maxHours = 4f,
        summary = "DAC R2R Himalaya et amplification dédiée actifs à pleine puissance.",
        hardwareHint = "Mode par défaut à la sortie du boîtier triangulaire."
    ),
    ANC(
        id = "anc",
        label = "ANC",
        maxHours = 6f,
        summary = "Réduction active du bruit ambiant jusqu’à 35 dB.",
        hardwareHint = "Appui long 3 s sur l’écouteur gauche (les deux portés)."
    ),
    TRANSPARENCY(
        id = "transparency",
        label = "Transparence",
        maxHours = 7f,
        summary = "Laisse passer les voix et l’environnement sans retirer les écouteurs.",
        hardwareHint = "Appui long 3 s sur l’écouteur gauche pour basculer."
    );

    val drainPerHourPercent: Float
        get() = 100f / maxHours

    fun estimateRemainingMinutes(batteryPercent: Int): Int {
        val clamped = batteryPercent.coerceIn(0, 100)
        return kotlin.math.round((clamped / 100f) * maxHours * 60f).toInt()
    }

    companion object {
        fun fromId(id: String?): ListeningMode {
            return entries.firstOrNull { it.id == id } ?: HIFI
        }
    }
}
