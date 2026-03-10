# DeezerWake

Réveil musical Android alimenté par Deezer. Réveillez-vous en musique avec vos playlists préférées.

## Stack technique

- **Langage** : Kotlin
- **Min SDK** : 26 (Android 8.0), **Target SDK** : 34
- **Architecture** : MVVM + Repository Pattern
- **DI** : Hilt
- **UI** : Jetpack Compose + Material 3 (thème sombre)
- **Navigation** : Navigation Component (single activity)
- **Réseau** : Retrofit + OkHttp + Gson
- **Stockage** : Room Database + EncryptedSharedPreferences
- **Async** : Coroutines + Flow
- **Charts** : Vico

## Configuration

### 1. Créer une application Deezer

Rendez-vous sur [developers.deezer.com](https://developers.deezer.com) et créez une application.

- **Redirect URI** : `deezerwake://callback`

### 2. Configurer les clés API

Éditez le fichier `local.properties` à la racine du projet :

```properties
DEEZER_APP_ID="VOTRE_APP_ID"
DEEZER_APP_SECRET="VOTRE_APP_SECRET"
```

> **Important** : Ne commitez jamais `local.properties` dans le dépôt Git.

### 3. Build & Run

Ouvrez le projet dans Android Studio, synchronisez Gradle et lancez l'application.

## Fonctionnalités

- **Authentification OAuth 2.0 Deezer** avec stockage sécurisé du token
- **Gestion des alarmes** : création, édition, suppression, activation/désactivation
- **Choix de la source musicale** : playlists Deezer ou coups de cœur
- **Double mode de lecture** : deep link Deezer ou lecture interne (preview 30s en boucle)
- **Fade-in progressif** du volume sur 30 secondes
- **Snooze configurable** : 5, 10, 15 ou 20 minutes
- **Replanification automatique** au redémarrage du téléphone
- **Statistiques** : titres aimés, playlists, artistes, historique des réveils
- **Graphique** des réveils par jour de la semaine

## Structure

```
app/src/main/java/com/deezerwake/app/
├── data/           # Couche données (Room, DataStore, Retrofit, Repos)
├── domain/         # Modèles, mappers, use cases
├── ui/             # Écrans Compose, ViewModels, thème
├── service/        # AlarmService, AlarmReceiver, BootReceiver
└── di/             # Modules Hilt
```
