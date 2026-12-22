# Architecture technique

## Vue d’ensemble

```text
Tidal / Apps audio  ──►  Broadcast ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION
        │                              │
        ▼                              ▼
   Mixage Android (session 0)    SvanarAudioService (Foreground Service)
        │                              │
        └──────────► DynamicsEqController (DynamicsProcessing API 28+)
                                       │
                                       ▼
                        Sortie Bluetooth A2DP (LDAC / AAC / SBC)
                                       │
                                       ▼
                         HIFIMAN Svanar Wireless (1re gén.)
```

## Composants principaux

1. **`DynamicsEqController`** (`audio/DynamicsEqController.kt`)
   - Configure un `DynamicsProcessing` stéréo avec :
     - `preEq` : 10 bandes centrées sur `32, 64, 125, 250, 500, 1k, 2k, 4k, 8k, 16k Hz` (fréquences de coupure supérieures calculées par moyenne géométrique).
     - `inputGain` : préamplification `-6 dB` à `+6 dB` pour éviter toute saturation numérique.
     - `limiter` : limiteur doux à `-0.5 dB` empêchant l’écrêtage sur les profils à fort gain grave.
   - Tolérant aux erreurs : certaines ROM constructeurs restreignent `sessionId = 0`, le contrôleur logge l’erreur et conserve l’attachement par session d’application sans planter.

2. **`SvanarAudioService`** (`audio/SvanarAudioService.kt`)
   - Service de type `mediaPlayback` conforme à Android 14/15 (`targetSdk 35`).
   - Écoute les broadcasts `ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION` et `ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION` avec `ContextCompat.RECEIVER_EXPORTED`.
   - Expose un `StateFlow<AudioEngineState>` lu en direct par l’écran `Contrôle`.

3. **`SvanarBluetoothMonitor`** (`bluetooth/SvanarBluetoothMonitor.kt`)
   - Utilise `BluetoothA2dp` et les broadcasts `ACL_CONNECTED`, `ACL_DISCONNECTED` et `BATTERY_LEVEL_CHANGED`.
   - Lit `getBatteryLevel()` via réflexion encadrée pour afficher la vraie batterie HFP lorsque l’appareil la rapporte.

4. **`SvanarRepository`** (`data/SvanarRepository.kt`)
   - Persistance légère en `SharedPreferences` + JSON (zéro dépendance externe lourde, démarrage instantané).
   - Inclut dans `backup_rules.xml` pour conserver les profils personnalisés.
