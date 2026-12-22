# Changelog

Toutes les modifications notables de **Svanar Control** sont documentées dans ce fichier.

## [1.0.0] - 2026-12-22

### Ajouté
- Application Android native Kotlin / Jetpack Compose (`minSdk 28`, `targetSdk 35`).
- Moteur d’égalisation global 10 bandes (`DynamicsProcessing` + limiteur anti-écrêtage) attaché aux sessions audio (Tidal, Spotify, etc.) et à la sortie globale (`session 0`).
- Service au premier plan (`mediaPlayback`) avec notification silencieuse persistante.
- Moniteur Bluetooth A2DP détectant les *HIFIMAN Svanar Wireless* et lisant la batterie HFP réelle via `BATTERY_LEVEL_CHANGED`.
- Préréglages calibrés, sauvegarde de profils personnels et export `GraphicEQ` pour Wavelet / AutoEQ.
- Suivi d’autonomie par mode (Hi-Fi 4 h, ANC 6 h, Transparence 7 h) et compteur de charges du boîtier.
- Guide des commandes tactiles et fiche technique officielle de la 1re génération.
- Tests unitaires JVM (JUnit 4), Android Lint et pipeline CI/CD GitHub Actions générant les APK `debug` et `release`.
