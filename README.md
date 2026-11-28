# SimpFloat (prototype 0.1.0)

Android companion overlay for SimpMusic.

## Current status
This is a starter Android Studio project, not a finished APK. It includes:
- Compose setup screen
- notification-listener permission flow
- overlay permission flow
- basic movable floating panel
- a notification metadata repository scaffold

## Important integration work still required
1. Confirm SimpMusic's current Android application ID and notification metadata format. The package filter in `MusicListenerService.kt` is a provisional value and may need changing to the installed app's actual package.
2. Connect `MusicRepository.state` to a Compose overlay UI and render artwork/title/artist/playback state.
3. Add playback controls through a verified MediaSession token or supported media-session APIs. Notification access alone does not guarantee safe or reliable transport controls.
4. Implement synchronized lyrics using a legitimate lyrics provider or user-provided local LRC files. SimpMusic's currently playing track does not automatically expose timed lyrics to third-party apps.
5. Add foreground-service notification and adapt service behavior to Android version / Play distribution requirements before release.
6. Test on the target phone; OEM battery restrictions can stop overlays/background services.

## Build
Open this folder in Android Studio (Jellyfish or newer), allow Gradle sync, then Build > Build Bundle(s) / APK(s) > Build APK(s).

Minimum SDK 26; compile/target SDK 35.
