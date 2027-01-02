# MintClip

MintClip is an Android app that compresses videos on your device and prepares them for WhatsApp Status.

## What it does

Pick a video, choose 720p or 1080p, optionally split it into 30-, 60-, or 90-second clips, and share the results directly to WhatsApp.

## Features

- On-device video compression
- 720p and 1080p output
- Split videos into 30s, 60s, or 90s clips
- Progress and original/compressed file-size results
- Direct sharing to WhatsApp or a standard Android share sheet

## Tech stack

- Kotlin
- Jetpack Compose
- Media3 Transformer
- Android Media3 Effect

## Build

1. Open Android Studio.
2. Choose **Open** and select this project folder.
3. Let Gradle sync.
4. Build the app and choose **Build > Build Bundle(s) / APK(s) > Build APK(s)** to generate an APK.

## Findings

I A/B tested the processed output on WhatsApp Status against posting the originals directly. The visible quality difference was too small to justify shipping MintClip as a product, since WhatsApp re-encodes every uploaded video anyway. I found out, upon further research that i would need Whatsapp's API to fix the quality issue. In other words, this was a big ol waste of time
