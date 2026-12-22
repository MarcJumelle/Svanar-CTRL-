# Guide de contribution

## Prérequis

- JDK 17 (Temurin recommandé)
- Android SDK 35 (`compileSdk = 35`, `minSdk = 28`)
- Gradle 8.10.2 (ou Android Studio Ladybug+)

## Vérifications avant chaque Pull Request

```bash
gradle testDebugUnitTest lintDebug assembleDebug
```

La CI GitHub exécute exactement ces étapes et bloque le build APK si un test ou une erreur Lint échoue.

## Conventions

- Code Kotlin conforme à `.editorconfig` (indentation 4 espaces, longueur de ligne max 120, pas d’imports inutilisés).
- Messages de commit clairs au format conventionnel : `feat:`, `fix:`, `docs:`, `ci:`, `test:`.
- Aucun secret ni fichier `.jks` / `.keystore` / `local.properties` ne doit être commité.
