# GG Apps

A community Android app marketplace by **777GDONLINE**.

## Project

- Native Android app built with Kotlin and Jetpack Compose
- Dark-green interface
- Application ID: `com.ggapps.store`
- Minimum Android version: Android 7.0 (API 24)

## Build an APK

Every push to `main` triggers **Build GG Apps APK**.

When the workflow succeeds, download the `GG-Apps-debug` artifact from the Actions run. It contains `app-debug.apk`.

## Serverless app catalogue and downloads

GG Apps reads its public catalogue from [catalog.json](catalog.json) in this repository. No custom backend/server is required.

To publish an app manually:

1. Create a GitHub Release in this repository (or another public repository).
2. Attach the app's APK file to that release.
3. Copy the direct asset URL. It has a form like `https://github.com/OWNER/REPO/releases/download/TAG/app.apk`.
4. Edit `catalog.json` and add an entry:

```json
[
  {
    "name": "My App",
    "category": "Tools",
    "description": "A short app description",
    "icon": "✦",
    "downloads": "New",
    "apkUrl": "https://github.com/OWNER/REPO/releases/download/TAG/app.apk"
  }
]
```

5. Commit the updated catalogue to `main`. GG Apps will load it on its next launch.

The APK link must use HTTPS. Use only APKs you own or have permission to distribute. Include a clear version, developer name, and source information in the release.

## Download behavior

The app uses Android's system DownloadManager to save APK files in the device's Downloads folder. Android controls installation and asks the user for confirmation; GG Apps does not install apps silently.

## Current limitations

- Catalogue publishing is manual through GitHub.
- There is no in-app upload, user account, moderation queue, or download counter.
- The catalogue starts empty until a real APK release is added.
- Downloads require an internet connection and a publicly accessible HTTPS APK URL.

## Safety

Only distribute apps from trusted developers. Before accepting public community uploads, add review and malware-scanning processes.


## GG AI — local image generation

GG AI includes a separate image-generation screen using the SDXS-512 Tiny GGUF model (about 683 MB). The model is downloaded on demand and generation is designed to run locally with stable-diffusion.cpp; no image API or cloud inference is used. The Qwen chat model is unloaded while the image generator is active to reduce memory pressure, then reloaded when returning to chat. Device performance and compatibility must be verified on each phone.

Third-party components and model licensing are documented in `ggai/THIRD_PARTY_NOTICES.md` and the model repository. SDXS model weights are distributed under their stated model license.
