package com.svanar.control.data

data class SvanarGesture(
    val sideLabel: String,
    val gestureLabel: String,
    val action: String,
    val detail: String
)

data class SvanarSpec(
    val label: String,
    val value: String,
    val note: String? = null
)

object SvanarSpecs {
    val gestures: List<SvanarGesture> = listOf(
        SvanarGesture(
            sideLabel = "G ou D",
            gestureLabel = "1 toucher",
            action = "Lecture / Pause",
            detail = "Fonctionne sur la façade tactile gauche ou droite."
        ),
        SvanarGesture(
            sideLabel = "G ou D",
            gestureLabel = "2 touchers",
            action = "Piste précédente / Appel",
            detail = "Revient au morceau précédent, ou décroche / raccroche un appel."
        ),
        SvanarGesture(
            sideLabel = "G ou D",
            gestureLabel = "3 touchers",
            action = "Piste suivante",
            detail = "Passe au morceau suivant depuis l’un ou l’autre écouteur."
        ),
        SvanarGesture(
            sideLabel = "Gauche",
            gestureLabel = "Appui long 3 s",
            action = "Changer de mode",
            detail = "Cycle Hi-Fi, ANC (−35 dB) et Transparence. Les deux écouteurs doivent être portés."
        ),
        SvanarGesture(
            sideLabel = "Droit",
            gestureLabel = "Appui long 3 s",
            action = "Assistant vocal",
            detail = "Active l’assistant du téléphone (ou refuse un appel entrant)."
        ),
        SvanarGesture(
            sideLabel = "G ou D",
            gestureLabel = "Maintien 3 s (appel)",
            action = "Rejeter l’appel",
            detail = "Refuse une sonnerie entrante sans sortir le téléphone."
        )
    )

    val specs: List<SvanarSpec> = listOf(
        SvanarSpec("Réponse en fréquence", "10 Hz – 35 kHz"),
        SvanarSpec("Transducteur", "Dynamique Topology", "Membrane à revêtement nanoparticulaire"),
        SvanarSpec("Conversion", "DAC R2R Himalaya", "Architecture discrète intégrée"),
        SvanarSpec("Bluetooth", "Version 5.2", "Portée nominale ~15 m"),
        SvanarSpec("Codecs supportés", "LDAC · AAC · SBC"),
        SvanarSpec("Réduction active (ANC)", "Jusqu’à 35 dB"),
        SvanarSpec("Autonomie Hi-Fi", "Jusqu’à 4 h"),
        SvanarSpec("Autonomie ANC", "Jusqu’à 6 h"),
        SvanarSpec("Autonomie Transparence", "Jusqu’à 7 h"),
        SvanarSpec("Temps de charge", "1 h / 3 h", "Écouteurs / boîtier triangulaire"),
        SvanarSpec("Étanchéité", "IPX5"),
        SvanarSpec(
            "App constructeur",
            "Aucune (1re gén.)",
            "HIFIMAN Smart est réservée à la 2e génération (Svanar Wireless II)"
        )
    )
}
