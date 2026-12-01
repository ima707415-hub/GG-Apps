# GG Apps

A community Android app marketplace concept by **777GDONLINE**.

## Project

- Native Android application built with Kotlin and Jetpack Compose
- Custom dark-green interface
- Application ID: `com.ggapps.store`
- Minimum Android version: Android 7.0 (API 24)
- Free app discovery is the goal

## Build an APK

Every push to `main` triggers the GitHub Actions workflow **Build GG Apps APK**.

When the workflow succeeds, download the `GG-Apps-debug` artifact from the Actions run. It contains:

`app-debug.apk`

You can also run the build locally with Gradle 8.9 and JDK 17:

```bash
gradle :app:assembleDebug
```

## Current status

Version 1.0 is an initial interface prototype. The app catalogue currently contains sample entries. APK uploads, secure hosting, app review, and real downloads are not implemented yet.

## Safety

Before public APK distribution is enabled, uploads need file validation, malware scanning, moderation, and clear developer/source information.
