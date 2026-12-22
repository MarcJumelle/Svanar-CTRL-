package com.svanar.control.data

/**
 * 10-band equalizer preset compatible with DynamicsProcessing and AutoEQ/Wavelet GraphicEQ export.
 */
data class EqPreset(
    val id: String,
    val name: String,
    val description: String,
    val gains: List<Float>,
    val preampDb: Float = 0f,
    val isCustom: Boolean = false
) {
    init {
        require(gains.size == EQ_FREQUENCIES.size) {
            "Expected ${EQ_FREQUENCIES.size} EQ bands, got ${gains.size}"
        }
    }

    /**
     * Serializes the curve into standard AutoEQ / Wavelet / Equalizer APO GraphicEQ syntax.
     */
    fun toGraphicEqString(): String {
        val pairs = EQ_FREQUENCIES.indices.joinToString("; ") { idx ->
            val clamped = gains[idx].coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
            "${EQ_FREQUENCIES[idx].toInt()} ${formatOneDecimal(clamped)}"
        }
        return "GraphicEQ: $pairs"
    }

    companion object {
        const val MIN_GAIN_DB = -12f
        const val MAX_GAIN_DB = 12f
        const val MIN_PREAMP_DB = -6f
        const val MAX_PREAMP_DB = 6f

        val EQ_FREQUENCIES = listOf(
            32f,
            64f,
            125f,
            250f,
            500f,
            1000f,
            2000f,
            4000f,
            8000f,
            16000f
        )

        val EQ_LABELS = listOf("32", "64", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

        val BUILTIN: List<EqPreset> = listOf(
            EqPreset(
                id = "neutral",
                name = "R2R Direct",
                description = "Courbe plate, signature d’origine du DAC R2R Himalaya.",
                gains = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
                preampDb = 0f
            ),
            EqPreset(
                id = "bass-warm",
                name = "Basses chaudes",
                description = "Assise infra-grave renforcée sans masquer les voix.",
                gains = listOf(4.5f, 4f, 2.5f, 0.5f, -0.5f, 0f, 0.5f, 1f, 1f, 0.5f),
                preampDb = -3f
            ),
            EqPreset(
                id = "vocal-studio",
                name = "Voix & Studio",
                description = "Médiums vocaux et intelligibilité acoustique mis en avant.",
                gains = listOf(-1.5f, -1f, 0f, 1f, 2.5f, 3f, 2f, 1f, 0f, -0.5f),
                preampDb = -2f
            ),
            EqPreset(
                id = "classical-stage",
                name = "Scène classique",
                description = "Aération dans le haut du spectre et grave tendu.",
                gains = listOf(2f, 1.5f, 0.5f, -0.5f, 0f, 0.5f, 1f, 2f, 2.5f, 3f),
                preampDb = -2f
            ),
            EqPreset(
                id = "treble-detail",
                name = "Détails aigus",
                description = "Précision accrue sur les transitoires et harmoniques.",
                gains = listOf(0f, 0f, -0.5f, -0.5f, 0f, 0.5f, 1.5f, 2.5f, 3.5f, 4f),
                preampDb = -2.5f
            ),
            EqPreset(
                id = "anc-comp",
                name = "Compens. ANC",
                description = "Équilibre subtil pour compenser la réduction active de bruit.",
                gains = listOf(3f, 2.5f, 1f, 0f, 0f, 0.5f, 1f, 1.5f, 1.5f, 1f),
                preampDb = -2f
            )
        )

        private fun formatOneDecimal(value: Float): String {
            val rounded = kotlin.math.round(value * 10f) / 10f
            return if (rounded == -0.0f) "0.0" else String.format(java.util.Locale.US, "%.1f", rounded)
        }
    }
}
