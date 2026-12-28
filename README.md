# MEMORA — Your Personal Digital Memory Vault

> *"Some moments deserve to live forever."*

**MEMORA** is a private, offline-first Android memory vault built with Kotlin, Jetpack Compose, Material Design 3, and Room Database. Designed with a warm editorial journal aesthetic, it brings together personal photos, local videos, YouTube (including Unlisted) video links, journal reflections, special dates, collections, and Digital Time Capsules inside one calm sanctuary on your device.

## Key Features

- **Preserve Every Kind of Memory**: Save photos, local videos (copied securely into private app storage), YouTube/Unlisted links, written reflections, and special dates/anniversaries.
- **Floating `+` Quick Add Sheet**: Upload photos/videos via the zero-permission Android Photo Picker, paste YouTube links, view direct Share-to-MEMORA guidance, write notes, record special dates, or create new collections.
- **Android Share Intent Integration**: Registered to receive `ACTION_SEND` and `ACTION_SEND_MULTIPLE` directly from YouTube, Gallery, Google Photos, and browsers.
- **YouTube Unlisted Integration**: Supports standard `youtube.com/watch?v=...`, `youtu.be/...`, `youtube.com/shorts/...`, and `embed` links with custom titles, notes, dates, collections, custom thumbnails, embedded `youtube-nocookie.com` playback, and an external "Open in YouTube" fallback.
- **Memory Collections**: Organize memories into custom chapters with curated or Photo Picker cover images, descriptions, and item counts.
- **Chronological Timeline & On This Day**: Groups memories into *Today*, *Yesterday*, *This Week*, *This Month*, and *Previous Years*, plus surfaces past memories from the same calendar date in *On This Day*.
- **Search & Multi-Filter Discovery**: Real-time filtering by keyword, description, location, collection, tags, date, memory type, and favourites.
- **Privacy & Security**:
  - Local Room SQLite database — works offline with zero server uploads.
  - Optional 4-digit App Lock stored using a salted PBKDF2-HMAC-SHA256 hash.
  - Biometric unlock via `BiometricPrompt` when supported and enrolled.
  - Local JSON Backup & Restore via Android Storage Access Framework (SAF) and `FileProvider`.
- **Premium Vault Features**:
  - **Digital Time Capsules**: Seal any memory until a future date (with optional early unlock).
  - **Memory Calendar**: Browse months and jump directly to memories recorded on any day.
  - **Memory Statistics & Memory of the Year**: Track counts by type and revisit yearly highlights.
  - **Smart Memory Organization**: On-device keyword/tag collection suggestions.
  - **Throwback Notifications**: Gentle local reminders for *On This Day* memories.
- **Adaptive Light & Dark Themes**: Warm Cream, Deep Brown, Soft Beige, and Muted Terracotta palette paired with `Playfair Display` and `Plus Jakarta Sans`, plus responsive `NavigationBar` / `NavigationRail` layouts.

## Important Privacy & YouTube Notes

- **Local Storage Only**: Personal photos, videos, notes, and collections are stored privately on your device inside Room and internal app storage. No personal media is uploaded to a remote server.
- **YouTube Unlisted Links**: *Unlisted does not mean private.* Anyone with an unlisted YouTube link can watch or share it. Saving a YouTube link in MEMORA bookmarks it alongside your notes—it does **not** download or permanently preserve the video if it is removed or embedding is disabled by the uploader.

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material Design 3
- **Architecture**: MVVM (`ViewModel`, `StateFlow`, `collectAsStateWithLifecycle`) + Repository + Manual `AppContainer`
- **Persistence**: Room Database (with KSP) & DataStore Preferences
- **Navigation**: Navigation Compose
- **Media & Images**: Coil 2 (`AsyncImage`), Android Photo Picker, native `VideoView`, safe `WebView` YouTube embed
- **Security**: `androidx.biometric:biometric` & salted PBKDF2 PIN hashing
- **Backup Serialization**: Moshi (`moshi-kotlin`)
- **Testing**: JUnit 4 + Robolectric

## Setup & Installation

1. Open the project in Android Studio (Meerkat or newer with JDK 11+).
2. Let Gradle sync all dependencies automatically from `gradle/libs.versions.toml`.
3. Select an Android device or emulator (API 24+, recommended API 33+ for notification permission flow).
4. Click **Run** (`app`).
5. Optional: Run unit & Robolectric tests with:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
   Or build a debug APK with:
   ```bash
   ./gradlew assembleDebug
   ```

## Companion Website (`website/`)

MEMORA also includes a standalone, zero-build responsive companion website inside the `website/` folder (`index.html`, `styles.css`, `app.js`, and shared visual assets). Open `website/index.html` in any browser—or deploy the `website/` folder to any static host—to explore the editorial showcase and use the interactive browser vault (stored privately in `localStorage`).

The web vault uses the exact same `memora_backup.json` format as the Android app, so you can export your backup from Android and import it on the web (and vice versa).

## Tagline

*"Your Life, Beautifully Remembered."*  
*"Some moments deserve to live forever."*
