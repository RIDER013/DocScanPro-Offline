# DocScanPro – Offline AI Scanner & PDF Toolkit

**Project ID:** RIDER-DOCSCANPRO-20261225-001  
**Application ID:** `com.rider.docscanpro`  
**Platform:** Native Android · Kotlin · Jetpack Compose · Material 3  
**Build target:** Android SDK 36 · Minimum Android 7.0 (API 24)

## Phase 1 status

This repository contains the initial Android project scaffold, Material 3 dashboard, CameraX preview and a lightweight on-device luma-gradient analyzer.

The camera preview and edge-strength analyzer operate locally. The app does not request the Android INTERNET permission in this phase.

## Planned modules

- CameraX document capture and local document-boundary detection
- Perspective correction, crop and scan filters
- Dual-side ID card and passport capture
- On-device OCR
- Offline translation using downloaded on-device language models
- PDF create, merge, split, compress, reorder and share
- Local document library and backup/export
- Optional AdMob and GDPR UMP integration placeholders

## Build

The GitHub Actions workflow installs Android SDK 36 and Gradle 8.11.1, builds a debug APK, checks ZIP alignment for 16 KB page-size compatibility, and uploads the APK artifact.

## Privacy baseline

No account, API key, backend or Internet permission is included in Phase 1. Documents are not uploaded by the starter implementation.

## Important implementation note

The Phase 1 edge analyzer reports a local image-gradient strength signal. It is not yet a complete document-corner detector or perspective-correction implementation. Those capabilities are planned for the scanner feature phase.
