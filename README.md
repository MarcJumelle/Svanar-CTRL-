# Svanar Control (Android)

Application Android native (Kotlin + Jetpack Compose) dédiée aux **HIFIMAN Svanar Wireless (1re génération)**.

Elle fournit un **égaliseur global 10 bandes** compatible avec toutes vos applications audio (Tidal, YouTube Music, Spotify, etc.) en Bluetooth **LDAC / AAC / SBC** via l’API Android native `DynamicsProcessing` (API 28+), la détection automatique **Bluetooth A2DP**, la lecture du **niveau de batterie HFP réel** et un suivi d’autonomie basé sur les courbes officielles des modes Hi-Fi, ANC et Transparence.

## Fonctionnalités

- **Égaliseur global (`DynamicsProcessing`)** : mode **10 bandes** (`32 Hz` à `16 kHz`, `±12 dB`) ou **paramétrique (PEQ)** avec courbe en direct, filtres *Low Shelf / Peak / High Shelf* (Fréquence, Gain, Q), rendu ISO 31 bandes, préamplificateur, limiteur anti-écrêtage et contournement A/B.
- **Import / Export AutoEQ & Wavelet** : import direct d’un fichier `.txt` AutoEQ / Equalizer APO (ou collage depuis le presse-papiers), profils personnalisés et export Wavelet / Equalizer APO.
- **Détection des apps en lecture** : affiche le nom réel de l’application qui diffuse de la musique (via `MediaSessionManager` et `ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION`), et reste vide lorsqu’aucune lecture n’est en cours.
- **Profil EQ automatique par application** : associez un préréglage spécifique à chaque application audio détectée pour basculer automatiquement en arrière-plan.
- **Tuile rapide & widget d’écran d’accueil** : activez ou coupez l’EQ global depuis les paramètres rapides Android (`Svanar EQ`) ou le widget compact affichant le profil actif et la batterie réelle.
- **Détection Bluetooth & batterie réelle** : repère automatiquement les *Svanar Wireless*, affiche le pourcentage de batterie HFP signalé par Android et active l’EQ au branchement.
- **Préréglages & export AutoEQ / Wavelet** : 6 profils calibrés, sauvegarde de profils personnels et copie directe au format `GraphicEQ:`.
- **Contrôle BLE direct (Hi-Fi / ANC / Transparence)** : pilote et synchronise en direct les modes matériels des Svanar Wireless 1re génération via le service BLE propriétaire `0xFF77` (`0xFF88` écriture / `0xFF99` notifications, trame 9 octets vérifiée CRC-16/CCITT-FALSE).
- **Guide des commandes tactiles & fiche technique** : aide-mémoire officiel 1re génération et procédure de réinitialisation Bluetooth.

> **Note matérielle (1re génération)** : bien qu’aucune app officielle *HIFIMAN* ne prenne en charge la 1re génération (*HIFIMAN Smart* est réservée à la 2e génération *Svanar Wireless II*), le protocole BLE propriétaire `0xFF77` identifié et validé sur matériel réel permet la bascule directe **Hi-Fi / ANC / Transparence** ainsi que sa synchronisation en direct. La batterie séparée (G/D/boîtier) n’est pas transmise par `0xFF99`.

## Récupérer l’APK (sans installer Android Studio)

À chaque `push` sur `main` ou `master`, le workflow GitHub Actions **Android CI & APK Build** :

1. Exécute les tests unitaires JUnit (`testDebugUnitTest`).
2. Lance **Android Lint** (`lintDebug`).
3. Compile les APK `debug` et `release`.

Pour installer l’APK sur votre téléphone :

1. Ouvrez l’onglet **Actions** du dépôt GitHub.
2. Sélectionnez la dernière exécution verte.
3. Téléchargez **`svanar-control-debug-apk`** (recommandé pour tester sans signature) puis dézippez et installez `app-debug.apk` sur Android.

### Releases signées (optionnel)

Pour signer automatiquement l’APK `release` dans la CI, configurez ces secrets dans **Settings → Secrets and variables → Actions** :

| Secret | Description |
| :--- | :--- |
| `KEYSTORE_BASE64` | Contenu du keystore `.jks` encodé en Base64 |
| `KEYSTORE_PASSWORD` | Mot de passe du keystore |
| `KEY_ALIAS` | Alias de la clé de signature |
| `KEY_PASSWORD` | Mot de passe de la clé |

Poussez ensuite un tag `v1.0.0` pour publier automatiquement une GitHub Release avec les APK.

## Build local

Prérequis : **JDK 17**, **Android Studio** (API 35) ou **Gradle 8.10.2**.

```bash
# Générer le wrapper Gradle si nécessaire (hors Android Studio)
gradle wrapper --gradle-version 8.10.2

# Tests unitaires et Lint
./gradlew testDebugUnitTest lintDebug

# Build APK Debug
./gradlew assembleDebug
```

L’APK est généré dans `app/build/outputs/apk/debug/app-debug.apk`.

## Configuration audio recommandée

1. Autorisez les permissions **Bluetooth** et **Notifications** au premier lancement.
2. Activez **Moteur EQ global** et accordez l’accès à la **détection des apps en lecture** si vous souhaitez voir le nom de l’application active (YouTube Music, Tidal, Spotify, etc.).
3. Dans les options développeur Android, réglez la qualité **LDAC** sur *Qualité audio (990/909 kbps)* ou *Meilleur effort*.

## Structure du projet

```text
app/src/main/java/com/svanar/control/
├── audio/       # DynamicsEqController (DynamicsProcessing) & SvanarAudioService
├── bluetooth/   # SvanarBluetoothMonitor (A2DP + batterie HFP)
├── data/        # EqPreset, ListeningMode, SvanarSpecs, SvanarRepository
└── ui/          # Thème Compose, MainViewModel et 4 écrans (Contrôle, Égaliseur, Gestes, Specs)
app/src/test/    # Tests unitaires JVM (JUnit 4)
docs/            # Architecture technique & fiche matérielle vérifiée
```

Voir aussi : [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/SVANAR_SPECS.md](docs/SVANAR_SPECS.md) et [CONTRIBUTING.md](CONTRIBUTING.md).
